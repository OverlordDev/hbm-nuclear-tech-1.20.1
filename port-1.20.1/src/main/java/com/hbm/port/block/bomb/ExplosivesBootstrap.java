package com.hbm.port.block.bomb;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registration of the explosives slice. {@code HbmPort} belongs to the merge step and must not
 * be edited by a sub-slice, so this {@code @EventBusSubscriber} calls
 * {@link ExplosivesRegistration#register} from {@code FMLConstructModEvent}; the guard in
 * {@code register} makes a later explicit call from the merged {@code HbmPort} a no-op.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ExplosivesBootstrap {
    private ExplosivesBootstrap() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        ExplosivesRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
