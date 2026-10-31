package br.com.finalcraft.finaleconomy.common.network;

import br.com.finalcraft.evernifecore.config.ConfigFactory;
import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.evernifecore.playerdata.RemoteSignal;
import br.com.finalcraft.evernifecore.testing.Logs;
import br.com.finalcraft.evernifecore.testing.PlayerDataWorld;
import br.com.finalcraft.evernifecore.testing.Storages;
import br.com.finalcraft.evernifecore.testing.TestClock;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import br.com.finalcraft.finaleconomy.common.config.ConfigManager;
import br.com.finalcraft.finaleconomy.common.config.FESettings;
import br.com.finalcraft.finaleconomy.common.config.settings.NetworkSettings;
import br.com.finalcraft.finaleconomy.common.data.FEPlayerData;
import br.com.finalcraft.finaleconomy.common.data.PlayerDataRegistry;
import br.com.finalcraft.finaleconomy.common.economy.EconomyService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code Settings.Network}: how the mode resolves, what it warns about, and what attention costs a debit. */
@ECoreTest
class NetworkModeTest {

    private static final String NO_TRANSPORT = "no cache-sync transport covers it";
    private static final String NO_EFFECT = "has no effect on a file/H2/memory backend";
    private static final UUID PLAYER = UUID.fromString("068117bc-0000-4000-8000-0000000000b1");

    @TempDir
    Path dir;

    private boolean world;
    private boolean clock;

    @AfterEach
    void tearDown() {
        NetworkMode.set(null);
        if (world) PlayerDataWorld.tearDown();
        if (clock) TestClock.release();
    }

    private static NetworkSettings mode(String mode) {
        NetworkSettings settings = new NetworkSettings();
        settings.setMode(mode);
        return settings;
    }

    private static NetworkMode installLogging(NetworkSettings settings, RemoteSignal signal, List<String>[] logged) {
        AtomicReference<NetworkMode> installed = new AtomicReference<>();
        logged[0] = Logs.capture(() -> installed.set(NetworkMode.install(settings, signal)));
        return installed.get();
    }

    @SuppressWarnings("unchecked")
    private static List<String>[] logSlot() {
        return new List[1];
    }

    private static boolean logged(List<String>[] logged, String text) {
        return logged[0].stream().anyMatch(line -> line.contains(text));
    }

    // ---- resolution ------------------------------------------------------------------------------------------

    @Test
    void autoIsOffWithoutARemoteSignal() {
        List<String>[] logs = logSlot();
        assertEquals(NetworkMode.Resolved.OFF, installLogging(mode("auto"), RemoteSignal.NONE, logs).getResolved());
        assertFalse(logged(logs, NO_TRANSPORT) || logged(logs, NO_EFFECT), "one server installs in silence");
    }

    @Test
    void autoIsOffWithConflictOnlySignalAndWarns() {
        List<String>[] logs = logSlot();
        assertEquals(NetworkMode.Resolved.OFF, installLogging(mode("auto"), RemoteSignal.CONFLICT_ONLY, logs).getResolved());
        assertTrue(logged(logs, NO_TRANSPORT), String.valueOf(logs[0]));
        assertTrue(logged(logs, "multi-server-cache-sync.redis"), "the warning teaches the way out");
    }

    @Test
    void autoIsOnWithALiveSignal() {
        List<String>[] logs = logSlot();
        assertEquals(NetworkMode.Resolved.ON, installLogging(mode("auto"), RemoteSignal.LIVE, logs).getResolved());
        assertFalse(logged(logs, NO_TRANSPORT) || logged(logs, NO_EFFECT));
    }

    @Test
    void onForcesOnAndWarnsWithoutASignal() {
        List<String>[] logs = logSlot();
        assertEquals(NetworkMode.Resolved.ON, installLogging(mode("on"), RemoteSignal.CONFLICT_ONLY, logs).getResolved());
        assertTrue(logged(logs, NO_TRANSPORT), "a shared storage with no transport is warned about under 'on' too");

        assertEquals(NetworkMode.Resolved.OFF, installLogging(mode("on"), RemoteSignal.NONE, logs).getResolved());
        assertTrue(logged(logs, NO_EFFECT), String.valueOf(logs[0]));
    }

