package com.hbm.port.block.deco;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Self-registers the deco batch on the mod bus so the module is complete and testable on its own.
 * HbmPort also calls {@link DecoRegistration#register(net.minecraftforge.eventbus.api.IEventBus)};
 * the guard in that method makes the second call a no-op.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DecoBootstrap {
    private DecoBootstrap() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        DecoRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
