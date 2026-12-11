package com.hbm.port.material.parts2;

import com.hbm.port.HbmPort;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Wires {@link Parts2Registration} without touching {@code HbmPort}.
 *
 * <p>Forge loads and initialises {@code @EventBusSubscriber} classes while it constructs the mod, before
 * the registry events. The static block therefore runs at the only point where a {@code DeferredRegister}
 * may still be added to the mod bus. It keeps this merge slice self-contained; if the integrator later adds
 * the regular {@code Parts2Registration.register(modBus)} call to {@code HbmPort}, the guard in
 * {@code register} makes that call a no-op.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Parts2Bootstrap {
    static {
        Parts2Registration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private Parts2Bootstrap() { }
}