    @Test
    void offForcesOff() {
        List<String>[] logs = logSlot();
        assertEquals(NetworkMode.Resolved.OFF, installLogging(mode("off"), RemoteSignal.LIVE, logs).getResolved());
        assertEquals(NetworkMode.Resolved.OFF, installLogging(mode("off"), RemoteSignal.CONFLICT_ONLY, logs).getResolved());
        assertFalse(logged(logs, NO_TRANSPORT), "off was asked for: nothing to warn about");
    }

    // ---- attention -------------------------------------------------------------------------------------------

    private NetworkMode on() {
        clock = true;
        TestClock.acquire();
        NetworkMode mode = NetworkMode.resolve(mode("auto"), RemoteSignal.LIVE);
        NetworkMode.set(mode);
        return mode;
    }

    private FEPlayerData walletInAWorld(String balance) {
        world = true;
        ConfigManager.settings = new FESettings(ConfigFactory.open(dir.resolve("config.yml").toFile()));
        PlayerDataRegistry.registerAll(null);
        PlayerController.initialize(Storages.memory().writeTo(dir)); //memory enforces the optimistic lock: versions move
        PlayerController.handleLogin(PLAYER, "Petrus").join();
        FEPlayerData wallet = EconomyService.sectionOf(PLAYER);
        wallet.set(new BigDecimal(balance));
        wallet.forceSave().join();
        return wallet;
    }

    @Test
    void aRemoteChangePutsTheAccountUnderAttentionForTheWindow() throws Exception {
        NetworkMode mode = on();
        FEPlayerData wallet = new FEPlayerData();

        assertFalse(mode.isAttentive(wallet));
        mode.remoteChange(wallet, 4);
        assertTrue(mode.isAttentive(wallet));
        assertEquals(1, mode.countAttentive());

        TestClock.advance(Duration.ofSeconds(9));
        assertTrue(mode.isAttentive(wallet), "still inside attentionSeconds (10)");
        TestClock.advance(Duration.ofSeconds(2));
        assertFalse(mode.isAttentive(wallet), "the window is over");
        assertEquals(0, mode.countAttentive());
    }

    @Test
    void aDebitUnderAttentionReloadsAtMostOncePerRemoteNotice() {
        NetworkMode mode = on();
        FEPlayerData wallet = walletInAWorld("100");
        mode.remoteChange(wallet, 5);
        for (int i = 0; i < 3; i++) {
            assertTrue(wallet.take(BigDecimal.ONE).isSuccess());
        }

        assertEquals(1, mode.getStats().getSyncReloads(), "one notice, one synchronous reload");
    }

    @Test
    void aDebitOutsideAttentionNeverTouchesTheStorage() {
        NetworkMode mode = on();
        FEPlayerData wallet = walletInAWorld("100");

        for (int i = 0; i < 3; i++) {
            assertTrue(wallet.take(BigDecimal.ONE).isSuccess());
        }

        assertEquals(0, mode.getStats().getSyncReloads());
    }

    @Test
    void theFirstDebitOfABurstWritesAtOnceAndTheRestAreGrouped() {
        NetworkMode mode = on();
        FEPlayerData wallet = walletInAWorld("100");

        for (int i = 0; i < 10; i++) {
            assertTrue(wallet.take(BigDecimal.ONE).isSuccess());
            TestClock.advance(Duration.ofMillis(20));
        }
        assertEquals(1, mode.getStats().getImmediateWrites());
        assertEquals(0, mode.getStats().getGroupedWrites());

        TestClock.advance(Duration.ofSeconds(1));
        assertEquals(1, TestClock.runDue(), "the rest of the burst is ONE scheduled write");
        assertEquals(1, mode.getStats().getGroupedWrites());
    }

    @Test
    void offNeverWritesOutsideTheTick() {
        clock = true;
        TestClock.acquire();
        FEPlayerData wallet = walletInAWorld("100");

        NetworkMode.get().remoteChange(wallet, 99);
        assertTrue(wallet.take(BigDecimal.ONE).isSuccess());

        NetworkStats stats = NetworkMode.get().getStats();
        assertEquals(0, stats.getImmediateWrites() + stats.getSyncReloads());
        assertEquals(0, TestClock.getPendingTasks());
    }
}
