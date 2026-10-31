package br.com.finalcraft.finaleconomy.common.command;

import br.com.finalcraft.evernifecore.api.common.commandsender.FCommandSender;
import br.com.finalcraft.evernifecore.commands.finalcmd.annotations.Arg;
import br.com.finalcraft.evernifecore.commands.finalcmd.annotations.FinalCMD;
import br.com.finalcraft.evernifecore.ecplugin.ECPluginManager;
import br.com.finalcraft.evernifecore.locale.FCLocale;
import br.com.finalcraft.evernifecore.locale.LocaleMessage;
import br.com.finalcraft.evernifecore.locale.LocaleType;
import br.com.finalcraft.everylibs.util.FCMathUtil;
import br.com.finalcraft.finaleconomy.common.FinalEconomy;
import br.com.finalcraft.finaleconomy.common.PermissionNodes;
import br.com.finalcraft.finaleconomy.common.config.ConfigManager;
import br.com.finalcraft.evernifecore.playerdata.PlayerData;
import br.com.finalcraft.finaleconomy.common.data.FEPlayerData;
import br.com.finalcraft.finaleconomy.common.economy.EconomyService;
import br.com.finalcraft.finaleconomy.common.network.NetworkMode;
import br.com.finalcraft.finaleconomy.common.network.NetworkStats;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * The plugin's command: administering balances, and reloading it.
 *
 * <p>Amounts arrive as {@code Double} because that is what a human types and what the argument
 * parser produces; they become a {@link BigDecimal} at this boundary, so the exactness the balance is
 * kept with starts here instead of after a round of binary arithmetic.</p>
 *
 * <p>The target is declared as a {@code PlayerData}, not as the balance row: the wallet belongs to the
 * account and carries no name or online state, and every message here says whose balance moved. One
 * token buys both.</p>
 */
@FinalCMD(
        aliases = {"finaleconomy", "feeco", "eco", "economy"},
        permission = PermissionNodes.COMMAND_ECO
)
public class CMDFinalEconomy {

    // -----------------------------------------------------------------------------------------------------------------------------//
    // GIVE
    // -----------------------------------------------------------------------------------------------------------------------------//

    @FCLocale(lang = LocaleType.EN_US, text = "§2§l ▶ §a$${amount} added to ${receiver} account. New balance: §e$${balance}")
    @FCLocale(lang = LocaleType.PT_BR, text = "§2§l ▶ §a$${amount} adicionado ao jogador §e${receiver}§a. Novo Saldo: §e$${balance}")
    public static LocaleMessage GIVE_SUCCESS;

    @FCLocale(lang = LocaleType.EN_US, text = "§2§l ▶ §a$${amount} was added to your account. New balance: §e$${balance}")
    @FCLocale(lang = LocaleType.PT_BR, text = "§2§l ▶ §a$${amount} foi adicionado a sua conta. Novo Saldo: §e$${balance}")
    public static LocaleMessage MONEY_WAS_ADDED_TO_YOUR_ACCOUNT;

    @FinalCMD.SubCMD(
            subcmd = {"give", "add"},
            locales = {
                    @FCLocale(lang = LocaleType.EN_US, text = "§bGive a specific amount of money to a player!"),
                    @FCLocale(lang = LocaleType.PT_BR, text = "§bDá uma quantidade específica de dinheiro para um jogador!")
            }
    )
    public void give(FCommandSender sender, @Arg("<Player>") PlayerData target,
                     @Arg(value = "<Amount>", context = "[0.01:*]") Double amount) {
        FEPlayerData wallet = walletOf(target);
        EconomyService.deposit(target.getUniqueId(), BigDecimal.valueOf(amount));

        GIVE_SUCCESS
                .addPlaceholder("receiver", target.getName())
                .addPlaceholder("amount", FCMathUtil.toString(amount))
                .addPlaceholder("balance", wallet.getMoneyFormatted())
                .send(sender);

        if (ConfigManager.settings.getNotification().isNotifyOnEcoGive() && target.isPlayerOnline()) {
            MONEY_WAS_ADDED_TO_YOUR_ACCOUNT
                    .addPlaceholder("amount", FCMathUtil.toString(amount))
                    .addPlaceholder("balance", wallet.getMoneyFormatted())
                    .send(target.getPlayer());
        }
    }

    // -----------------------------------------------------------------------------------------------------------------------------//
    // TAKE
    // -----------------------------------------------------------------------------------------------------------------------------//

    @FCLocale(lang = LocaleType.EN_US, text = "§e§l ▶ §c${payer} does not have enough money. His balance: §e$${balance}")
    @FCLocale(lang = LocaleType.PT_BR, text = "§e§l ▶ §c${payer} não possui dinheiro suficiente. Seu saldo é: §e$${balance}")
    public static LocaleMessage NOT_ENOUGH_MONEY;

