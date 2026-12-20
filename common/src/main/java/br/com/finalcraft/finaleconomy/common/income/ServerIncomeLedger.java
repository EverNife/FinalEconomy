package br.com.finalcraft.finaleconomy.common.income;

import br.com.finalcraft.everyconfig.config.Config;
import br.com.finalcraft.evernifecore.ecplugin.ECPluginData;
import br.com.finalcraft.evernifecore.economy.income.IServerIncomeRecorder;
import br.com.finalcraft.evernifecore.economy.income.ServerIncome;
import br.com.finalcraft.evernifecore.economy.income.ServerIncomes;
import br.com.finalcraft.evernifecore.storage.ECStorage;
import br.com.finalcraft.evernifecore.storage.config.BackendDefinition;
import br.com.finalcraft.evernifecore.time.ECClock;
import br.com.finalcraft.evernifecore.time.ECScheduler;
import br.com.finalcraft.evernifecore.time.Window;
import br.com.finalcraft.everydatabase.EntityDescriptor;
import br.com.finalcraft.everydatabase.Repository;
import br.com.finalcraft.everydatabase.query.IndexHint;
import br.com.finalcraft.everydatabase.query.Query;
import br.com.finalcraft.everydatabase.query.QueryOptions;
import br.com.finalcraft.everydatabase.util.JsonAutoDetectFieldsOnly;
import br.com.finalcraft.finaleconomy.common.config.settings.ServerIncomeSettings;
import jakarta.annotation.Nullable;

