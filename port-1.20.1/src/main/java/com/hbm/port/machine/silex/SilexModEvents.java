package com.hbm.port.machine.silex;

import com.hbm.port.HbmPort;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration of the FEL/SILEX slice while {@code HbmPort} is owned by the merge step.
 *
 * <p>Forge injects classes annotated with {@link Mod.EventBusSubscriber} into the mod bus at the
 * end of the mod's construction, before the registry events, so the static initializer below runs
 * early enough to add every {@code DeferredRegister}. {@link SilexRegistration#register} is
 * idempotent, so the explicit call the merged {@code HbmPort} will make is a harmless no-op.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SilexModEvents {
    static {
        SilexRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private SilexModEvents() { }
}
