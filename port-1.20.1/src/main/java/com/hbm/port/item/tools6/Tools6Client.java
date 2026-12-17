package com.hbm.port.item.tools6;

import com.hbm.port.HbmPort;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client side of the pipettes: the overlay is tinted with the fluid colour and swapped for the empty icon. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Tools6Client {
    private Tools6Client() { }

    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Item event) {
        for (String id : Tools6.PIPETTE_IDS) {
            event.register((stack, layer) -> {
                if (layer != 1 || !(stack.getItem() instanceof Tools6.PipetteItem pipette)) return -1;
                int color = pipette.getType(stack).getColor();
                return color < 0 ? 0xFFFFFF : 0xFF000000 | color;
            }, Tools6.item(id));
        }
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (String id : Tools6.PIPETTE_IDS) {
                ItemProperties.register(Tools6.item(id), new ResourceLocation(HbmPort.MOD_ID, "filled"),
                        (stack, level, entity, seed) -> stack.getItem() instanceof Tools6.PipetteItem pipette
                                && pipette.getFill(stack) > 0 ? 1F : 0F);
            }
        });
    }
}
