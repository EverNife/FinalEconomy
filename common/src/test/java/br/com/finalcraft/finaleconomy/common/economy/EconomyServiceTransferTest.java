package br.com.finalcraft.finaleconomy.common.economy;

import br.com.finalcraft.evernifecore.economy.BalanceChangeEvent;
import br.com.finalcraft.evernifecore.economy.CurrencyOwner;
import br.com.finalcraft.evernifecore.economy.EcoResponse;
import br.com.finalcraft.evernifecore.economy.TransferEvent;
import br.com.finalcraft.evernifecore.eventbus.ECEventBus;
import br.com.finalcraft.evernifecore.eventbus.ECEventSubscription;
import br.com.finalcraft.evernifecore.config.ConfigFactory;
import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.evernifecore.playerdata.account.AccountActor;
import br.com.finalcraft.evernifecore.playerdata.account.Accounts;
import br.com.finalcraft.evernifecore.testing.PlayerDataWorld;
import br.com.finalcraft.evernifecore.testing.Storages;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import br.com.finalcraft.finaleconomy.common.config.ConfigManager;
import br.com.finalcraft.finaleconomy.common.config.FESettings;
import br.com.finalcraft.finaleconomy.common.data.PlayerDataRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code /pay} and the economy's transfer: one atomic take, and the money goes back when the receiver cannot take it. */
@ECoreTest
class EconomyServiceTransferTest {

    private static final UUID PAYER = UUID.fromString("068117bc-0000-4000-8000-0000000000a1");
    private static final UUID RECEIVER = UUID.fromString("068117bc-0000-4000-8000-0000000000a2");

    @TempDir
    Path dir;

    @BeforeEach
    void boot() {
        ConfigManager.settings = new FESettings(ConfigFactory.open(dir.resolve("config.yml").toFile()));
        PlayerDataRegistry.registerAll(null);
        PlayerController.initialize(Storages.groupedFile().writeTo(dir));
        PlayerController.handleLogin(PAYER, "Payer").join();
        PlayerController.handleLogin(RECEIVER, "Receiver").join();
        EconomyService.set(PAYER, new BigDecimal("100"));
    }

    @AfterEach
    void tearDown() {
        PlayerDataWorld.tearDown();
    }

    private static void assertBalance(String expected, UUID player) {
        assertEquals(0, EconomyService.getBalance(player).compareTo(new BigDecimal(expected)),
                "balance of " + player + " was " + EconomyService.getBalance(player));
    }

    @Test
    void aTransferToAnUnknownReceiverGivesTheMoneyBack() {
        EcoResponse response = EconomyService.transfer(PAYER, UUID.randomUUID(), new BigDecimal("30"));

        assertEquals(EcoResponse.Reason.PROVIDER_ERROR, response.getReason());
        assertBalance("100", PAYER);
    }

    @Test
    void aTransferBetweenLinkedIdentitiesIsRefused() {
        UUID main = UUID.randomUUID();
        UUID alt = UUID.randomUUID();
        Accounts.get().link(main, alt, AccountActor.system()).join();
        PlayerController.handleLogin(main, "Main").join();
        PlayerController.handleLogin(alt, "Alt").join();
        EconomyService.set(main, new BigDecimal("100"));

        EcoResponse response = EconomyService.transfer(main, alt, new BigDecimal("30"));

        assertFalse(response.isSuccess());
        assertEquals(EcoResponse.Reason.PROVIDER_ERROR, response.getReason());
        assertTrue(response.getDetail().contains("share one wallet"), response.getDetail());
        assertBalance("100", main);
    }

    @Test
    void aTransferPostsOneTransferEventWithBothLegs() {
        List<TransferEvent> transfers = new CopyOnWriteArrayList<>();
        ECEventSubscription<TransferEvent> subscription = ECEventBus.global().subscribe(TransferEvent.class, transfers::add);
        try {
            EcoResponse response = EconomyService.transfer(PAYER, RECEIVER, new BigDecimal("30"));

            assertTrue(response.isSuccess());
            assertBalance("70", PAYER);
            assertBalance("30", RECEIVER);
            assertEquals(1, transfers.size());
            TransferEvent transfer = transfers.get(0);
            assertEquals(CurrencyOwner.player(PAYER), transfer.getFrom());
            assertEquals(CurrencyOwner.player(RECEIVER), transfer.getTo());
            assertTrue(transfer.getTake().isSuccess());
            assertNotNull(transfer.getGive());
            assertTrue(transfer.getGive().isSuccess());
            assertNull(transfer.getRefund());
        } finally {
            subscription.unsubscribe();
        }
    }

    @Test
    void aTransferThePayerCannotCoverMovesNothing() {
        EcoResponse response = EconomyService.transfer(PAYER, RECEIVER, new BigDecimal("101"));

        assertEquals(EcoResponse.Reason.INSUFFICIENT_FUNDS, response.getReason());
        assertBalance("100", PAYER);
        assertBalance("0", RECEIVER);
    }

    @Test
    void aTransferOfZeroMovesNothingAndPostsNoEvent() {
        List<TransferEvent> transfers = new CopyOnWriteArrayList<>();
        ECEventSubscription<TransferEvent> subscription = ECEventBus.global().subscribe(TransferEvent.class, transfers::add);
        try {
            assertTrue(EconomyService.transfer(PAYER, RECEIVER, BigDecimal.ZERO).isSuccess());
            assertBalance("100", PAYER);
            assertBalance("0", RECEIVER);
            assertEquals(0, transfers.size(), "zero never reaches a wallet, so there is nothing to announce");
        } finally {
            subscription.unsubscribe();
        }
    }

    @Test
    void aWithdrawWithMoreDecimalsThanCentsAnnouncesTheCentScale() {
        List<BalanceChangeEvent> changes = new CopyOnWriteArrayList<>();
        ECEventSubscription<BalanceChangeEvent> subscription = ECEventBus.global().subscribe(BalanceChangeEvent.class, changes::add);
        try {
            assertTrue(EconomyService.withdraw(PAYER, new BigDecimal("0.015")).isSuccess());

            assertEquals(1, changes.size());
            BalanceChangeEvent change = changes.get(0);
            assertEquals(0, change.getBefore().compareTo(new BigDecimal("100.00")), "before was " + change.getBefore());
            assertEquals(0, change.getAfter().compareTo(new BigDecimal("99.98")), "after was " + change.getAfter());
        } finally {
            subscription.unsubscribe();
        }
    }

    @Test
    void aDepositWithMoreDecimalsThanCentsAnnouncesTheCentScale() {
        List<BalanceChangeEvent> changes = new CopyOnWriteArrayList<>();
        ECEventSubscription<BalanceChangeEvent> subscription = ECEventBus.global().subscribe(BalanceChangeEvent.class, changes::add);
        try {
            assertTrue(EconomyService.deposit(PAYER, new BigDecimal("0.015")).isSuccess());

            assertEquals(1, changes.size());
            BalanceChangeEvent change = changes.get(0);
            assertEquals(0, change.getBefore().compareTo(new BigDecimal("100.00")), "before was " + change.getBefore());
            assertEquals(0, change.getAfter().compareTo(new BigDecimal("100.02")), "after was " + change.getAfter());
        } finally {
            subscription.unsubscribe();
        }
    }
}
