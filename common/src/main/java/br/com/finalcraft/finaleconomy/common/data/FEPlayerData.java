package br.com.finalcraft.finaleconomy.common.data;

import br.com.finalcraft.evernifecore.EverNifeCore;
import br.com.finalcraft.evernifecore.economy.EcoResponse;
import br.com.finalcraft.evernifecore.playerdata.AccountSection;
import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.everydatabase.changefeed.ChangeEvent;
import br.com.finalcraft.everydatabase.query.Indexed;
import br.com.finalcraft.everydatabase.query.Query;
import br.com.finalcraft.everydatabase.query.QueryOptions;
import br.com.finalcraft.everylibs.util.numberwrapper.Balance;
import br.com.finalcraft.everylibs.util.numberwrapper.NumericSpec;
import br.com.finalcraft.finaleconomy.common.config.ConfigManager;
import br.com.finalcraft.finaleconomy.common.network.NetworkMode;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The balance of an ACCOUNT - one wallet, shared by every identity linked into it.
 *
 * <p>The row carries no player identity of its own: two linked players online at once hold the same
 * live instance, so a name or an online state has to come from the {@code PlayerData} the caller
 * already has.</p>
 *
 * <p><b>The balance is an exact decimal behind a compare-and-set</b> ({@link Balance} under
 * {@link NumericSpec#MONEY}): {@link #take} either takes the whole amount or nothing, whichever thread
 * calls it - two linked identities spending at once on two Hytale worlds cannot overdraw. Every change
 * runs under the section's flush lock too, because a write-conflict merge replaces the balance and a
 * debit racing it would otherwise be lost.</p>
 *
 * <p><b>A write conflict keeps both servers' money.</b> The section remembers how much THIS server
 * changed the balance since the backend last confirmed a write ({@link #getUnflushedDelta()}); a
 * conflict answers the stored balance plus that delta. The result may be below zero - money spent on
 * two servers at once - and is then logged as debt; {@link #take} refuses until it is paid back.</p>
 */
public class FEPlayerData extends AccountSection<FEPlayerData> {

    /** Money is counted to the cent; every stored balance is rounded to this scale. */
    public static final int SCALE = NumericSpec.MONEY.getScale();

    //the stored form is the plain number it always was: written by encodeMoney, read by decodeMoney
    private Balance money = Balance.of(NumericSpec.MONEY);

    /**
     * The balance as a plain double, kept in step with {@link #money} for one purpose: ordering the
     * ranking inside the backend. The storage index knows only the types in
     * {@code IndexHint.FieldType}, whose widest number is DOUBLE, so a decimal cannot carry the index
     * itself. Drop this field once the storage layer indexes decimals.
     */
    @Indexed
    private double moneyIndex = 0D;

    /** What this server changed and the backend has not confirmed yet. Guarded by the flush lock. */
    @JsonIgnore
    private transient BigDecimal unflushed = BigDecimal.ZERO;

    /** The part of {@link #unflushed} the last encode carried - what an {@code onFlushed} confirms. */
    @JsonIgnore
    private transient BigDecimal encodedDelta = BigDecimal.ZERO;

    /** Attention and spend-burst bookkeeping of the network mode. */
    @JsonIgnore
    private final transient NetworkMode.AccountState networkState = new NetworkMode.AccountState();

    public FEPlayerData() {
        // Required no-arg constructor (Jackson + transient default seeding).
    }

    // ---- stored form ------------------------------------------------------------------------------

    /** Every write passes here, so the delta it carries is captured atomically with the number written. */
    @JsonProperty("money")
    private BigDecimal encodeMoney() {
        lock.lock();
        try {
            encodedDelta = unflushed;
            return money.get();
        } finally {
            lock.unlock();
        }
    }

    @JsonProperty("money")
    private void decodeMoney(BigDecimal stored) {
        this.money = Balance.of(NumericSpec.MONEY, stored == null ? BigDecimal.ZERO : stored);
    }

    // ---- convergence ------------------------------------------------------------------------------

    /**
     * Linked identities ADD UP: fusing two wallets into one account has to keep what both held. A
     * concurrent-write conflict answers the backend's balance plus what this server changed and the
     * backend never saw - the delta of a debit made here is not dropped, and the result may be a debt.
     */
    @Override
    public FEPlayerData merge(List<FEPlayerData> others, MergeReason reason) {
        if (reason == MergeReason.WRITE_CONFLICT && !others.isEmpty()) {
            BigDecimal stored = others.get(0).getMoney();
            BigDecimal delta = getUnflushedDelta();
            FEPlayerData merged = copyOf(stored.add(delta));
            NetworkMode.get().getStats().conflictResolvedByDelta();
            if (merged.getMoney().signum() < 0) {
                NetworkMode.get().getStats().debtByMerge();
                EverNifeCore.getLog().warning("FinalEconomy: audited debt on account {} - the backend held {}, this server"
                        + " had changed it by {}, so the balance is now {}. Debits are refused until it is paid back.",
                        getAccountId(), stored.toPlainString(), delta.toPlainString(), merged.getMoney().toPlainString());
            }
            return merged;
        }

        BigDecimal total = getMoney();
        for (FEPlayerData other : others) {
            total = total.add(other.getMoney());
        }
        return copyOf(total);
    }

    private static FEPlayerData copyOf(BigDecimal balance) {
        FEPlayerData copy = new FEPlayerData();
        copy.money = Balance.of(NumericSpec.MONEY, balance);
        copy.moneyIndex = copy.money.get().doubleValue();
        return copy;
    }

    @Override
    protected void onFlushed() {
        lock.lock();
        try {
            // reason-detre: one capture slot - two writes of one row in flight at once (a forceSave racing the tick)
            // may confirm the later encode's delta early; a FIFO of captures is the upgrade if that shows up
            unflushed = unflushed.subtract(encodedDelta);
            encodedDelta = BigDecimal.ZERO;
        } finally {
            lock.unlock();
        }
    }

    @Override
    protected void onRemoteChange(ChangeEvent event) {
        NetworkMode.get().remoteChange(this, event.version());
    }

    // ---- balance ----------------------------------------------------------------------------------

    public BigDecimal getMoney() {
        return money.get();
    }

    /** Whether the balance covers {@code amount}; zero is always covered, even by a debt. */
    public boolean has(BigDecimal amount) {
        return amount.signum() == 0 || money.has(amount);
    }

    /**
     * Takes {@code amount >= 0} only if the whole of it, at the cent scale ({@link #atScale}), can leave,
     * from any thread; zero moves nothing and succeeds, debt or not. Under network attention, first
     * absorbs another server's write that this instance has not seen yet. The response carries the
     * amount asked for.
     */
    public EcoResponse take(BigDecimal amount) {
        if (amount.signum() == 0) {
            return EcoResponse.success(amount, money.get());
        }
        NetworkMode network = NetworkMode.get();
        network.beforeDebit(this);
        BigDecimal after;
        lock.lock();
        try {
            BigDecimal before = money.get();
            if (!money.tryTake(amount)) {
                return EcoResponse.insufficientFunds(amount, before);
            }
            after = changed(money.get().subtract(before)); //what left the wallet, not what was asked: a merge re-applies it
        } finally {
            lock.unlock();
        }
        network.afterDebit(this);
        return EcoResponse.success(amount, after);
    }

    /** Adds {@code amount >= 0} and returns the new balance; a gain is written on the regular flush. */
    public BigDecimal give(BigDecimal amount) {
        lock.lock();
        try {
            BigDecimal before = money.get();
            money.give(amount);
            return changed(money.get().subtract(before));
        } finally {
            lock.unlock();
        }
    }

    /**
     * Replaces the balance with {@code amount} and returns the previous one. A set never creates debt -
     * only a write-conflict merge can leave the balance below zero.
     */
    public BigDecimal set(BigDecimal amount) {
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("A balance is set to zero or more, not " + amount.toPlainString()
                    + " - only money spent on two servers at once can leave an account in debt.");
        }
        lock.lock();
        try {
            BigDecimal before = money.get();
            money.set(amount);
            changed(money.get().subtract(before));
            return before;
        } finally {
            lock.unlock();
        }
    }

    /** {@code amount} at the scale money is kept in - what a {@link #take} of it removes. */
    public static BigDecimal atScale(BigDecimal amount) {
        return NumericSpec.MONEY.round(amount);
    }

    /** Records an applied change of {@code delta}; called under the lock. Returns the balance now. */
    private BigDecimal changed(BigDecimal delta) {
        BigDecimal now = money.get();
        if (delta.signum() != 0) {
            unflushed = unflushed.add(delta);
            moneyIndex = now.doubleValue();
            markDirty();
        }
        return now;
    }

    /** What this server changed and the backend has not confirmed - what a write conflict re-applies. */
    public BigDecimal getUnflushedDelta() {
        lock.lock();
        try {
            return unflushed;
        } finally {
            lock.unlock();
        }
    }

    /** The balance rendered the way {@code Settings.Money.locale} asks for. */
    public String getMoneyFormatted() {
        return ConfigManager.settings.getMoneyFormat().format(getMoney());
    }

    // ---- network attention ------------------------------------------------------------------------

    public NetworkMode.AccountState getNetworkState() {
        return networkState;
    }

    /**
     * Every account ordered by balance, richest first, ordered in the BACKEND - no account is loaded
     * into the cache by this call. Runs async; the rows come back DETACHED, so they answer
     * {@code getAccountId()} and nothing else about who they belong to.
     *
     * @param limit how many rows to bring back, or zero/less for all of them
     */
    public static CompletableFuture<List<FEPlayerData>> rankedByBalance(int limit) {
        QueryOptions.Builder options = QueryOptions.builder().descending("moneyIndex");
        if (limit > 0) {
            options.limit(limit);
        }
        return PlayerController.queryAccountSections(FEPlayerData.class, Query.all(), options.build());
    }
}
