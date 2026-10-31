package br.com.finalcraft.finaleconomy.common.economy;

import br.com.finalcraft.evernifecore.EverNifeCore;
import br.com.finalcraft.evernifecore.api.common.providers.ECBaseProvider;
import br.com.finalcraft.evernifecore.economy.EcoResponse;
import br.com.finalcraft.evernifecore.economy.IEconomyProvider;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * This plugin as EverNifeCore's own economy - the bridge under the core's {@code money} currency, so {@code FCEcoUtil} reaches the balances directly
 * instead of going through whichever Vault bridge the platform found.
 *
 * <p>{@link #install(Object)} puts it in the core's provider registry over whatever was there, and
 * {@link #uninstall()} puts that one back.</p>
 */
public class FinalEconomyProvider implements IEconomyProvider {

    private static IEconomyProvider replaced;

    private final Object handle;

    /** @param handle what {@link #getHandle()} answers: the Vault economy this plugin also publishes */
    public FinalEconomyProvider(Object handle) {
        this.handle = handle;
    }

    public static synchronized void install(Object handle) {
        ECBaseProvider registry = EverNifeCore.getProviders().getBaseProvider();
        IEconomyProvider current = registry.provideOrNull(IEconomyProvider.class);
        if (!(current instanceof FinalEconomyProvider)) {
            replaced = current;
        }
        registry.register(IEconomyProvider.class, new FinalEconomyProvider(handle));
    }

    /** Gives the core back the economy it had, unless something else has replaced this one since. */
    public static synchronized void uninstall() {
        ECBaseProvider registry = EverNifeCore.getProviders().getBaseProvider();
        if (!(registry.provideOrNull(IEconomyProvider.class) instanceof FinalEconomyProvider)) {
            return;
        }
        if (replaced != null) {
            registry.register(IEconomyProvider.class, replaced);
        } else {
            registry.unregister(IEconomyProvider.class);
        }
        replaced = null;
    }

    @Override
    public BigDecimal getBalance(UUID playerUUID) {
        return EconomyService.getBalance(playerUUID);
    }

    @Override
    public boolean hasEnough(UUID playerUUID, BigDecimal amount) {
        return EconomyService.has(playerUUID, amount);
    }

    @Override
    public EcoResponse give(UUID playerUUID, BigDecimal amount) {
        return EconomyService.deposit(playerUUID, amount, false); //the core announces what it asked for
    }

    @Override
    public EcoResponse take(UUID playerUUID, BigDecimal amount) {
        return EconomyService.withdraw(playerUUID, amount, false);
    }

    @Override
    public EcoResponse set(UUID playerUUID, BigDecimal amount) {
        return EconomyService.set(playerUUID, amount, false);
    }

    @Override
    public String format(BigDecimal amount) {
        return EconomyService.format(amount);
    }

    @Override
    public Object getHandle() {
        return handle;
    }
}