    @FCLocale(lang = LocaleType.EN_US, text = "§2§l ▶ §a$${amount} taken from ${payer}'s account. New balance: §e$${balance}")
    @FCLocale(lang = LocaleType.PT_BR, text = "§2§l ▶ §a$${amount} removido do jogador ${payer}. Novo Saldo: §e$${balance}")
    public static LocaleMessage TAKE_SUCCESS;

    @FCLocale(lang = LocaleType.EN_US, text = "§2§l ▶ §e$${amount} was removed from your account. New balance: §e$${balance}")
    @FCLocale(lang = LocaleType.PT_BR, text = "§2§l ▶ §e$${amount} foi removido da sua conta. Novo Saldo: §e$${balance}")
    public static LocaleMessage MONEY_WAS_REMOVED_FROM_YOUR_ACCOUNT;

    @FinalCMD.SubCMD(
            subcmd = {"take", "remove"},
            locales = {
                    @FCLocale(lang = LocaleType.EN_US, text = "§bRemove a specific amount of money from a player!"),
                    @FCLocale(lang = LocaleType.PT_BR, text = "§bRemove uma quantidade específica de dinheiro de um jogador!")
            }
    )
    public void take(FCommandSender sender, @Arg("<Player>") PlayerData target,
                     @Arg(value = "<Amount>", context = "[0.01:*]") Double amount) {

        FEPlayerData wallet = walletOf(target);
        BigDecimal value = BigDecimal.valueOf(amount);

        if (!EconomyService.withdraw(target.getUniqueId(), value).isSuccess()) {
            NOT_ENOUGH_MONEY
                    .addPlaceholder("payer", target.getName())
                    .addPlaceholder("amount", FCMathUtil.toString(amount))
                    .addPlaceholder("balance", wallet.getMoneyFormatted())
                    .send(sender);
            return;
        }

        TAKE_SUCCESS
                .addPlaceholder("payer", target.getName())
                .addPlaceholder("amount", FCMathUtil.toString(amount))
                .addPlaceholder("balance", wallet.getMoneyFormatted())
                .send(sender);

        if (ConfigManager.settings.getNotification().isNotifyOnEcoTake() && target.isPlayerOnline()) {
            MONEY_WAS_REMOVED_FROM_YOUR_ACCOUNT
                    .addPlaceholder("amount", FCMathUtil.toString(amount))
                    .addPlaceholder("balance", wallet.getMoneyFormatted())
                    .send(target.getPlayer());
        }
    }

    // -----------------------------------------------------------------------------------------------------------------------------//
    // SET
    // -----------------------------------------------------------------------------------------------------------------------------//

    @FCLocale(lang = LocaleType.EN_US, text = "§2§l ▶ §a${player}'s balance was set to §e$${balance}")
    @FCLocale(lang = LocaleType.PT_BR, text = "§2§l ▶ §aO Saldo do jogador ${player} foi definido para §e$${balance}")
    public static LocaleMessage SET_SUCCESS;

    @FCLocale(lang = LocaleType.EN_US, text = "§2§l ▶ §eYour balance was changed from $${old_balance} to $${new_balance}.")
    @FCLocale(lang = LocaleType.PT_BR, text = "§2§l ▶ §eSeu saldo foi alterado de $${old_balance} para $${new_balance}.")
    public static LocaleMessage MONEY_WAS_SET_FOR_YOUR_ACCOUNT;

    @FinalCMD.SubCMD(
            subcmd = {"set"},
            locales = {
                    @FCLocale(lang = LocaleType.EN_US, text = "§bSet a player's balance to a specific amount!"),
                    @FCLocale(lang = LocaleType.PT_BR, text = "§bDefina o saldo de um jogador para um valor específico!")
            }
    )
    public void set(FCommandSender sender, @Arg("<Player>") PlayerData target,
                    @Arg(value = "<Amount>", context = "[0:*]") Double amount) {
        FEPlayerData wallet = walletOf(target);
        String oldBalance = wallet.getMoneyFormatted();
        EconomyService.set(target.getUniqueId(), BigDecimal.valueOf(amount));

        SET_SUCCESS
                .addPlaceholder("player", target.getName())
                .addPlaceholder("balance", wallet.getMoneyFormatted())
                .send(sender);

        if (ConfigManager.settings.getNotification().isNotifyOnEcoSet() && target.isPlayerOnline()) {
            MONEY_WAS_SET_FOR_YOUR_ACCOUNT
                    .addPlaceholder("old_balance", oldBalance)
                    .addPlaceholder("new_balance", wallet.getMoneyFormatted())
                    .send(target.getPlayer());
        }
    }

