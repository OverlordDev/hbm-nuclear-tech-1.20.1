package com.hbm.port.block.legacy3;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client screen wiring for the radar and custom machine menus. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Legacy3Client {
    private Legacy3Client() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(Legacy3Registration.RADAR_MENU.get(), TrackingRadarScreen::new);
            MenuScreens.register(Legacy3Registration.CUSTOM_MACHINE_MENU.get(), CustomMachineScreen::new);
        });
    }
}
