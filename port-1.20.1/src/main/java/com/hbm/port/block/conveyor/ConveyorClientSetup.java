package com.hbm.port.block.conveyor;

import com.hbm.port.HbmPort;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client binding of the moving item renderer; the blocks themselves use plain JSON models. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ConveyorClientSetup {
    private ConveyorClientSetup() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> EntityRenderers.register(ConveyorRegistration.MOVING_ITEM.get(),
                MovingItemRenderer::new));
        event.enqueueWork(() -> EntityRenderers.register(ConveyorRegistration.MOVING_PACKAGE.get(),
                MovingPackageRenderer::new));
    }
}
