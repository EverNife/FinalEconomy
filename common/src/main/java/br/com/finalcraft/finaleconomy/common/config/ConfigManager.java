package br.com.finalcraft.finaleconomy.common.config;

import br.com.finalcraft.everyconfig.config.Config;
import br.com.finalcraft.evernifecore.config.ConfigFactory;
import br.com.finalcraft.evernifecore.ecplugin.ECPluginData;
import br.com.finalcraft.evernifecore.locale.scanner.FCLocaleScanner;
import br.com.finalcraft.finaleconomy.common.command.CMDBalance;
import br.com.finalcraft.finaleconomy.common.command.CMDBalanceTop;
import br.com.finalcraft.finaleconomy.common.command.CMDFinalEconomy;
import br.com.finalcraft.finaleconomy.common.command.CMDPay;

/**
 * Owns the plugin's config file and the order it loads in. Reading a block is not its job:
 * {@link FESettings} owns the keys.
 */
public class ConfigManager {

    private static final String LEGACY_LOCALE_KEY = "Settings.moneyFormatLocale";
    private static final String LOCALE_KEY = "Settings.Money.locale";

    public static Config mainConfig;
    public static FESettings settings;


    public static void initialize(ECPluginData plugin) {
        mainConfig = ConfigFactory.open(plugin, "config.yml");
        loadState();

        // Populate the static LocaleMessage fields of every holder class. The command classes are
        // scanned by the framework too when they are registered; listing them here is what guarantees
        // their keys reach lang_XX.yml even for a command that ends up not being registered.
        FCLocaleScanner.scanForLocale(plugin, false, CMDBalance.class);
        FCLocaleScanner.scanForLocale(plugin, false, CMDBalanceTop.class);
        FCLocaleScanner.scanForLocale(plugin, false, CMDFinalEconomy.class);
        FCLocaleScanner.scanForLocale(plugin, false, CMDPay.class);
    }

    /** Re-read config.yml from disk. Safe to call from the reload hook or a command. */
    public static void reload() {
        mainConfig.reload();
        loadState();
    }

    private static void loadState() {
        boolean moved = moveLegacyKeys(mainConfig);
        settings = new FESettings(mainConfig);
        if (moved || mainConfig.hasNewSeededDefaults()) {
            mainConfig.save();
            mainConfig.clearNewSeededDefaults();
        }
    }

    /**
     * Moves what a 1.x config.yml holds under {@code Settings.moneyFormatLocale} to
     * {@code Settings.Money.locale}. A value already under the new key wins, and the old key is then
     * left untouched.
     *
     * @return whether anything moved, so the caller knows the file needs saving
     */
    static boolean moveLegacyKeys(Config config) {
        if (!config.contains(LEGACY_LOCALE_KEY) || config.contains(LOCALE_KEY)) return false;
        config.setValue(LOCALE_KEY, config.getValue(LEGACY_LOCALE_KEY));
        config.setValue(LEGACY_LOCALE_KEY, null);
        return true;
    }
}
