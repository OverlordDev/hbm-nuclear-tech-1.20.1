package com.hbm.port.block.radiation;

import com.hbm.port.HbmPort;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RadiationBlocksClient {
    private RadiationBlocksClient() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(RadiationBlocksRegistration.SELLAFIELD.get().asItem(),
                new ResourceLocation(HbmPort.MOD_ID, "sellafite"),
                (stack, level, entity, seed) -> SellafiteBlock.stage(stack) / 5F));
    }
}
