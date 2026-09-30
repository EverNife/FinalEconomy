package br.com.finalcraft.finaleconomy.common.config;

import br.com.finalcraft.evernifecore.config.ConfigFactory;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import br.com.finalcraft.everyconfig.config.Config;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A 1.x config.yml keeps its money format: the old key's value moves to the new one. */
@ECoreTest
class LegacyConfigKeyTest {

    @TempDir
    Path folder;

    @Test
    void theOldLocaleMovesToTheNewKey() throws IOException {
        Config config = open(
                "Settings:",
                "  moneyFormatLocale: pt_BR",
                "  Baltop:",
                "    maxPages: 3");

        assertTrue(ConfigManager.moveLegacyKeys(config));
        FESettings settings = new FESettings(config);

        assertEquals("pt_BR", settings.getMoney().getLocale());
        assertEquals("1.234,5", settings.getMoneyFormat().format(1234.5));
        assertFalse(config.contains("Settings.moneyFormatLocale"));
        assertFalse(ConfigManager.moveLegacyKeys(config));
    }

    @Test
    void aValueAlreadyUnderTheNewKeyWins() throws IOException {
        Config config = open(
                "Settings:",
                "  moneyFormatLocale: pt_BR",
                "  Money:",
                "    locale: en-US");

        assertFalse(ConfigManager.moveLegacyKeys(config));
        assertEquals("en-US", new FESettings(config).getMoney().getLocale());
    }

    private Config open(String... lines) throws IOException {
        Path file = folder.resolve("config.yml");
        Files.write(file, Arrays.asList(lines), StandardCharsets.UTF_8);
        return ConfigFactory.open(file);
    }
}
