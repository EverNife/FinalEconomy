package br.com.finalcraft.finaleconomy.common.income;

import br.com.finalcraft.everyconfig.config.Config;
import br.com.finalcraft.evernifecore.config.ConfigFactory;
import br.com.finalcraft.evernifecore.ecplugin.ECPluginData;
import br.com.finalcraft.evernifecore.economy.Currencies;
import br.com.finalcraft.evernifecore.economy.Currency;
import br.com.finalcraft.evernifecore.economy.income.ServerIncomes;
import br.com.finalcraft.evernifecore.logic.Caller;
import br.com.finalcraft.evernifecore.testing.Economies;
import br.com.finalcraft.evernifecore.testing.Plugins;
import br.com.finalcraft.evernifecore.testing.TestClock;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import br.com.finalcraft.finaleconomy.common.config.FESettings;
import br.com.finalcraft.finaleconomy.common.config.settings.ServerIncomeSettings;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ECoreTest
class ServerIncomeLedgerTest {

    @TempDir
    Path dir;

    private ECPluginData plugin;
    private Config config;
    private Caller sellTax;
    private Caller saleFee;
    private Currency money;
    private Currency gold;

    @BeforeEach
    void boot() {
        TestClock.acquire();
        plugin = Plugins.fakePluginData("FinalEconomy", dir.toFile());
        ECPluginData sellPlugin = Plugins.fakeOther("BetterSellHand", dir.resolve("sell").toFile());
        ECPluginData auctionPlugin = Plugins.fakeOther("FinalAuction", dir.resolve("auction").toFile());
        sellTax = Caller.of(sellPlugin, "sell/tax");
        saleFee = Caller.of(auctionPlugin, "sale/fee");
        money = Currencies.money();
        gold = Economies.currency("finalpoints:gold");
        config = ConfigFactory.open(dir.resolve("config.yml").toFile());
    }

    @AfterEach
    void tearDown() {
        ServerIncomeLedger.close();
        ServerIncomes.global().unregisterAll(plugin);
        Plugins.forget("BetterSellHand");
        Plugins.forget("FinalAuction");
        Plugins.forget("FinalEconomy");
        TestClock.release();
    }

    private ServerIncomeLedger open() {
        return ServerIncomeLedger.openOrReload(plugin, config, new FESettings(config).getServerIncome());
    }

    private static void charge(Caller caller, Currency currency, String amount) {
        ServerIncomes.global().record(caller, UUID.randomUUID(), currency, new BigDecimal(amount));
    }

    private static LocalDate today() {
        return LocalDate.ofEpochDay(ServerIncomeLedger.dayOf(TestClock.now()));
    }

    private int storedRows() throws Exception {
        Path folder = dir.resolve("ServerIncome");
        if (!Files.isDirectory(folder)) return 0;
        int rows = 0;
        try (Stream<Path> files = Files.walk(folder)) {
            for (Path file : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                rows += text.split("\"origin\"", -1).length - 1;
            }
        }
        return rows;
    }

    @Test
    @DisplayName("three charges of one origin become one row with count 3 and the exact sum")
    void chargesOfOneOriginBecomeOneRow() throws Exception {
        ServerIncomeLedger ledger = open();
        charge(sellTax, money, "10.10");
        charge(sellTax, money, "0.20");
        charge(sellTax, money, "5");
        ledger.flush().join();

        List<DayTotal> totals = ledger.totals(today(), today()).join();
        assertEquals(1, totals.size(), totals.toString());
        assertEquals("bettersellhand:sell/tax", totals.get(0).getOrigin());
        assertEquals(3, totals.get(0).getCount());
        assertEquals(0, new BigDecimal("15.30").compareTo(totals.get(0).getTotal()), totals.toString());
        assertEquals(1, storedRows());
    }

    @Test
    @DisplayName("two origins and two currencies stay apart")
    void originsAndCurrenciesStayApart() {
        ServerIncomeLedger ledger = open();
        charge(sellTax, money, "1");
        charge(saleFee, money, "2");
        charge(sellTax, gold, "3");
        ledger.flush().join();

        List<DayTotal> totals = ledger.totals(today(), today()).join();
        assertEquals(3, totals.size(), totals.toString());
        assertEquals("[" + today() + " evernifecore:money bettersellhand:sell/tax x1 = 1, "
                + today() + " evernifecore:money finalauction:sale/fee x1 = 2, "
                + today() + " finalpoints:gold bettersellhand:sell/tax x1 = 3]", totals.toString());
    }

