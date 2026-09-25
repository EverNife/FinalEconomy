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

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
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

/**
 * The balance import over a copy of a real 2.x {@code EverNifeCore/PlayerData} folder: every account
 * ends with the cent-rounded balance of its file, and the total adds up. The data never enters the
 * repository; run with {@code -Pfinaleconomy.legacyData=<folder>}. The folder itself is never written.
 */
@ECoreTest
@EnabledIfSystemProperty(named = "finaleconomy.legacyData", matches = ".+")
class RealLegacyDataTest {

    @TempDir
    Path dir;

    @AfterEach
    void tearDown() {
        PlayerDataWorld.tearDown();
    }

    @Test
    void importsACopyOfARealServerWithoutLosingACent() throws IOException {
        Path source = Paths.get(System.getProperty("finaleconomy.legacyData"));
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

        PlayerDataRegistry.registerAll(null);
        PlayerController.initialize(Storages.groupedFile().writeTo(dir));
        int claimed = LegacyBalanceImporter.claimPending().join();

        BigDecimal expectedTotal = BigDecimal.ZERO;
        BigDecimal importedTotal = BigDecimal.ZERO;
        for (Map.Entry<UUID, BigDecimal> entry : expected.entrySet()) {
            FEPlayerData wallet = PlayerController.getAccountSection(entry.getKey(), FEPlayerData.class).join();
            assertNotNull(wallet, "no account row for " + entry.getKey());
            BigDecimal imported = wallet.getMoney();
            assertEquals(0, entry.getValue().compareTo(imported), "balance of " + entry.getKey() + ": " + imported);
            expectedTotal = expectedTotal.add(entry.getValue());
            importedTotal = importedTotal.add(imported);
        }
        assertEquals(0, expectedTotal.compareTo(importedTotal), expectedTotal + " vs " + importedTotal);

        System.out.println("[real 2.x data] files=" + files + " withBalance=" + expected.size()
                + " claimed=" + claimed + " total=" + importedTotal);
    }

    private static BigDecimal cents(double legacyMoney) {
        return BigDecimal.valueOf(Math.max(0D, legacyMoney)).setScale(FEPlayerData.SCALE, RoundingMode.HALF_UP);
    }
}
