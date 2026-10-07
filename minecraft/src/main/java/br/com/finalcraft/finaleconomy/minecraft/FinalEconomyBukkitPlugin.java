package br.com.finalcraft.finaleconomy.minecraft;

import br.com.finalcraft.evernifecore.ecplugin.annotations.ECPlugin;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Bukkit entry point, and deliberately a plain {@link JavaPlugin}.
 *
 * <p>{@code loadbefore: [EverNifeCore]} makes Bukkit build this class before EverNifeCore's jar is on
 * any class loader, so neither its superclass nor its interfaces may be EverNifeCore types - the class
 * would fail to load. Everything that names the core lives in {@link FinalEconomyBukkitBootstrap},
 * which is first touched in {@link #onEnable()}, when every plugin jar has been loaded.</p>
 *
 * <p>The same order works against it on the way out: Bukkit disables EverNifeCore first and closes its
 * class loader, so this plugin shuts its bootstrap down when the core's disable is announced, while
 * the core is still up.</p>
 */
@ECPlugin(
        spigotID = "97740",
        bstatsID = "13365"
)
public class FinalEconomyBukkitPlugin extends JavaPlugin implements Listener {

    private FinalEconomyBukkitBootstrap bootstrap;

    @Override
    public void onEnable() {
        try {
            bootstrap = new FinalEconomyBukkitBootstrap(this);
        } catch (NoClassDefFoundError coreMissing) {
            for (int i = 0; i < 10; i++) {
                getLogger().severe("FinalEconomy Requires the plugin 'EverNifeCore' to work!");
            }
            throw coreMissing;
        }
        getServer().getPluginManager().registerEvents(this, this);
        bootstrap.runECPluginEnable();
    }

    /** Fired before the core's own disable runs and before its classes are unloaded. */
    @EventHandler
    public void onCoreDisable(PluginDisableEvent event) {
        if (event.getPlugin().getName().equals("EverNifeCore")) {
            shutdownBootstrap();
        }
    }

    @Override
    public void onDisable() {
        shutdownBootstrap();
    }

    private void shutdownBootstrap() {
        if (bootstrap != null) {
            bootstrap.runECPluginShutdown();
            bootstrap = null;
        }
    }

    /**
     * EverNifeCore looks for the reload hook on the Bukkit main class, which is why it is declared here
     * and not only on the shared bootstrap: {@code /evernifecore reload} reaches this plugin right after the core.
     */
    @ECPlugin.Reload(reloadAfter = "EverNifeCore")
    public void reload() {
        bootstrap.onECPluginReload();
    }
}