import java.io.File;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The server's record of what it collected in fees and taxes: every {@link ServerIncome} another plugin reports through
 * {@link ServerIncomes} is added to a total per day (the server's zone), currency and origin, and those totals are
 * written to this plugin's own storage every {@code flush-interval}. Writes only ever insert new rows, so two servers on
 * one SQL storage never overwrite each other; {@link #totals} adds the rows back up.
 */
public final class ServerIncomeLedger implements IServerIncomeRecorder {

    static final String COLLECTION = "server_income";
    static final Duration SWEEP_INTERVAL = Duration.ofHours(1);
    static final int SWEEP_SLICE = 500;

    private static @Nullable ServerIncomeLedger running;

    private final ECPluginData plugin;
    private final Object lock = new Object();
    private Map<Bucket, Sum> pending = new HashMap<>();
    private CompletableFuture<Void> writes = CompletableFuture.completedFuture(null);
    private volatile @Nullable ECStorage storage;
    private volatile ServerIncomeSettings settings;
    private @Nullable ECScheduler.RepeatingTask flushTask;
    private @Nullable ECScheduler.RepeatingTask sweepTask;

    private ServerIncomeLedger(ECPluginData plugin) {
        this.plugin = plugin;
    }

    /** The ledger of the running plugin, or {@code null} before the enable and after the shutdown. */
    public static @Nullable ServerIncomeLedger get() {
        return running;
    }

    /**
     * Opens the storage under {@code Settings.ServerIncome.storage} (seeded as grouped JSON in
     * {@code <data folder>/ServerIncome}), starts the writer and the retention sweep, and registers or unregisters the
     * recorder as {@code record} says. The same call serves the enable and every reload; on a reload what is in memory
     * is written first, through the storage that was open.
     */
    public static synchronized ServerIncomeLedger openOrReload(ECPluginData plugin, Config config, ServerIncomeSettings settings) {
        if (running == null) {
            running = new ServerIncomeLedger(plugin);
        }
        running.open(config, settings);
        return running;
    }

    /** Stops recording, writes what is in memory and closes the storage. */
    public static synchronized void close() {
        if (running != null) {
            running.shutdown();
            running = null;
        }
    }

    private void open(Config config, ServerIncomeSettings newSettings) {
        stopTasks();
        flush().join(); //through the storage being replaced: a reopen drops nothing
        File folder = new File(plugin.getMetaInfo().getDataFolder(), "ServerIncome");
        BackendDefinition seed = BackendDefinition.groupedFile(folder.getPath(), BackendDefinition.FileFormat.JSON);
        storage = ECStorage.openOrReload(plugin, config.getConfigSection(ServerIncomeSettings.SECTION + ".storage"), seed, storage).join();
        settings = newSettings;

        long flushMillis = newSettings.flushInterval().toMillis();
        flushTask = ECScheduler.repeatAsync(this::flushQuietly, flushMillis, flushMillis);
        sweepTask = ECScheduler.repeatAsync(this::sweepQuietly, SWEEP_INTERVAL.toMillis(), SWEEP_INTERVAL.toMillis());

        if (newSettings.isRecord()) {
            ServerIncomes.global().setRecorder(plugin, this);
        } else {
            ServerIncomes.global().unregisterAll(plugin);
        }
    }

    private void shutdown() {
        ServerIncomes.global().unregisterAll(plugin);
        stopTasks();
        flush().join();
        ECStorage current = storage;
        storage = null;
        if (current != null) {
            current.close().join();
        }
    }

    private void stopTasks() {
        if (flushTask != null) {
            flushTask.cancel();
            flushTask = null;
        }
        if (sweepTask != null) {
            sweepTask.cancel();
            sweepTask = null;
        }
    }

    // ------------------------------------------------------------------
    //  Recording
    // ------------------------------------------------------------------

    /** Adds the income to its bucket in memory; never touches the storage, so the charging thread is never held. */
    @Override
    public void record(ServerIncome income) {
        Bucket bucket = new Bucket(dayOf(income.getInstant()), income.getCurrency().getId(), income.getCaller().toString());
        synchronized (lock) {
            pending.computeIfAbsent(bucket, key -> new Sum()).add(1, income.getAmount());
        }
    }

    /**
     * Writes every bucket kept in memory as one new row each, after the writes already on their way; completes when
     * they landed. A failed write puts its buckets back in memory for the next flush.
     */
    public CompletableFuture<Void> flush() {
        synchronized (lock) {
            if (!pending.isEmpty()) {
                Map<Bucket, Sum> taken = pending;
                pending = new HashMap<>();
                writes = writes.thenCompose(ignored -> write(taken));
            }
            return writes;
        }
    }

    private CompletableFuture<Void> write(Map<Bucket, Sum> buckets) {
        List<Row> rows = new ArrayList<>(buckets.size());
        buckets.forEach((bucket, sum) -> rows.add(Row.of(bucket, sum)));
        CompletableFuture<Void> saved;
        try {
            saved = repository().saveAll(rows);
        } catch (RuntimeException e) {
            saved = failed(e);
        }
        return saved.handle((done, failure) -> {
            if (failure != null) {
                // reason-detre: a write that failed halfway is retried whole, so its landed rows count twice; a storage
                // with atomic batches (SQL) never half-writes
                plugin.getLog().warning("Could not write {} server income totals; they stay in memory for the next flush: {}",
                        rows.size(), failure);
                synchronized (lock) {
                    buckets.forEach((bucket, sum) -> pending.computeIfAbsent(bucket, key -> new Sum()).add(sum.count, sum.total));
                }
            }
            return null;
        });
    }

    // reason-detre: what is in memory when the server crashes is lost (at most one flush-interval); a clean stop writes it
    private void flushQuietly() {
        try {
            flush();
        } catch (Throwable failure) {
            plugin.getLog().severe("The server income flush failed.", failure);
        }
    }

    // ------------------------------------------------------------------
    //  Retention
    // ------------------------------------------------------------------

    private void sweepQuietly() {
        try {
            sweepRetention().join(); //on the timer's own thread: the next sweep waits for this one
        } catch (Throwable failure) {
            plugin.getLog().warning("The server income retention sweep failed; it runs again in an hour: {}", failure);
        }
    }

    /** Keeps the last {@code retention-days} days, today included, and deletes the rows of every day before; completes with how many went. */
    public CompletableFuture<Integer> sweepRetention() {
        int days = settings.getRetentionDays();
        if (days <= 0) {
            return CompletableFuture.completedFuture(0);
        }
        long firstKept = dayOf(ECClock.now()) - days + 1;
        return sweepFrom(firstKept - 1, 0);
    }

    private CompletableFuture<Integer> sweepFrom(long lastDeletedDay, int deletedSoFar) {
        Repository<String, Row> repository = repository();
        // reason-detre: no deleteWhere in EveryDatabase, so a slice is read and deleted by key
        return repository.query(Query.range("day", Long.MIN_VALUE, lastDeletedDay), QueryOptions.builder().limit(SWEEP_SLICE).build())
                .thenCompose(rows -> {
                    List<CompletableFuture<Boolean>> deletes = new ArrayList<>();
                    for (Row row : rows) {
                        deletes.add(repository.delete(row.id));
                    }
                    return CompletableFuture.allOf(deletes.toArray(new CompletableFuture[0])).thenCompose(ignored -> rows.size() < SWEEP_SLICE
                            ? CompletableFuture.completedFuture(deletedSoFar + rows.size())
                            : sweepFrom(lastDeletedDay, deletedSoFar + rows.size()));
                });
    }

    // ------------------------------------------------------------------
    //  Reading
    // ------------------------------------------------------------------

    /**
     * Every total from {@code from} to {@code to} (both included, days of the server's zone), the rows in the storage
     * plus what is still in memory, one per day, currency and origin: newest day first, then by currency and origin.
     */
    public CompletableFuture<List<DayTotal>> totals(LocalDate from, LocalDate to) {
        long first = from.toEpochDay();
        long last = to.toEpochDay();
        Map<Bucket, Sum> inMemory = new HashMap<>();
        synchronized (lock) {
            pending.forEach((bucket, sum) -> {
                if (bucket.day >= first && bucket.day <= last) {
                    inMemory.put(bucket, sum.copy());
                }
            });
        }
        return repository().query(Query.range("day", first, last)).thenApply(rows -> {
            Map<Bucket, Sum> merged = new LinkedHashMap<>(inMemory);
            for (Row row : rows) {
                merged.computeIfAbsent(new Bucket(row.day, row.currency, row.origin), key -> new Sum()).add(row.count, new BigDecimal(row.total));
            }
            List<DayTotal> totals = new ArrayList<>(merged.size());
            merged.forEach((bucket, sum) -> totals.add(new DayTotal(LocalDate.ofEpochDay(bucket.day), bucket.currency, bucket.origin, sum.count, sum.total)));
            totals.sort(Comparator.comparing(DayTotal::getDay).reversed()
                    .thenComparing(DayTotal::getCurrency)
                    .thenComparing(DayTotal::getOrigin));
            return totals;
        });
    }

    /** The day of the server's zone {@code instant} falls on - the same day the core's daily windows use. */
    static long dayOf(Instant instant) {
        return instant.atZone(Window.getServerZone()).toLocalDate().toEpochDay();
    }

    private Repository<String, Row> repository() {
        ECStorage current = storage;
        if (current == null) {
            throw new IllegalStateException("The server income ledger is closed - FinalEconomy is not enabled.");
        }
        return current.repository(EntityDescriptor.builder(String.class, Row.class)
                .collection(COLLECTION)
                .keyExtractor(row -> row.id)
                .codec(current.defaultCodec(Row.class))
                .index(IndexHint.bigInt("day"))
                .build());
    }

    private static <T> CompletableFuture<T> failed(Throwable failure) {
        CompletableFuture<T> future = new CompletableFuture<>();
        future.completeExceptionally(failure);
        return future;
    }

    private static final class Bucket {
        final long day;
        final String currency;
        final String origin;

        Bucket(long day, String currency, String origin) {
            this.day = day;
            this.currency = currency;
            this.origin = origin;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Bucket)) return false;
            Bucket that = (Bucket) other;
            return day == that.day && currency.equals(that.currency) && origin.equals(that.origin);
        }

        @Override
        public int hashCode() {
            return Objects.hash(day, currency, origin);
        }
    }

    private static final class Sum {
        long count;
        BigDecimal total = BigDecimal.ZERO;

        void add(long charges, BigDecimal amount) {
            count += charges;
            total = total.add(amount);
        }

        Sum copy() {
            Sum copy = new Sum();
            copy.add(count, total);
            return copy;
        }
    }

    /** One flushed bucket: what one origin collected in one currency on one day, during one flush interval. */
    @JsonAutoDetectFieldsOnly
    public static final class Row {
        private String id;
        private long day;
        private String currency;
        private String origin;
        private long count;
        private String total;

        public Row() {
            //required by the codec
        }

        static Row of(Bucket bucket, Sum sum) {
            Row row = new Row();
            row.id = UUID.randomUUID().toString();
            row.day = bucket.day;
            row.currency = bucket.currency;
            row.origin = bucket.origin;
            row.count = sum.count;
            row.total = sum.total.toPlainString();
            return row;
        }
    }
}
