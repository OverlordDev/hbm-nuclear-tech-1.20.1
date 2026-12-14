package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration of this slice. {@code HbmPort} is owned by the merge step and is not edited in
 * this worktree, so the mod-bus subscriber calls
 * {@link SlopperRadiolysisRegistration#register(net.minecraftforge.eventbus.api.IEventBus)} from
 * {@code FMLConstructModEvent}, which fires after mod construction and before the registry events.
 * The registration guard makes the explicit {@code HbmPort} call the merge step may add harmless.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SlopperRadiolysisAutoRegistration {
    private SlopperRadiolysisAutoRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        SlopperRadiolysisRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
