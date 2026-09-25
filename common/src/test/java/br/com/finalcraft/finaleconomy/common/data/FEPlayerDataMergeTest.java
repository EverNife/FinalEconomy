package br.com.finalcraft.finaleconomy.common.data;

import br.com.finalcraft.evernifecore.playerdata.AccountSection.MergeReason;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** How two states of one wallet become one, for each reason the framework has to combine them. */
@ECoreTest
class FEPlayerDataMergeTest {

    private static FEPlayerData wallet(String balance) {
        FEPlayerData data = new FEPlayerData();
        data.setMoney(new BigDecimal(balance));
        return data;
    }

    @Test
    void linkedIdentitiesAddTheirBalances() {
        FEPlayerData merged = wallet("10.50").merge(Arrays.asList(wallet("4.25"), wallet("0.25")), MergeReason.IDENTITY_LINK);

        assertEquals(0, merged.getMoney().compareTo(new BigDecimal("15.00")));
    }

    @Test
    void aWriteConflictKeepsTheBackendVersion() {
        FEPlayerData local = wallet("150.00");
        FEPlayerData backend = wallet("120.00");

        FEPlayerData merged = local.merge(Collections.singletonList(backend), MergeReason.WRITE_CONFLICT);

        assertEquals(0, merged.getMoney().compareTo(new BigDecimal("120.00")));
        assertEquals(0, local.getMoney().compareTo(new BigDecimal("150.00")), "merge must not touch its inputs");
    }
}
