package br.com.finalcraft.finaleconomy.common.data;

import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import br.com.finalcraft.finaleconomy.common.network.NetworkMode;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Many threads spending one wallet at once can never take more than it holds. */
@ECoreTest
class FEPlayerDataRaceTest {

    private static final int THREADS = 8;
    private static final int ATTEMPTS = 1000;

    @Test
    void eightThreadsCannotOverdrawOneWallet() throws Exception {
        NetworkMode.set(null); //OFF: a debit is the local compare-and-set alone
        FEPlayerData wallet = FEPlayerDataMergeTest.stored("500.00");
        AtomicInteger attempts = new AtomicInteger();
        AtomicInteger successes = new AtomicInteger();
        AtomicBoolean sawNegative = new AtomicBoolean();
        CountDownLatch start = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>();

        for (int t = 0; t < THREADS; t++) {
            int share = ATTEMPTS / THREADS;
            Thread thread = new Thread(() -> {
                try {
                    start.await();
                } catch (InterruptedException e) {
                    return;
                }
                for (int i = 0; i < share; i++) {
                    attempts.incrementAndGet();
                    if (wallet.take(new BigDecimal("1.00")).isSuccess()) successes.incrementAndGet();
                    if (wallet.getMoney().signum() < 0) sawNegative.set(true);
                }
            });
            threads.add(thread);
            thread.start();
        }
        start.countDown();
        for (Thread thread : threads) {
            thread.join(TimeUnit.SECONDS.toMillis(10));
        }

        assertEquals(ATTEMPTS, attempts.get());
        assertEquals(500, successes.get());
        assertEquals(0, wallet.getMoney().compareTo(BigDecimal.ZERO), "balance was " + wallet.getMoney());
        assertFalse(sawNegative.get(), "no reader may ever see the balance below zero");
        assertTrue(wallet.getUnflushedDelta().compareTo(new BigDecimal("-500")) == 0, "every successful take is owed to the backend");
    }
}
