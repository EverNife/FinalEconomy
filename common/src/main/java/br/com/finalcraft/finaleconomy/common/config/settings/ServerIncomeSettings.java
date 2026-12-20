package br.com.finalcraft.finaleconomy.common.config.settings;

import br.com.finalcraft.everyconfig.annotation.Comment;
import br.com.finalcraft.everyconfig.annotation.Key;
import br.com.finalcraft.evernifecore.time.FCTimeFrame;

import java.time.Duration;

/**
 * The record of what the server collected in fees and taxes, per day and origin. Bound to
 * {@code Settings.ServerIncome}; its {@code storage} child is the backend the record is kept in.
 */
public class ServerIncomeSettings {

    /** The path of this block in {@code config.yml}. */
    public static final String SECTION = "Settings.ServerIncome";

    @Comment({
            "If true, every fee or tax another plugin reports to EverNifeCore is added up here, per day and origin.",
            "false leaves the server without a record, as if FinalEconomy were not installed."
    })
    private boolean record = true;

    @Comment({
            "How often the totals kept in memory are written to the storage; a crash loses at most this much.",
            FCTimeFrame.ACCEPTED_FORMAT
    })
    @Key("flush-interval")
    private FCTimeFrame flushInterval = FCTimeFrame.of(Duration.ofMinutes(1));

    @Comment("Days of totals kept; older days are deleted once an hour. 0 keeps them forever.")
    @Key("retention-days")
    private int retentionDays = 365;

    public boolean isRecord() {
        return record;
    }

    public void setRecord(boolean record) {
        this.record = record;
    }

    /**
     * The flush interval, at least one second so a zero or blank value never spins the writer. Not a bean getter: the
     * binder would write the {@link Duration} form ({@code PT1M}) over the {@code 1m} the admin reads.
     */
    public Duration flushInterval() {
        Duration interval = flushInterval == null ? Duration.ofMinutes(1) : flushInterval.toDuration();
        return interval.compareTo(Duration.ofSeconds(1)) < 0 ? Duration.ofSeconds(1) : interval;
    }

    public int getRetentionDays() {
        return retentionDays;
    }

    public void setRetentionDays(int retentionDays) {
        this.retentionDays = retentionDays;
    }

}
