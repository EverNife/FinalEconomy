package br.com.finalcraft.finaleconomy.common.economy;

import br.com.finalcraft.evernifecore.EverNifeCore;
import br.com.finalcraft.evernifecore.config.ConfigFactory;
import br.com.finalcraft.evernifecore.economy.Currencies;
import br.com.finalcraft.evernifecore.economy.CurrencyOwner;
import br.com.finalcraft.evernifecore.economy.EcoResponse;
import br.com.finalcraft.evernifecore.logic.Caller;
import br.com.finalcraft.evernifecore.testing.Plugins;
import br.com.finalcraft.evernifecore.economy.IEconomyProvider;
import br.com.finalcraft.evernifecore.playerdata.PlayerController;
import br.com.finalcraft.evernifecore.testing.EconomyConformance;
import br.com.finalcraft.evernifecore.testing.Economies;
import br.com.finalcraft.evernifecore.testing.PlayerDataWorld;
import br.com.finalcraft.evernifecore.testing.Storages;
import br.com.finalcraft.evernifecore.testing.TestEconomy;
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
import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** This plugin answering as EverNifeCore's economy, held to the contract every provider owes. */
@ECoreTest
class FinalEconomyProviderTest {

    private static final UUID PLAYER = UUID.fromString("068117bc-0000-4000-8000-000000000001");

    @TempDir
    Path dir;

    @BeforeEach
    void boot() {
        ConfigManager.settings = new FESettings(ConfigFactory.open(dir.resolve("config.yml").toFile()));
        PlayerDataRegistry.registerAll(null);
        PlayerController.initialize(Storages.groupedFile().writeTo(dir));
        PlayerController.handleLogin(PLAYER, "Petrus").join();
    }

    @AfterEach
    void tearDown() {
        PlayerDataWorld.tearDown();
        EverNifeCore.getProviders().getBaseProvider().unregister(IEconomyProvider.class);
    }

    @Test
    void holdsTheCoreEconomyContract() {
        EverNifeCore.getProviders().getBaseProvider().register(IEconomyProvider.class, new FinalEconomyProvider(null));

        assertEquals(Collections.emptyList(), EconomyConformance.checkMutating(Currencies.money(), CurrencyOwner.player(PLAYER),
                Caller.of(Plugins.fakePluginData("FinalEconomyTest", dir.toFile()), "conformance")));
    }

    @Test
    void refusesAPlayerTheServerNeverSaw() {
        FinalEconomyProvider provider = new FinalEconomyProvider(null);
        UUID stranger = UUID.randomUUID();

        assertEquals(0, provider.getBalance(stranger).signum());
        assertFalse(provider.give(stranger, BigDecimal.TEN).isSuccess());
        assertEquals(EcoResponse.Reason.PROVIDER_ERROR, provider.take(stranger, BigDecimal.TEN).getReason());
    }

    @Test
    void takesTheCoreEconomyOverAndGivesItBack() {
        TestEconomy previous = Economies.inMemory().build();
        EverNifeCore.getProviders().getBaseProvider().register(IEconomyProvider.class, previous);

        FinalEconomyProvider.install("handle");
        IEconomyProvider installed = EverNifeCore.getProviders().getEconomy();
        assertTrue(installed instanceof FinalEconomyProvider);
        assertEquals("handle", installed.getHandle());

        FinalEconomyProvider.uninstall();
        assertSame(previous, EverNifeCore.getProviders().getEconomy());
    }
}
