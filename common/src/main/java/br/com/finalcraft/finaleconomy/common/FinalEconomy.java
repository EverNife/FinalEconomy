package br.com.finalcraft.finaleconomy.common;

import br.com.finalcraft.evernifecore.ecplugin.ECBootstrap;
import br.com.finalcraft.evernifecore.ecplugin.ECPluginData;
import br.com.finalcraft.evernifecore.ecplugin.IECPluginBootstrap;
import br.com.finalcraft.evernifecore.ecplugin.annotations.ECPlugin;
import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.finaleconomy.common.baltop.BalanceTop;
import br.com.finalcraft.finaleconomy.common.data.FEPlayerData;
import br.com.finalcraft.finaleconomy.common.network.NetworkMode;
import br.com.finalcraft.finaleconomy.common.command.CMDBalanceTop;
import br.com.finalcraft.finaleconomy.common.command.CommandRegisterer;
import br.com.finalcraft.finaleconomy.common.config.ConfigManager;
import br.com.finalcraft.finaleconomy.common.data.LegacyBalanceImporter;
import br.com.finalcraft.finaleconomy.common.data.PlayerDataRegistry;
import br.com.finalcraft.finaleconomy.common.income.ServerIncomeLedger;
import br.com.finalcraft.finaleconomy.common.placeholder.PlaceholderIntegration;

/**
 * The platform-agnostic bootstrap: every enable phase both platforms share lives here, once. Each
 * platform's main class implements it on top of its platform base class and adds its own extras
 * through {@code onECPluginEnablePost()}.
 */
public interface FinalEconomy extends IECPluginBootstrap {

    ECBootstrap<FinalEconomy> INSTANCE = ECBootstrap.of(FinalEconomy.class);

    /** The plugin running on this server, whatever the platform, or {@code null} while there is none. */
    static FinalEconomy get() {
        return INSTANCE.get();
    }

    @Override
    default void onECPluginEnable() {
        ECPluginData pd = getPluginData();

        getLog().info("Loading Configuration...");
        ConfigManager.initialize(pd);

        getLog().info("Registering PlayerData...");
        PlayerDataRegistry.registerAll(pd);

        getLog().info("Registering Placeholders...");
        PlaceholderIntegration.initialize(pd);

        CMDBalanceTop.rebuild(pd);

        NetworkMode.install(ConfigManager.settings.getNetwork(), PlayerController.getRemoteSignal(FEPlayerData.class));

        //last: a broken storage block fails here, after config, player data and placeholders are up
        ServerIncomeLedger.openOrReload(pd, ConfigManager.mainConfig, ConfigManager.settings.getServerIncome());
    }

    /**
     * Commands are registered a tick late, after every other plugin has enabled, so that the aliases
     * this plugin shares with EssentialsEco ({@code /balance}, {@code /pay}, {@code /eco}) end up
     * pointing here. The core's read of the 2.x files runs on this same tick, ahead of it, which is
     * why the amounts it landed are folded into the account rows before the ranking is read.
     */
    @Override
    default Runnable runOnFirstTick() {
        return () -> {
            getLog().info("Registering Commands...");
            CommandRegisterer.registerCommands(getPluginData());
            LegacyBalanceImporter.claimPending().thenRun(BalanceTop::invalidate);
        };
    }

    @Override
    default void onECPluginShutdown() {
        //the core closes this plugin's ranked lists, listeners and commands on its own
        ServerIncomeLedger.close();
    }

    /** The reload entry point: {@code /evernifecore reload} reaches this plugin too, right after the core. */
    @ECPlugin.Reload(reloadAfter = "EverNifeCore")
    default void reloadAfterTheCore() {
        onECPluginReload();
    }

    @Override
    default void onECPluginReload() {
        ConfigManager.reload();
        CMDBalanceTop.rebuild(getPluginData());
        NetworkMode.install(ConfigManager.settings.getNetwork(), PlayerController.getRemoteSignal(FEPlayerData.class));
        ServerIncomeLedger.openOrReload(getPluginData(), ConfigManager.mainConfig, ConfigManager.settings.getServerIncome());
    }
}
