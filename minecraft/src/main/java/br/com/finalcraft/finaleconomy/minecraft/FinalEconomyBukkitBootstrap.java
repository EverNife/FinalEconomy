package br.com.finalcraft.finaleconomy.minecraft;

import br.com.finalcraft.evernifecore.ecplugin.ECPluginData;
import br.com.finalcraft.evernifecore.ecplugin.ECPluginManager;
import br.com.finalcraft.finaleconomy.common.FinalEconomy;
import br.com.finalcraft.finaleconomy.common.economy.FinalEconomyProvider;
import br.com.finalcraft.finaleconomy.minecraft.vault.FinalEconomyVault1;
import br.com.finalcraft.finaleconomy.minecraft.vault.VaultUnlockedIntegration;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Server;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;

/**
 * The Bukkit side of {@link FinalEconomy}: the shared wiring plus publishing this plugin as the server's
 * economy. {@link FinalEconomyBukkitPlugin} drives it from its own enable and disable, since the Bukkit
 * main class cannot extend EverNifeCore's plugin base.
 */
public class FinalEconomyBukkitBootstrap implements FinalEconomy {

    private final FinalEconomyBukkitPlugin plugin;
    private final FinalEconomyVault1 vaultEconomy = new FinalEconomyVault1();

    public FinalEconomyBukkitBootstrap(FinalEconomyBukkitPlugin plugin) {
        this.plugin = plugin;
    }

    /** The core keys a plugin's data by its Bukkit instance, never by this delegate. */
    @Override
    public ECPluginData getPluginData() {
        return ECPluginManager.getOrCreateECorePluginData(plugin);
    }

    /**
     * Registered after the shared wiring, not before it: the balance section has to be registered
     * before anything can be charged through these services. Both are inside the same enable, so
     * they are still up before any other plugin is asked to work.
     */
    @Override
    public void onECPluginEnablePost() {
        ServicesManager servicesManager = plugin.getServer().getServicesManager();

        getLog().info("Integrating to VAULT...");
        servicesManager.register(Economy.class, vaultEconomy, plugin, ServicePriority.Highest);

        if (VaultUnlockedIntegration.isPresent()) {
            getLog().info("Integrating to VAULT v2...");
            VaultUnlockedIntegration.register(servicesManager, plugin);
        }

        FinalEconomyProvider.install(vaultEconomy);
    }

    /**
     * The shared first tick registers the commands after the server has already built the command
     * tree it sends to players; on a hybrid (Arclight) a player then gets "Unknown command" for them
     * while the console runs them fine. Rebuilding that tree right after puts them in.
     */
    @Override
    public Runnable runOnFirstTick() {
        Runnable registerCommands = FinalEconomy.super.runOnFirstTick();
        return () -> {
            registerCommands.run();
            syncCommandsToPlayers();
        };
    }

    //CraftServer#syncCommands is not Bukkit API, and does not exist before 1.13 (no command tree to send)
    private void syncCommandsToPlayers() {
        Server server = plugin.getServer();
        try {
            server.getClass().getMethod("syncCommands").invoke(server);
        } catch (NoSuchMethodException legacyServer) {
            //nothing to sync
        } catch (ReflectiveOperationException e) {
            getLog().warning("Could not send the commands to the players' command tree: {}", e.toString());
        }
    }

    @Override
    public void onECPluginShutdownPost() {
        FinalEconomyProvider.uninstall();
        ServicesManager servicesManager = plugin.getServer().getServicesManager();
        servicesManager.unregister(Economy.class, vaultEconomy);
        if (VaultUnlockedIntegration.isPresent()) {
            VaultUnlockedIntegration.unregister(servicesManager);
        }
    }
}
