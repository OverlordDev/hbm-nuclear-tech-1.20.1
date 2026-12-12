package com.hbm.port.material.uf6;

import com.hbm.port.HbmPort;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration hook for the yellowcake/UF6 slice. {@code HbmPort} is owned by the merge step
 * and is not edited here, so this mod-bus subscriber is discovered and initialised by Forge during
 * mod construction, before any registry event. It calls {@link Uf6Registration#register}, which is
 * idempotent; a later explicit call from {@code HbmPort} remains a no-op.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
final class Uf6RegistrationHook {
    static {
        Uf6Registration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private Uf6RegistrationHook() { }
}
