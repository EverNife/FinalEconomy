package br.com.finalcraft.finaleconomy.minecraft;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * {@code loadbefore: [EverNifeCore]} has Bukkit build the main class while EverNifeCore's jar is on no
 * class loader yet. This loads and links it from this module's classes and the Bukkit API alone.
 */
class BukkitMainLoadsBeforeTheCoreTest {

    //by name: a class literal would load them into this test's own class loader, which has no Bukkit API
    private static final String MAIN = "br.com.finalcraft.finaleconomy.minecraft.FinalEconomyBukkitPlugin";
    private static final String BOOTSTRAP = "br.com.finalcraft.finaleconomy.minecraft.FinalEconomyBukkitBootstrap";

    @Test
    void theMainClassLinksWithoutEverNifeCore() throws Exception {
        try (URLClassLoader withoutTheCore = new URLClassLoader(classpath(), ClassLoader.getPlatformClassLoader())) {
            assertDoesNotThrow(() -> Class.forName(MAIN, true, withoutTheCore));

            //the loader really is isolated: the delegate, whose interfaces reach the core, cannot load
            assertThrows(NoClassDefFoundError.class,
                    () -> Class.forName(BOOTSTRAP, true, withoutTheCore));
        }
    }

    private static URL[] classpath() throws Exception {
        List<URL> urls = new ArrayList<>();
        for (String entry : System.getProperty("finaleconomy.mainClasses").split(File.pathSeparator)) {
            urls.add(new File(entry).toURI().toURL());
        }
        urls.add(new File(System.getProperty("finaleconomy.spigotApi")).toURI().toURL());
        return urls.toArray(new URL[0]);
    }
}
