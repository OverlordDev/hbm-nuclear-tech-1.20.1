package com.hbm.port.machine.oreproc;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client wiring: the two machine screens and the damage-driven electrode sprites. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class OreProcClient {
    private OreProcClient() { }

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(OreProcRegistration.CRYSTALLIZER_MENU.get(), CrystallizerScreen::new);
            MenuScreens.register(OreProcRegistration.ARC_FURNACE_MENU.get(), ArcFurnaceScreen::new);
            ItemProperties.register(OreProcRegistration.ARC_ELECTRODE.get(), new ResourceLocation(HbmPort.MOD_ID, "electrode"),
                    (stack, level, entity, seed) -> stack.getDamageValue() / 100.0F);
            ItemProperties.register(OreProcRegistration.ARC_ELECTRODE_BURNT.get(), new ResourceLocation(HbmPort.MOD_ID, "electrode"),
                    (stack, level, entity, seed) -> stack.getDamageValue() / 100.0F);
        });
    }
}