    // -----------------------------------------------------------------------------------------------------------------------------//
    // DEBUG
    // -----------------------------------------------------------------------------------------------------------------------------//

    @FCLocale(lang = LocaleType.EN_US, text = "§6Network mode: §e${mode} §7(${reason})")
    public static LocaleMessage DEBUG_NETWORK_MODE;

    @FCLocale(lang = LocaleType.EN_US, text = "§6Accounts under attention now: §e${count} §7(${notices} remote notices so far)")
    public static LocaleMessage DEBUG_NETWORK_ATTENTION;

    @FCLocale(lang = LocaleType.EN_US, text = "§6Synchronous reloads: §e${count} §7(average ${average} ms, max ${max} ms)")
    public static LocaleMessage DEBUG_NETWORK_RELOADS;

    @FCLocale(lang = LocaleType.EN_US, text = "§6Spend writes: §e${immediate} §6immediate, §e${grouped} §6grouped")
    public static LocaleMessage DEBUG_NETWORK_WRITES;

    @FCLocale(lang = LocaleType.EN_US, text = "§6Write conflicts resolved by delta: §e${count}")
    public static LocaleMessage DEBUG_NETWORK_CONFLICTS;

    @FCLocale(lang = LocaleType.EN_US, text = "§6Negative balances left by a merge (audited debt): §e${count}")
    public static LocaleMessage DEBUG_NETWORK_DEBTS;

    @FCLocale(lang = LocaleType.EN_US, text = "§cUnknown debug topic '${topic}'. Topics: network")
    @FCLocale(lang = LocaleType.PT_BR, text = "§cTópico de debug desconhecido '${topic}'. Tópicos: network")
    public static LocaleMessage DEBUG_UNKNOWN_TOPIC;

    @FinalCMD.SubCMD(
            subcmd = {"debug"},
            permission = PermissionNodes.COMMAND_DEBUG,
            locales = {
                    @FCLocale(lang = LocaleType.EN_US, text = "§bShow how the economy behaves across servers (topic: network)."),
                    @FCLocale(lang = LocaleType.PT_BR, text = "§bMostra como a economia se comporta entre servidores (tópico: network).")
            }
    )
    public void debug(FCommandSender sender, @Arg("<topic>") String topic) {
        if (!topic.equalsIgnoreCase("network")) {
            DEBUG_UNKNOWN_TOPIC.addPlaceholder("topic", topic).send(sender);
            return;
        }
        NetworkMode mode = NetworkMode.get();
        NetworkStats stats = mode.getStats();
        DEBUG_NETWORK_MODE.addPlaceholder("mode", mode.getResolved().name()).addPlaceholder("reason", mode.getReason()).send(sender);
        DEBUG_NETWORK_ATTENTION.addPlaceholder("count", mode.countAttentive()).addPlaceholder("notices", stats.getAttentionEntries()).send(sender);
        DEBUG_NETWORK_RELOADS.addPlaceholder("count", stats.getSyncReloads())
                .addPlaceholder("average", String.format(Locale.ROOT, "%.1f", stats.getSyncReloadAverageMillis()))
                .addPlaceholder("max", String.format(Locale.ROOT, "%.1f", stats.getSyncReloadMaxMillis()))
                .send(sender);
        DEBUG_NETWORK_WRITES.addPlaceholder("immediate", stats.getImmediateWrites()).addPlaceholder("grouped", stats.getGroupedWrites()).send(sender);
        DEBUG_NETWORK_CONFLICTS.addPlaceholder("count", stats.getConflictsByDelta()).send(sender);
        DEBUG_NETWORK_DEBTS.addPlaceholder("count", stats.getDebtsByMerge()).send(sender);
    }

    // -----------------------------------------------------------------------------------------------------------------------------//
    // RELOAD
    // -----------------------------------------------------------------------------------------------------------------------------//

    @FinalCMD.SubCMD(
            subcmd = {"reload"},
            permission = PermissionNodes.COMMAND_RELOAD,
            locales = {
                    @FCLocale(lang = LocaleType.EN_US, text = "§bReload this plugin's configuration!"),
                    @FCLocale(lang = LocaleType.PT_BR, text = "§bRecarrega a configuração deste plugin!")
            }
    )
    public void reload(FCommandSender sender) {
        ECPluginManager.reloadPlugin(sender, FinalEconomy.get().getPluginData());
    }

    /** The account row behind a named player. Resolved here rather than injected, so the same token
     *  also answers the name and the online state every message below needs. */
    private static FEPlayerData walletOf(PlayerData playerData) {
        return EconomyService.sectionOf(playerData.getUniqueId());
    }

}
