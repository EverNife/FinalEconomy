package br.com.finalcraft.finaleconomy.common.baltop;

import br.com.finalcraft.evernifecore.config.uuids.UUIDsController;
import br.com.finalcraft.evernifecore.ecplugin.ECPluginData;
import br.com.finalcraft.evernifecore.ranking.CachePolicy;
import br.com.finalcraft.evernifecore.ranking.RankedEntry;
import br.com.finalcraft.evernifecore.ranking.RankedList;
import br.com.finalcraft.evernifecore.ranking.RankedSnapshot;
import br.com.finalcraft.finaleconomy.common.config.ConfigManager;
import br.com.finalcraft.finaleconomy.common.config.settings.BaltopSettings;
import br.com.finalcraft.finaleconomy.common.data.FEPlayerData;

import java.util.UUID;

/**
 * The balance ranking every reader of "who is the richest" shares - the {@code /baltop} page and the top
 * placeholders read the same core {@link RankedList} snapshot, ordered in the backend by {@code moneyIndex} and
 * cached for {@code Settings.Placeholders.topTimeCache}.
 */
public final class BalanceTop {

    private static volatile RankedList<FEPlayerData> list;

    private BalanceTop() {
    }

    /** Builds the list from the settings currently loaded (again after a reload) and registers it. */
    public static RankedList<FEPlayerData> rebuild(ECPluginData owner) {
        BaltopSettings baltop = ConfigManager.settings.getBaltop();
        RankedList.StepLimit<FEPlayerData> source = RankedList.of(owner, "baltop", FEPlayerData.class)
                .sourceAsync(() -> FEPlayerData.rankedByBalance(0));
        list = (baltop.cappedRowCount() > 0 ? source.maxEntries(baltop.cappedRowCount()) : source.unlimitedEntries())
                .orderBy(FEPlayerData::getMoney).descending()
                .cache(CachePolicy.ttl(ConfigManager.settings.getPlaceholders().topCacheDuration()))
                // A ranking row carries no player at all - an account row knows its accountId and nothing else.
                // The canonical id doubles as a member uuid, so it is what the name is looked up from.
                .addValue("player", row -> UUIDsController.getNameFromUUID(row.getAccountId()))
                .addValue("money_formatted", FEPlayerData::getMoneyFormatted)
                .build();
        return list;
    }

    /** The list, or {@code null} before the plugin enabled. */
    public static RankedList<FEPlayerData> get() {
        return list;
    }

    /**
     * The last completed read, starting the next one when it went stale; {@code null} while the first read is
     * still running. Never blocks.
     */
    public static RankedSnapshot<FEPlayerData> current() {
        RankedList<FEPlayerData> current = list;
        if (current == null) return null;
        current.snapshot(); //a completed future while the read is fresh; otherwise starts the next read
        return current.snapshotIfPresent();
    }

    /**
     * That account's 1-based rank, or {@code null} when it is not ranked (or the first read is running). Keyed by
     * account: linked identities share one wallet and therefore one position.
     */
    public static Integer positionOf(UUID accountId) {
        RankedSnapshot<FEPlayerData> snapshot = current();
        if (snapshot == null) return null;
        for (RankedEntry<FEPlayerData> entry : snapshot.getEntries()) {
            if (accountId.equals(entry.getObject().getAccountId())) {
                return entry.getPosition();
            }
        }
        return null;
    }

    /** Drops the cached read, so the next reader starts from the backend. */
    public static void invalidate() {
        RankedList<FEPlayerData> current = list;
        if (current != null) current.invalidate();
    }
}
