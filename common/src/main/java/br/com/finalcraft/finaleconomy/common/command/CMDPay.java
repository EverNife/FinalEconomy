package br.com.finalcraft.finaleconomy.common.command;

import br.com.finalcraft.evernifecore.economy.EcoResponse;
import br.com.finalcraft.evernifecore.api.common.player.FPlayer;
import br.com.finalcraft.evernifecore.commands.finalcmd.annotations.Arg;
import br.com.finalcraft.evernifecore.commands.finalcmd.annotations.FinalCMD;
import br.com.finalcraft.evernifecore.locale.FCLocale;
import br.com.finalcraft.evernifecore.locale.LocaleMessage;
import br.com.finalcraft.evernifecore.locale.LocaleType;
import br.com.finalcraft.everylibs.util.FCMathUtil;
import br.com.finalcraft.finaleconomy.common.PermissionNodes;
import br.com.finalcraft.evernifecore.playerdata.PlayerData;
import br.com.finalcraft.finaleconomy.common.data.FEPlayerData;
import br.com.finalcraft.finaleconomy.common.economy.EconomyService;

import java.math.BigDecimal;

public class CMDPay {

    @FCLocale(lang = LocaleType.EN_US, text = "§e§l ▶ §cYou do not have enough money. Current balance: §e$${balance}")
    @FCLocale(lang = LocaleType.PT_BR, text = "§e§l ▶ §cVocê não tem dinheiro suficiente. Seu saldo atual: §e$${balance}")
    public static LocaleMessage NOT_ENOUGH_MONEY;

    @FCLocale(lang = LocaleType.EN_US, text = "§2§l ▶ §aYou have paid $${amount} to ${receiver}.")
    @FCLocale(lang = LocaleType.PT_BR, text = "§2§l ▶ §aVocê pagou $${amount} para o jogador ${receiver}.")
    public static LocaleMessage PAY_SUCCESS_SENDER;

    @FCLocale(lang = LocaleType.EN_US, text = "§2§l ▶ §aYou have received $${amount} from ${payer}.")
    @FCLocale(lang = LocaleType.PT_BR, text = "§2§l ▶ §aVocê recebeu $${amount} do jogador ${payer}.")
    public static LocaleMessage PAY_SUCCESS_RECEIVER;

    @FCLocale(lang = LocaleType.EN_US, text = "§e§l ▶ §c${receiver} shares your wallet - a payment would not move any money.")
    @FCLocale(lang = LocaleType.PT_BR, text = "§e§l ▶ §c${receiver} usa a mesma carteira que você - o pagamento não moveria dinheiro nenhum.")
    public static LocaleMessage SAME_WALLET;

    @FinalCMD(
            aliases = {"fepay", "pay", "pagar"},
            permission = PermissionNodes.COMMAND_PAY
    )
    public void pay(FPlayer player, FEPlayerData playerData, @Arg("<Player>") PlayerData target,
                    @Arg(value = "<Amount>", context = "[0.01:*]") Double amount) {

        FEPlayerData targetWallet = EconomyService.sectionOf(target.getUniqueId());
        BigDecimal value = BigDecimal.valueOf(amount);

        if (targetWallet.getAccountId().equals(playerData.getAccountId())) {
            SAME_WALLET
                    .addPlaceholder("receiver", target.getName())
                    .send(player);
            return;
        }

        EcoResponse paid = EconomyService.transfer(player.getUniqueId(), target.getUniqueId(), value);
        if (!paid.isSuccess()) {
            NOT_ENOUGH_MONEY
                    .addPlaceholder("balance", playerData.getMoneyFormatted())
                    .send(player);
            return;
        }

        PAY_SUCCESS_SENDER
                .addPlaceholder("amount", FCMathUtil.toString(amount))
                .addPlaceholder("receiver", target.getName())
                .send(player);

        if (target.isPlayerOnline()) {
            PAY_SUCCESS_RECEIVER
                    .addPlaceholder("amount", FCMathUtil.toString(amount))
                    .addPlaceholder("payer", player.getName())
                    .send(target.getPlayer());
        }
    }

}