    @Test
    @DisplayName("a new day of the server's zone starts a new total, newest first")
    void theTurnOfTheDaySplitsTheTotals() {
        ServerIncomeLedger ledger = open();
        LocalDate first = today();
        charge(sellTax, money, "4");
        TestClock.advance(Duration.ofDays(1));
        charge(sellTax, money, "6");

        List<DayTotal> totals = ledger.totals(first, today()).join();
        assertEquals(2, totals.size(), totals.toString());
        assertEquals(today(), totals.get(0).getDay());
        assertEquals(0, new BigDecimal("6").compareTo(totals.get(0).getTotal()));
        assertEquals(first, totals.get(1).getDay());
        assertEquals(0, new BigDecimal("4").compareTo(totals.get(1).getTotal()));
    }

    @Test
    @DisplayName("what is still in memory is added to the stored rows of the same bucket")
    void memoryAndStorageAddUp() {
        ServerIncomeLedger ledger = open();
        charge(sellTax, money, "1.50");
        ledger.flush().join();
        charge(sellTax, money, "2.25");

        List<DayTotal> totals = ledger.totals(today(), today()).join();
        assertEquals(1, totals.size(), totals.toString());
        assertEquals(2, totals.get(0).getCount());
        assertEquals(0, new BigDecimal("3.75").compareTo(totals.get(0).getTotal()));
    }

    @Test
    @DisplayName("the timer writes the totals every flush-interval")
    void theTimerFlushes() throws Exception {
        open();
        charge(sellTax, money, "7");
        assertEquals(0, storedRows());

        TestClock.advance(Duration.ofMinutes(1));
        assertEquals(1, TestClock.runDue());        // only the writer is due; the hourly sweep is not
        ServerIncomeLedger.get().flush().join();    // nothing left in memory: this only waits for the timer's write

        assertEquals(1, storedRows());
    }

    @Test
    @DisplayName("the shutdown writes what was in memory, and a new enable reads it back")
    void theShutdownWritesWhatWasInMemory() throws Exception {
        open();
        charge(sellTax, money, "9.99");
        ServerIncomeLedger.close();

        assertFalse(ServerIncomes.global().hasRecorder());
        assertEquals(1, storedRows());
        List<DayTotal> totals = open().totals(today(), today()).join();
        assertEquals(1, totals.size(), totals.toString());
        assertEquals(0, new BigDecimal("9.99").compareTo(totals.get(0).getTotal()));
    }

    @Test
    @DisplayName("the retention sweep deletes only the days older than retention-days")
    void retentionDeletesOnlyWhatPassed() {
        config.setValue(ServerIncomeSettings.SECTION + ".retention-days", 30);
        ServerIncomeLedger ledger = open();
        LocalDate old = today();
        charge(sellTax, money, "1");
        ledger.flush().join();
        TestClock.advance(Duration.ofDays(30));
        LocalDate kept = today().minusDays(29);
        charge(sellTax, money, "2");
        ledger.flush().join();

        assertEquals(1, ledger.sweepRetention().join());   // day 0 is 30 days old: gone
        assertTrue(ledger.totals(old, old).join().isEmpty());
        assertEquals(1, ledger.totals(kept, today()).join().size());
    }

    @Test
    @DisplayName("record: false leaves the server without a recorder, and a reload back to true registers it")
    void recordFalseRegistersNothing() {
        config.setValue(ServerIncomeSettings.SECTION + ".record", false);
        ServerIncomeLedger ledger = open();
        assertFalse(ServerIncomes.global().hasRecorder());
        charge(sellTax, money, "5");
        assertTrue(ledger.totals(today(), today()).join().isEmpty());

        config.setValue(ServerIncomeSettings.SECTION + ".record", true);
        open();
        assertTrue(ServerIncomes.global().hasRecorder());
    }

    @Test
    @DisplayName("the storage is seeded as grouped JSON in its own ServerIncome folder and survives a reload of the settings")
    void theStorageHasItsOwnFolder() throws Exception {
        open();
        config.save();
        String file = new String(Files.readAllBytes(dir.resolve("config.yml")), StandardCharsets.UTF_8);
        assertTrue(file.contains("groupedfile"), file);
        assertTrue(file.contains("flush-interval: 1m") && file.contains("retention-days: 365") && file.contains("record: true"), file);
        assertTrue(new File(dir.toFile(), "ServerIncome").isDirectory());

        config.reload();
        new FESettings(config);
        assertTrue(config.contains(ServerIncomeSettings.SECTION + ".storage.groupedfile"), file);
    }

    @Test
    @DisplayName("end to end: a charge reported to the core with FinalEconomy enabled shows in the totals")
    void endToEnd() {
        ServerIncomeLedger ledger = open();
        assertTrue(ServerIncomes.global().hasRecorder());
        ServerIncomes.global().record(saleFee, null, money, new BigDecimal("12.34"));

        List<DayTotal> totals = ledger.totals(today().minusDays(6), today()).join();
        assertEquals(1, totals.size(), totals.toString());
        assertEquals("finalauction:sale/fee", totals.get(0).getOrigin());
        assertEquals("evernifecore:money", totals.get(0).getCurrency());
    }
}
