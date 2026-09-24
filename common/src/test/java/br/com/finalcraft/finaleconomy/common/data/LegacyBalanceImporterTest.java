package br.com.finalcraft.finaleconomy.common.data;

import br.com.finalcraft.everyconfig.config.Config;
import br.com.finalcraft.evernifecore.config.ConfigFactory;
import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.evernifecore.testing.PlayerDataWorld;
import br.com.finalcraft.evernifecore.testing.Storages;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The 2.x balances reaching the 3.x account rows: the core reads the per-player YAML into
 * {@link FELegacyBalance}, and {@link LegacyBalanceImporter} folds each amount into the account once.
 * Runs on the grouped-file backend, the one a server gets by default.
 */
@ECoreTest
class LegacyBalanceImporterTest {

    private static final UUID RICH = UUID.fromString("dd63c6d8-e6d7-3586-8c23-fcabe6744da8");
    private static final UUID DRIFTED = UUID.fromString("5e2e45d9-0261-3e30-80ba-5deaade91090");
    private static final UUID NEGATIVE = UUID.fromString("4e0de6a6-fcb7-3820-b333-b17702fcfad6");
    private static final UUID NO_WALLET = UUID.fromString("84249957-6b79-45b3-b566-ae14d04e5b61");

    @TempDir
    Path dir;

    @AfterEach
    void tearDown() {
        PlayerDataWorld.tearDown();
    }

    @Test
    void foldsEveryBalanceIntoItsAccountExactlyOnce() throws IOException {
        writeLegacy("EverNife.yml", RICH, "EverNife", "FinalEconomy:\n  money: 23000.0\n");
        //a double that drifted over years of 2.x arithmetic - the account keeps it to the cent
        writeLegacy("travor168.yml", DRIFTED, "travor168", "FinalEconomy:\n  money: 5855.639999999999\n");
        writeLegacy("broke.yml", NEGATIVE, "broke", "FinalEconomy:\n  money: -12.5\n");
        writeLegacy("newcomer.yml", NO_WALLET, "newcomer", "");

        boot();
        LegacyBalanceImporter.claimPending().join();

        assertMoney("23000.00", balanceOf(RICH));
        assertMoney("5855.64", balanceOf(DRIFTED));
        assertEquals(0, balanceOf(NEGATIVE).signum(), "2.x clamped a balance at zero; so does the import");
        assertEquals(0, balanceOf(NO_WALLET).signum());

        //a second pass, and a restart, find nothing left to add
        assertEquals(0, LegacyBalanceImporter.claimPending().join());
        PlayerController.initialize(storageYml());
        assertEquals(0, LegacyBalanceImporter.claimPending().join());
        assertMoney("23000.00", balanceOf(RICH));
        assertMoney("5855.64", balanceOf(DRIFTED));

        //what was imported stays next to what it became
        FELegacyBalance audit = PlayerController.getPDSection(RICH, FELegacyBalance.class).join();
        assertTrue(audit.isClaimed());
        assertEquals(23000.0, audit.getMoney());
    }

    /**
     * The same import over a copy of a real 2.x {@code EverNifeCore/PlayerData} folder, named by
     * {@code -Pfinaleconomy.legacyPlayerData=<folder>}. Every player's account has to end with the
     * cent-rounded balance of its file, and the total has to add up.
     */
    @Test
    @EnabledIfSystemProperty(named = "finaleconomy.legacyPlayerData", matches = ".+")
    void importsACopyOfARealServerWithoutLosingACent() throws IOException {
        Path source = Paths.get(System.getProperty("finaleconomy.legacyPlayerData"));
        Path copy = Files.createDirectories(dir.resolve("PlayerData"));

        Map<UUID, BigDecimal> expected = new LinkedHashMap<>();
        int files = 0;
        try (Stream<Path> listing = Files.list(source)) {
            for (Path file : (Iterable<Path>) listing.filter(p -> p.toString().endsWith(".yml"))::iterator) {
                files++;
                Files.copy(file, copy.resolve(file.getFileName()), StandardCopyOption.COPY_ATTRIBUTES);
                Config legacy = ConfigFactory.open(file.toFile());
                if (legacy.contains("FinalEconomy.money")) {
                    UUID uuid = UUID.fromString(legacy.getString("PlayerData.UUID"));
                    BigDecimal previous = expected.put(uuid, cents(legacy.getDouble("FinalEconomy.money", 0D)));
                    assertEquals(null, previous, "two 2.x files carry the balance of " + uuid);
                }
            }
        }
        assertFalse(expected.isEmpty(), "no file under " + source + " carries a FinalEconomy balance");

        boot();
        int claimed = LegacyBalanceImporter.claimPending().join();

        BigDecimal expectedTotal = BigDecimal.ZERO;
        BigDecimal importedTotal = BigDecimal.ZERO;
        for (Map.Entry<UUID, BigDecimal> entry : expected.entrySet()) {
            BigDecimal imported = balanceOf(entry.getKey());
            assertEquals(0, entry.getValue().compareTo(imported), "balance of " + entry.getKey() + ": " + imported);
            expectedTotal = expectedTotal.add(entry.getValue());
            importedTotal = importedTotal.add(imported);
        }
        assertEquals(0, expectedTotal.compareTo(importedTotal), expectedTotal + " vs " + importedTotal);

        System.out.println("[real 2.x data] files=" + files + " withBalance=" + expected.size()
                + " claimed=" + claimed + " total=" + importedTotal);
    }

    private void boot() {
        PlayerDataRegistry.registerAll(null);
        PlayerController.initialize(storageYml());
    }

    private File storageYml() {
        File file = dir.resolve("storage.yml").toFile();
        if (!file.exists()) {
            return Storages.groupedFile().writeTo(dir);
        }
        return file;
    }

    private static BigDecimal balanceOf(UUID uuid) {
        FEPlayerData wallet = PlayerController.getAccountSection(uuid, FEPlayerData.class).join();
        assertNotNull(wallet, "no account row for " + uuid);
        return wallet.getMoney();
    }

    /** By value: a balance read back from storage keeps its amount, not necessarily its scale. */
    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "expected " + expected + " but was " + actual);
    }

    private static BigDecimal cents(double legacyMoney) {
        return BigDecimal.valueOf(Math.max(0D, legacyMoney)).setScale(FEPlayerData.SCALE, RoundingMode.HALF_UP);
    }

    /** One player file in the layout EverNifeCore 2.x wrote, plus whatever blocks the plugins added. */
    private void writeLegacy(String fileName, UUID uuid, String name, String pluginBlocks) throws IOException {
        Path folder = Files.createDirectories(dir.resolve("PlayerData"));
        String yaml = "PlayerData:\n"
                + "  Username: \"" + name + "\"\n"
                + "  UUID: \"" + uuid + "\"\n"
                + "  lastSeen: 1710960965216\n"
                + pluginBlocks;
        Files.write(folder.resolve(fileName), yaml.getBytes(StandardCharsets.UTF_8));
    }
}
