package br.com.finalcraft.finaleconomy.hytale;

import br.com.finalcraft.evernifecore.ecplugin.annotations.ECPlugin;
import br.com.finalcraft.evernifecore.hytale.ecplugin.ECHytalePlugin;
import br.com.finalcraft.finaleconomy.common.FinalEconomy;
import br.com.finalcraft.finaleconomy.common.economy.FinalEconomyProvider;
import br.com.finalcraft.finaleconomy.hytale.vault.VaultUnlockedIntegration;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;

/**
 * Hytale entry point. The shared wiring lives in {@link FinalEconomy}; only publishing this plugin as
 * the server's economy is platform-specific - and on Hytale that is the Vault 2 bridge, which is the
 * only economy contract this platform has.
 */
@ECPlugin
public class FinalEconomyHytalePlugin extends ECHytalePlugin implements FinalEconomy {

    public FinalEconomyHytalePlugin(JavaPluginInit init) {
        super(init);
    }

    @Override
    public void onECPluginEnablePost() {
        Object vaultEconomy = null;
        if (VaultUnlockedIntegration.isPresent()) {
            getLog().info("Integrating to VAULT v2...");
            vaultEconomy = VaultUnlockedIntegration.register();
        } else {
            getLog().warning("VaultUnlocked was not found - only EverNifeCore plugins can reach this economy.");
        }
        FinalEconomyProvider.install(vaultEconomy);
    }

    @Override
    public void onECPluginShutdownPost() {
        FinalEconomyProvider.uninstall();
        if (VaultUnlockedIntegration.isPresent()) {
            VaultUnlockedIntegration.unregister();
        }
    }
}
