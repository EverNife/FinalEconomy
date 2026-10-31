package br.com.finalcraft.finaleconomy.common.command;

import br.com.finalcraft.evernifecore.commands.finalcmd.implementation.FinalCMDPluginCommand;
import br.com.finalcraft.evernifecore.playerdata.RemoteSignal;
import br.com.finalcraft.evernifecore.testing.Commands;
import br.com.finalcraft.evernifecore.testing.FinalCmdTestHarness;
import br.com.finalcraft.evernifecore.testing.Senders;
import br.com.finalcraft.evernifecore.testing.TestCommandSender;
import br.com.finalcraft.evernifecore.testing.junit.ECoreTest;
import br.com.finalcraft.finaleconomy.common.config.settings.NetworkSettings;
import br.com.finalcraft.finaleconomy.common.network.NetworkMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code /fe debug network} prints the resolved mode and every counter an admin reads to judge the network mode. */
@ECoreTest
class DebugNetworkCommandTest {

    @TempDir
    Path dir;

    @AfterEach
    void reset() {
        NetworkMode.set(null);
    }

    @Test
    void debugNetworkShowsTheModeAndEveryCounter() {
        NetworkMode.set(NetworkMode.resolve(new NetworkSettings(), RemoteSignal.LIVE));
        try (FinalCmdTestHarness harness = Commands.harness("FinalEconomyDebug", dir)) {
            FinalCMDPluginCommand command = harness.register(new CMDFinalEconomy());
            TestCommandSender admin = Senders.console().grant("finaleconomy.command.eco").grant("finaleconomy.command.debug");

            harness.dispatch(command, admin, "debug network");

            List<String> lines = admin.getMessages();
            //colour codes out, and whatever the source encoding left of their section sign
            String all = String.join("\n", lines).replaceAll("§.", "").replaceAll("[^\\x00-\\x7F]", "");
            assertTrue(all.contains("Network mode: ON") && all.contains("live cache-sync"), all);
            assertTrue(all.contains("Accounts under attention now: 0"), all);
            assertTrue(all.contains("Synchronous reloads: 0") && all.contains("average") && all.contains("max"), all);
            assertTrue(all.contains("Spend writes: 0 immediate, 0 grouped"), all);
            assertTrue(all.contains("Write conflicts resolved by delta: 0"), all);
            assertTrue(all.contains("audited debt): 0"), all);
        }
    }
}
