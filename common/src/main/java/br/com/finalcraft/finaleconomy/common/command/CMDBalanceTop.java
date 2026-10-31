package br.com.finalcraft.finaleconomy.common.command;

import br.com.finalcraft.evernifecore.api.common.commandsender.FCommandSender;
import br.com.finalcraft.evernifecore.commands.finalcmd.annotations.Arg;
import br.com.finalcraft.evernifecore.commands.finalcmd.annotations.FinalCMD;
import br.com.finalcraft.evernifecore.ecplugin.ECPluginData;
import br.com.finalcraft.evernifecore.locale.FCLocale;
import br.com.finalcraft.evernifecore.locale.LocaleMessage;
import br.com.finalcraft.evernifecore.locale.LocaleType;
import br.com.finalcraft.evernifecore.pageviewer.PageViewer;
import br.com.finalcraft.evernifecore.pageviewer.PageVisualization;
import br.com.finalcraft.evernifecore.pageviewer.theme.ClassicPageTheme;
import br.com.finalcraft.evernifecore.pageviewer.theme.PageTheme;
import br.com.finalcraft.evernifecore.ranking.RankedList;
import br.com.finalcraft.finaleconomy.common.PermissionNodes;
import br.com.finalcraft.finaleconomy.common.baltop.BalanceTop;
import br.com.finalcraft.finaleconomy.common.config.ConfigManager;
import br.com.finalcraft.finaleconomy.common.config.settings.BaltopSettings;
import br.com.finalcraft.finaleconomy.common.data.FEPlayerData;

public class CMDBalanceTop {

    @FCLocale(lang = LocaleType.EN_US, text = "§e§m-----------------------§6§l[§eBalTop§6§l]§r§e§m-----------------------§r")
    public static LocaleMessage BALTOP_PREFIX;

    @FCLocale(lang = LocaleType.EN_US, text = "§7#  ${number}:   §6${player}§r - §a$${money_formatted}")
    public static LocaleMessage BALTOP_LINE;

    @FCLocale(lang = LocaleType.EN_US, text = "")
    public static LocaleMessage BALTOP_FOOTER;

    private static PageViewer<FEPlayerData> balTop;

    /**
     * Builds the page over {@link BalanceTop}'s list from the settings currently loaded. Called again after a
     * reload, because the chrome is read from config at build time.
     */
    public static void rebuild(ECPluginData owner) {
        BaltopSettings baltop = ConfigManager.settings.getBaltop();

        ClassicPageTheme theme = PageTheme.classic();
        if (baltop.isIncludeDayOfToday()) {
            theme = theme.withDate();
        }
        if (baltop.isIncludeTotalUsersCount()) {
            theme = theme.withTotalCount();
        }

        RankedList<FEPlayerData> list = BalanceTop.rebuild(owner);
        balTop = PageViewer.of(list)
                .setPageSize(BaltopSettings.PAGE_SIZE)
                .setFormatHeader(BALTOP_PREFIX)
                .setFormatLine(BALTOP_LINE)
                .setFormatFooter(BALTOP_FOOTER)
                .theme(theme)
                .build();
    }

    @FinalCMD(
            aliases = {"febalancetop", "balancetop", "baltop", "moneytop"},
            permission = PermissionNodes.COMMAND_BALANCETOP
    )
    public void top(FCommandSender sender, @Arg("[page]") PageVisualization page) {
        balTop.send(page, sender);
    }

}
