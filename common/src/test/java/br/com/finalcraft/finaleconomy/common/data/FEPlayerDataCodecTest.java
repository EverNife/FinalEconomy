package br.com.finalcraft.finaleconomy.common.data;

import br.com.finalcraft.evernifecore.config.ConfigFactory;
import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.evernifecore.testing.PlayerDataWorld;
import br.com.finalcraft.evernifecore.testing.Storages;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import br.com.finalcraft.finaleconomy.common.config.ConfigManager;
import br.com.finalcraft.finaleconomy.common.config.FESettings;
import br.com.finalcraft.finaleconomy.common.economy.EconomyService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The decimal balance is stored as the plain number it always was, so rows written before it read back unchanged. */
@ECoreTest
class FEPlayerDataCodecTest {

    private static final UUID PLAYER = UUID.fromString("068117bc-0000-4000-8000-0000000000c1");

    @TempDir
    Path dir;

    @BeforeEach
    void boot() {
        ConfigManager.settings = new FESettings(ConfigFactory.open(dir.resolve("config.yml").toFile()));
        start();
    }

    private void start() {
        PlayerDataRegistry.registerAll(null);
        PlayerController.initialize(Storages.groupedFile().writeTo(dir));
        PlayerController.handleLogin(PLAYER, "Petrus").join();
    }

    @AfterEach
    void tearDown() {
        PlayerDataWorld.tearDown();
    }

    /** The one stored file that carries the wallet. */
    private Path walletFile() throws IOException {
        try (Stream<Path> files = Files.walk(dir)) {
            List<Path> holding = files.filter(Files::isRegularFile)
                    .filter(file -> read(file).contains("moneyIndex"))
                    .collect(Collectors.toList());
            assertEquals(1, holding.size(), "files holding the wallet: " + holding);
            return holding.get(0);
        }
    }

    private static String read(Path file) {
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void theStoredFormIsThePlainNumber() throws Exception {
        FEPlayerData wallet = EconomyService.sectionOf(PLAYER);
        wallet.set(new BigDecimal("150"));
        wallet.forceSave().join();

        String stored = read(walletFile());
        assertTrue(stored.contains("money: 150.00") || stored.contains("\"money\":150.00") || stored.contains("\"money\" : 150.00"),
                stored);
        assertFalse(stored.contains("money: {") || stored.contains("\"money\":{"), "no nested object: " + stored);
    }

    @Test
    void aRowWrittenByTheCurrentVersionIsReadBack() throws Exception {
        FEPlayerData wallet = EconomyService.sectionOf(PLAYER);
        wallet.set(new BigDecimal("1"));
        wallet.forceSave().join();
        Path file = walletFile();
        PlayerDataWorld.tearDown();

        //the row as the version before the decimal balance wrote it
        String fixture = read(file)
                .replaceAll("money: [0-9.]+", "money: 150.00")
                .replaceAll("moneyIndex: [0-9.E]+", "moneyIndex: 150.0")
                .replaceAll("lockVersion: [0-9]+", "lockVersion: 3");
        Files.write(file, fixture.getBytes(StandardCharsets.UTF_8));
        start();

        FEPlayerData reread = EconomyService.sectionOf(PLAYER);
        assertEquals(0, reread.getMoney().compareTo(new BigDecimal("150.00")), "read back " + reread.getMoney());
    }
}
