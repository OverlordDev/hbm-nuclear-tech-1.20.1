package com.hbm.port.machine.chemfactory;

import com.hbm.port.HbmPort;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-wiring hook of the chemical factory slice.
 *
 * <p>Forge loads every {@code @EventBusSubscriber} class while it constructs the mod, which is
 * before the first {@code RegisterEvent} is posted, so this static initialiser adds the slice's
 * registry listeners in time even though {@code HbmPort} (owned by the merge step) does not call
 * {@link ChemFactoryRegistration#register(net.minecraftforge.eventbus.api.IEventBus)} yet. If the
 * merge adds that call later, the guard in {@code register} keeps this a no-op.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ChemFactoryHook {
    static {
        ChemFactoryRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private ChemFactoryHook() { }
}
