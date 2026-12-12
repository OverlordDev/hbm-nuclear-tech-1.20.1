package com.hbm.port.machine.fluidutil;

import com.hbm.port.HbmPort;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Worktree-local self-registration for the fluid utility slice.
 *
 * <p>The task requires {@link FluidUtilRegistration#register} without editing {@code HbmPort}.
 * Forge loads every {@code @Mod.EventBusSubscriber} class during mod construction
 * ({@code AutomaticEventSubscriber.inject} runs right after the {@code @Mod} instance is built),
 * so this static initializer registers the deferred registers before the registry events fire.
 * The merge step may instead call {@code FluidUtilRegistration.register(modBus)} from
 * {@code HbmPort}; the guard in {@code register} makes the second call a no-op.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FluidUtilBootstrap {
    static {
        FluidUtilRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private FluidUtilBootstrap() { }
}
