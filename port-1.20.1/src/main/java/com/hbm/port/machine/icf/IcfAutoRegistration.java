package com.hbm.port.machine.icf;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration of the ICF slice for this isolated worktree. {@code HbmPort} is owned by the
 * merge step and is not edited; this mod-bus subscriber runs before the registry events and calls
 * the required {@link IcfRegistration#register(net.minecraftforge.eventbus.api.IEventBus)} entry
 * point. After the merge the explicit call can be added next to the other registrations; the
 * {@code registered} guard makes the second call harmless.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class IcfAutoRegistration {
    private IcfAutoRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        IcfRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
