package br.com.finalcraft.finaleconomy.common.network;

import br.com.finalcraft.evernifecore.EverNifeCore;
import br.com.finalcraft.evernifecore.playerdata.RemoteSignal;
import br.com.finalcraft.evernifecore.time.ECClock;
import br.com.finalcraft.evernifecore.time.ECScheduler;
import br.com.finalcraft.finaleconomy.common.config.settings.NetworkSettings;
import br.com.finalcraft.finaleconomy.common.data.FEPlayerData;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * How careful a debit is when several servers share the account storage ({@code Settings.Network}).
 *
 * <p>{@link Resolved#OFF} (one server, or a shared storage nobody can hear from live): a debit is a local
 * compare-and-set and the balance is written on the regular flush. {@link Resolved#ON} (a live cache-sync covers
 * the accounts): an account another server just wrote stays under attention for {@code attentionSeconds}, and a
 * debit there first absorbs that write if this instance has not seen it - at most once per remote notice; the
 * first debit of a burst is written at once and the rest of the burst grouped into one write after
 * {@code spendBatchSeconds}. A gain never opens a hole, so it always waits for the regular flush.</p>
 */
public final class NetworkMode {

    public enum Resolved { OFF, ON }

    private static volatile NetworkMode current = new NetworkMode(Resolved.OFF, new NetworkSettings(), "not configured yet");

    private final Resolved resolved;
    private final NetworkSettings settings;
    private final String reason;
    private final NetworkStats stats = new NetworkStats();
    private final Set<FEPlayerData> attentive = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private NetworkMode(Resolved resolved, NetworkSettings settings, String reason) {
        this.resolved = resolved;
        this.settings = settings;
        this.reason = reason;
    }

    /** The mode in force. Never null: {@link Resolved#OFF} until {@link #install} runs. */
    public static NetworkMode get() {
        return current;
    }

    /**
     * Resolves {@code settings} against how this server hears the account storage, puts the result in force and
     * warns when the setup cannot do what it is asked to.
     */
    public static NetworkMode install(NetworkSettings settings, RemoteSignal signal) {
        NetworkMode mode = resolve(settings, signal);
        String warning = warningFor(settings.normalizedMode(), signal);
        if (warning != null) {
            EverNifeCore.getLog().warning(warning);
        }
        current = mode;
        return mode;
    }

    /** What {@code settings} resolves to under {@code signal}; pure. */
    public static NetworkMode resolve(NetworkSettings settings, RemoteSignal signal) {
        String mode = settings.normalizedMode();
        String heard = "account storage signal " + signal;
        if (signal == RemoteSignal.NONE) {
            return new NetworkMode(Resolved.OFF, settings, "mode " + mode + ", " + heard + ": nobody else shares the storage");
        }
        if (mode.equals("off")) {
            return new NetworkMode(Resolved.OFF, settings, "mode off, " + heard);
        }
        if (mode.equals("on")) {
            return new NetworkMode(Resolved.ON, settings, "mode on, " + heard);
        }
        return signal == RemoteSignal.LIVE
                ? new NetworkMode(Resolved.ON, settings, "mode auto, " + heard + ": a live cache-sync covers the accounts")
                : new NetworkMode(Resolved.OFF, settings, "mode auto, " + heard + ": no transport, only flush conflicts tell");
    }

    static String warningFor(String mode, RemoteSignal signal) {
        if (signal == RemoteSignal.CONFLICT_ONLY && !mode.equals("off")) {
            return "FinalEconomy: the account storage is shared by several servers but no cache-sync transport covers it"
                    + " - a debit made elsewhere is only noticed on the next flush conflict (~30 s). Enable"
                    + " 'multi-server-cache-sync.redis' in EverNifeCore's storage.yml, or set 'transport: native' on a"
                    + " Mongo/PostgreSQL backend.";
        }
        if (signal == RemoteSignal.NONE && mode.equals("on")) {
            return "FinalEconomy: Settings.Network.mode 'on' has no effect on a file/H2/memory backend; it stays local.";
        }
        return null;
    }

    public Resolved getResolved() {
        return resolved;
    }

    public boolean isOn() {
        return resolved == Resolved.ON;
    }

    /** Why the mode resolved the way it did: the configured mode and the storage signal. */
    public String getReason() {
        return reason;
    }

    public NetworkSettings getSettings() {
        return settings;
    }

    public NetworkStats getStats() {
        return stats;
    }

    // ---- attention ------------------------------------------------------------------------------------------

    /**
     * Another server wrote {@code section}'s row, reaching {@code version} (negative when the transport does not
     * know it); called from the cache-sync thread.
     */
    public void remoteChange(FEPlayerData section, long version) {
        if (!isOn()) return;
        AccountState state = section.getNetworkState();
        if (version > state.announcedVersion) state.announcedVersion = version;
        state.notices.incrementAndGet();
        state.attentionUntil = now() + settings.attentionWindowMillis();
        attentive.add(section);
        stats.accountEnteredAttention();
    }

    public boolean isAttentive(FEPlayerData section) {
        return isOn() && now() < section.getNetworkState().attentionUntil;
    }

    /** How many accounts are under attention right now. */
    public int countAttentive() {
        long now = now();
        synchronized (attentive) {
            attentive.removeIf(section -> section.getNetworkState().attentionUntil <= now);
            return attentive.size();
        }
    }

    /**
     * Before a debit: under attention, when a remote notice announced a version this instance has not
     * adopted, writes it now - the write conflicts, the core merges the stored winner in (stored balance plus
     * this server's delta), and the debit then sees the network's balance. Once per notice, on the caller's
     * thread, never under the section's lock (the merge needs it).
     */
    public void beforeDebit(FEPlayerData section) {
        if (!isAttentive(section)) return;
        AccountState state = section.getNetworkState();
        long notices = state.notices.get();
        if (notices <= state.syncedNotices) return;
        state.syncedNotices = notices; //once per notice, whatever the write answers
        Long adopted = section.getLockVersion();
        long announced = state.announcedVersion;
        if (announced >= 0 && adopted != null && adopted >= announced) return; //the reload already reached this instance
        long started = System.nanoTime();
        section.forceSave().handle((ignored, conflictOrFailure) -> null).join();
        stats.syncReload(System.nanoTime() - started);
    }

    /** After a debit that took money: the first of a burst writes at once, the rest are grouped. */
    public void afterDebit(FEPlayerData section) {
        if (!isOn()) return;
        AccountState state = section.getNetworkState();
        long now = now();
        synchronized (state) {
            if (now >= state.burstUntil) {
                state.burstUntil = now + settings.spendBatchMillis();
                stats.immediateWrite();
                section.forceSave().exceptionally(conflictOrFailure -> null);
                return;
            }
            if (!state.groupedWritePending.compareAndSet(false, true)) return;
            ECScheduler.scheduleAsync(() -> {
                state.groupedWritePending.set(false);
                stats.groupedWrite();
                section.forceSave().exceptionally(conflictOrFailure -> null);
            }, state.burstUntil - now);
        }
    }

    private static long now() {
        return ECClock.now().toEpochMilli();
    }

    /** One account's attention and burst bookkeeping, kept on its live section. */
    public static final class AccountState {
        volatile long attentionUntil;
        volatile long announcedVersion = -1L;
        final AtomicLong notices = new AtomicLong();
        volatile long syncedNotices;
        long burstUntil; //guarded by this
        final AtomicBoolean groupedWritePending = new AtomicBoolean();
    }

    /** For a test: puts {@code mode} in force, {@code null} back to the default OFF. */
    public static void set(NetworkMode mode) {
        current = mode == null ? new NetworkMode(Resolved.OFF, new NetworkSettings(), "not configured yet") : mode;
    }
}
