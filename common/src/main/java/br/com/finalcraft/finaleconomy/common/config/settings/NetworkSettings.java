package br.com.finalcraft.finaleconomy.common.config.settings;

import br.com.finalcraft.everyconfig.annotation.Comment;

import java.util.Locale;

/**
 * How careful a debit is when several servers share the account storage. Bound to {@code Settings.Network}.
 */
public class NetworkSettings {

    @Comment({
            "auto (default): on only when the account storage is a network backend (MariaDB, PostgreSQL, Mongo)",
            "AND a live cache-sync transport covers it (Redis, or the backend's native feed).",
            "on / off force it. File, H2 and memory storages stay local whatever this says."
    })
    private String mode = "auto";

    @Comment({
            "Seconds an account stays under attention after another server wrote it: a debit then makes sure",
            "this server has that write before accepting (at most once per remote notice)."
    })
    private int attentionSeconds = 10;

    @Comment("Seconds between grouped writes of a spending burst (the FIRST debit of a burst is written at once).")
    private int spendBatchSeconds = 1;

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public int getAttentionSeconds() {
        return attentionSeconds;
    }

    public void setAttentionSeconds(int attentionSeconds) {
        this.attentionSeconds = attentionSeconds;
    }

    public int getSpendBatchSeconds() {
        return spendBatchSeconds;
    }

    public void setSpendBatchSeconds(int spendBatchSeconds) {
        this.spendBatchSeconds = spendBatchSeconds;
    }

    /** {@code auto}, {@code on} or {@code off}; anything else reads as {@code auto}. */
    public String normalizedMode() {
        String normalized = mode == null ? "auto" : mode.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("on") || normalized.equals("off") ? normalized : "auto";
    }

    public long attentionWindowMillis() {
        return Math.max(0, attentionSeconds) * 1000L;
    }

    public long spendBatchMillis() {
        return Math.max(0, spendBatchSeconds) * 1000L;
    }
}
