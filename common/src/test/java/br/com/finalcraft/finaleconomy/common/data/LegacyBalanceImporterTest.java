package br.com.finalcraft.finaleconomy.common.data;

import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.evernifecore.testing.PlayerDataWorld;
import br.com.finalcraft.evernifecore.testing.Storages;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
