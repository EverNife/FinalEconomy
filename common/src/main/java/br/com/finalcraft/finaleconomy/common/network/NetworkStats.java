package br.com.finalcraft.finaleconomy.common.network;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAccumulator;

/** The counters {@code /fe debug network} shows. Any thread. */
public final class NetworkStats {

    private final AtomicLong attentionEntries = new AtomicLong();
    private final AtomicLong syncReloads = new AtomicLong();
    private final AtomicLong syncReloadNanos = new AtomicLong();
    private final LongAccumulator syncReloadMaxNanos = new LongAccumulator(Math::max, 0L);
    private final AtomicLong immediateWrites = new AtomicLong();
    private final AtomicLong groupedWrites = new AtomicLong();
    private final AtomicLong conflictsByDelta = new AtomicLong();
    private final AtomicLong debtsByMerge = new AtomicLong();

    void accountEnteredAttention() {
        attentionEntries.incrementAndGet();
    }

    void syncReload(long nanos) {
        syncReloads.incrementAndGet();
        syncReloadNanos.addAndGet(nanos);
        syncReloadMaxNanos.accumulate(nanos);
    }

    void immediateWrite() {
        immediateWrites.incrementAndGet();
    }

    void groupedWrite() {
        groupedWrites.incrementAndGet();
    }

    public void conflictResolvedByDelta() {
        conflictsByDelta.incrementAndGet();
    }

    public void debtByMerge() {
        debtsByMerge.incrementAndGet();
    }

    public long getAttentionEntries() {
        return attentionEntries.get();
    }

    public long getSyncReloads() {
        return syncReloads.get();
    }

    public double getSyncReloadAverageMillis() {
        long count = syncReloads.get();
        return count == 0 ? 0D : syncReloadNanos.get() / 1_000_000D / count;
    }

    public double getSyncReloadMaxMillis() {
        return syncReloadMaxNanos.get() / 1_000_000D;
    }

    public long getImmediateWrites() {
        return immediateWrites.get();
    }

    public long getGroupedWrites() {
        return groupedWrites.get();
    }

    public long getConflictsByDelta() {
        return conflictsByDelta.get();
    }

    public long getDebtsByMerge() {
        return debtsByMerge.get();
    }
}
