package br.com.finalcraft.finaleconomy.common.economy;

import br.com.finalcraft.evernifecore.EverNifeCore;
import br.com.finalcraft.evernifecore.ecplugin.ECPluginData;
import br.com.finalcraft.evernifecore.economy.BalanceChangeEvent;
import br.com.finalcraft.evernifecore.economy.Currencies;
import br.com.finalcraft.evernifecore.economy.CurrencyOwner;
import br.com.finalcraft.evernifecore.economy.EcoResponse;
import br.com.finalcraft.evernifecore.economy.TransferEvent;
import br.com.finalcraft.evernifecore.eventbus.ECEventBus;
import br.com.finalcraft.evernifecore.logic.Caller;
import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.finaleconomy.common.FinalEconomy;
import br.com.finalcraft.finaleconomy.common.config.ConfigManager;
import br.com.finalcraft.finaleconomy.common.data.FEPlayerData;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * The balance operations behind every economy bridge this plugin publishes, and the ONLY place it
 * resolves a section synchronously.
 *
 * <p><b>Why synchronous at all.</b> This plugin IMPLEMENTS an interface owned by somebody else: a
 * shop calls {@code Economy.withdraw(...)} on the server thread, inside a click event, and the
 * signature has to hand back a number right there - there is no continuation to hang a
 * {@code thenAccept} on. The answer is not a scattered {@code join()}: it is having the data in
 * memory already, which is what an account row being resident while a member is online gives for
 * free. {@link #sectionOf(UUID)} is the single documented fallback for the player who is not.</p>
 *
 * <p><b>Every change is announced once</b>, as the core's {@link BalanceChangeEvent} on the
 * {@code money} currency ({@link Currencies#money()}), owner {@link CurrencyOwner#player} of the account.
 * A change the core itself asked for (through {@link FinalEconomyProvider}) is announced by the core;
 * every other one - a Vault bridge, a command - is announced here.</p>
 */
public class EconomyService {

    /**
     * That player's balance section, resolved without leaving this thread.
     *
     * <p>Answers from the cache while any member of the account is online. The {@code join()} is the
     * fallback for everybody else, and it is the only blocking read in this plugin.</p>
     *
     * @return the section, or {@code null} for a uuid this server has never seen
     */
    public static FEPlayerData sectionOf(UUID playerUuid) {
        FEPlayerData loaded = PlayerController.getLoadedAccountSection(playerUuid, FEPlayerData.class);
        return loaded != null ? loaded : PlayerController.getAccountSection(playerUuid, FEPlayerData.class).join();
    }

    /** Zero for a player this server has never seen - there is no money there. */
    public static BigDecimal getBalance(UUID uuid) {
        FEPlayerData section = sectionOf(uuid);
        return section == null ? BigDecimal.ZERO : section.getMoney();
    }

    public static boolean has(UUID uuid, BigDecimal amount) {
        FEPlayerData section = sectionOf(uuid);
        return section == null ? amount.signum() <= 0 : section.has(amount);
    }

    /** Takes {@code amount}, or refuses without moving anything when the balance does not cover it. */
    public static EcoResponse withdraw(UUID uuid, BigDecimal amount) {
        return withdraw(uuid, amount, true);
    }

    /** Adds {@code amount}; zero succeeds as a no-op. */
    public static EcoResponse deposit(UUID uuid, BigDecimal amount) {
        return deposit(uuid, amount, true);
    }

    /** Sets the balance to {@code amount}; setting the balance the account already has succeeds. */
    public static EcoResponse set(UUID uuid, BigDecimal amount) {
        return set(uuid, amount, true);
    }

    static EcoResponse withdraw(UUID uuid, BigDecimal amount, boolean announce) {
        if (amount.signum() < 0) {
            return EcoResponse.invalidAmount(amount);
        }
        FEPlayerData section = sectionOf(uuid);
        if (section == null) {
            return unknownPlayer(uuid, amount);
        }
        EcoResponse taken = section.take(amount);
        if (announce && taken.isSuccess()) {
            announce(section, taken.getBalance().add(FEPlayerData.atScale(amount)), taken.getBalance(), BalanceChangeEvent.Cause.TAKE);
        }
        return taken;
    }

    static EcoResponse deposit(UUID uuid, BigDecimal amount, boolean announce) {
        if (amount.signum() < 0) {
            return EcoResponse.invalidAmount(amount);
        }
        FEPlayerData section = sectionOf(uuid);
        if (section == null) {
            return unknownPlayer(uuid, amount);
        }
        BigDecimal after = section.give(amount);
        if (announce) {
            announce(section, after.subtract(FEPlayerData.atScale(amount)), after, BalanceChangeEvent.Cause.GIVE);
        }
        return EcoResponse.success(amount, after);
    }

    static EcoResponse set(UUID uuid, BigDecimal amount, boolean announce) {
        if (amount.signum() < 0) {
            return EcoResponse.invalidAmount(amount);
        }
        FEPlayerData section = sectionOf(uuid);
        if (section == null) {
            return unknownPlayer(uuid, amount);
        }
        BigDecimal before = section.set(amount);
        if (announce) {
            announce(section, before, section.getMoney(), BalanceChangeEvent.Cause.SET);
        }
        return EcoResponse.success(amount, section.getMoney());
    }

    /**
     * Moves {@code amount} from one player's wallet to another's: the payer's take is atomic, and when the
     * receiver cannot be credited the money goes back to the payer. Two identities linked into one account
     * share the wallet, so a transfer between them is refused before anything moves. One
     * {@link TransferEvent} for every transfer that reached a wallet.
     *
     * @return the take's answer on success (the payer's new balance), otherwise why nothing moved
     */
    public static EcoResponse transfer(UUID from, UUID to, BigDecimal amount) {
        if (amount.signum() < 0) {
            return EcoResponse.invalidAmount(amount);
        }
        FEPlayerData payer = sectionOf(from);
        if (payer == null) {
            return unknownPlayer(from, amount);
        }
        if (amount.signum() == 0) {
            return EcoResponse.success(amount, payer.getMoney()); //nothing reaches a wallet, so nothing is announced
        }
        FEPlayerData receiver = sectionOf(to);
        if (receiver != null && receiver.getAccountId().equals(payer.getAccountId())) {
            return EcoResponse.providerError(amount, payer.getMoney(),
                    "Both players share one wallet (linked identities) - a transfer between them would move nothing");
        }

        EcoResponse take = payer.take(amount);
        if (!take.isSuccess()) {
            transferred(from, to, amount, take, null, null);
            return take;
        }
        announce(payer, take.getBalance().add(FEPlayerData.atScale(amount)), take.getBalance(), BalanceChangeEvent.Cause.TRANSFER_OUT);

        if (receiver == null) {
            EcoResponse give = unknownPlayer(to, amount);
            BigDecimal refunded = payer.give(amount);
            announce(payer, refunded.subtract(FEPlayerData.atScale(amount)), refunded, BalanceChangeEvent.Cause.TRANSFER_REFUND);
            transferred(from, to, amount, take, give, EcoResponse.success(amount, refunded));
            return give;
        }

        BigDecimal received = receiver.give(amount);
        announce(receiver, received.subtract(FEPlayerData.atScale(amount)), received, BalanceChangeEvent.Cause.TRANSFER_IN);
        transferred(from, to, amount, take, EcoResponse.success(amount, received), null);
        return take;
    }

    private static void announce(FEPlayerData section, BigDecimal before, BigDecimal after, BalanceChangeEvent.Cause cause) {
        if (before.compareTo(after) == 0) return;
        ECEventBus.global().postIfListened(BalanceChangeEvent.class, () -> new BalanceChangeEvent(Currencies.money(),
                CurrencyOwner.player(section.getAccountId()), before, after, cause, caller(cause.name().toLowerCase())));
    }

    private static void transferred(UUID from, UUID to, BigDecimal amount, EcoResponse take, EcoResponse give, EcoResponse refund) {
        ECEventBus.global().postIfListened(TransferEvent.class, () -> new TransferEvent(Currencies.money(),
                CurrencyOwner.player(from), CurrencyOwner.player(to), amount, take, give, refund, caller("transfer")));
    }

    /** Who moved the money: this plugin, or the core while this plugin is not running (a test). */
    private static Caller caller(String origin) {
        FinalEconomy plugin = FinalEconomy.get();
        ECPluginData owner = plugin != null ? plugin.getPluginData() : EverNifeCore.getEcPluginData();
        return Caller.of(owner, origin);
    }

    private static EcoResponse unknownPlayer(UUID uuid, BigDecimal amount) {
        return EcoResponse.providerError(amount, BigDecimal.ZERO,
                "No player with uuid " + uuid + " is known to this server - it gets a balance on its first join");
    }

    /** How this economy renders a raw amount for another plugin. */
    public static String format(BigDecimal amount) {
        return ConfigManager.settings.getMoneyFormat().format(amount);
    }
}
