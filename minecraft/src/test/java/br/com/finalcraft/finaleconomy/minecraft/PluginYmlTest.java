package br.com.finalcraft.finaleconomy.minecraft;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The enable runs on EverNifeCore's PlayerController, so Bukkit has to enable the core first: a plugin
 * loading ahead of it fails its enable with "PlayerController is not bootstrapped yet!".
 */
class PluginYmlTest {

    @Test
    void theCoreEnablesFirst() throws Exception {
        List<String> lines = Files.readAllLines(Paths.get("src/main/resources/plugin.yml"), StandardCharsets.UTF_8);
        assertTrue(lines.stream().anyMatch(line -> line.startsWith("depend:") && line.matches(".*[\\[ ,]EverNifeCore[\\] ,].*")),
                "plugin.yml must list EverNifeCore under depend: " + lines);
        assertFalse(lines.stream().anyMatch(line -> line.startsWith("loadbefore:") && line.contains("EverNifeCore")),
                "plugin.yml must not load before EverNifeCore: " + lines);
    }
}
