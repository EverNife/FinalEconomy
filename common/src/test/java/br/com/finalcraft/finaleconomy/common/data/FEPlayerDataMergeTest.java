package br.com.finalcraft.finaleconomy.common.data;

import br.com.finalcraft.evernifecore.economy.EcoResponse;
import br.com.finalcraft.evernifecore.playerdata.AccountSection.MergeReason;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How two states of one wallet become one, for each reason the framework has to combine them. */
@ECoreTest
class FEPlayerDataMergeTest {

    /** A wallet whose balance the backend already holds - no unflushed delta. */
    static FEPlayerData stored(String balance) throws Exception {
        return new ObjectMapper().readValue("{\"money\":" + balance + "}", FEPlayerData.class);
    }

    private static FEPlayerData merged(FEPlayerData local, FEPlayerData backend) {
        return local.merge(Collections.singletonList(backend), MergeReason.WRITE_CONFLICT);
    }

    private static void assertMoney(String expected, FEPlayerData wallet) {
        assertEquals(0, wallet.getMoney().compareTo(new BigDecimal(expected)), "balance was " + wallet.getMoney());
    }

    @Test
    void linkedIdentitiesAddTheirBalances() throws Exception {
        FEPlayerData merged = stored("10.50").merge(Arrays.asList(stored("4.25"), stored("0.25")), MergeReason.IDENTITY_LINK);

        assertMoney("15.00", merged);
    }

    @Test
    void aWriteConflictKeepsTheStoredBalancePlusThisServersDelta() throws Exception {
        FEPlayerData local = stored("650");
        local.take(new BigDecimal("100")); //pending -100, never written

        FEPlayerData result = merged(local, stored("550"));

        assertMoney("450", result);
        assertMoney("550", local); //merge must not touch its inputs
    }

    @Test
    void aWriteConflictWithAnInFlightDeltaCountsItToo() throws Exception {
        FEPlayerData local = stored("650");
        local.take(new BigDecimal("100"));
        new ObjectMapper().writeValueAsString(local); //the flush encoded the -100: in flight, not confirmed

        assertEquals(0, local.getUnflushedDelta().compareTo(new BigDecimal("-100")), "an encode alone confirms nothing");
        assertMoney("450", merged(local, stored("550")));
    }

    @Test
    void aConfirmedWriteIsNoLongerReapplied() throws Exception {
        FEPlayerData local = stored("650");
        local.take(new BigDecimal("100"));
        new ObjectMapper().writeValueAsString(local);
        local.onFlushed();

        assertEquals(0, local.getUnflushedDelta().signum());
        assertMoney("550", merged(local, stored("550")));
    }

    @Test
    void aWriteConflictMayLeaveADebt() throws Exception {
        FEPlayerData local = stored("100");
        local.take(new BigDecimal("100"));

        FEPlayerData result = merged(local, stored("50"));

        assertMoney("-50", result);
        EcoResponse refused = result.take(BigDecimal.ONE);
        assertFalse(refused.isSuccess());
        assertEquals(EcoResponse.Reason.INSUFFICIENT_FUNDS, refused.getReason());
        assertMoney("-50", result);
    }

    @Test
    void aTakeWithMoreDecimalsThanCentsOwesWhatActuallyLeft() throws Exception {
        FEPlayerData local = stored("10.00");
        local.take(new BigDecimal("0.015")); //each take removes 0.02
        local.take(new BigDecimal("0.015"));

        assertMoney("9.96", local);
        assertEquals(0, local.getUnflushedDelta().compareTo(new BigDecimal("-0.04")), "delta was " + local.getUnflushedDelta());
        assertMoney("9.96", merged(local, stored("10.00")));
    }

    @Test
    void aTakeOfZeroSucceedsEvenInDebt() throws Exception {
        FEPlayerData local = stored("100");
        local.take(new BigDecimal("100"));
        FEPlayerData inDebt = merged(local, stored("50"));

        assertTrue(inDebt.take(BigDecimal.ZERO).isSuccess(), "zero moves nothing, so a debt has nothing to refuse");
        assertTrue(inDebt.has(BigDecimal.ZERO));
        assertMoney("-50", inDebt);
        assertEquals(0, inDebt.getUnflushedDelta().signum());
    }
}
