package com.hbm.port.machine.satellite;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only menu screen wiring for the satellite/radar slice. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SatelliteClientSetup {
    private SatelliteClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(SatelliteRegistration.RADAR_MENU.get(), RadarSlotsScreen::new);
            MenuScreens.register(SatelliteRegistration.RADAR_VIEW_MENU.get(), RadarViewScreen::new);
            MenuScreens.register(SatelliteRegistration.SAT_DOCK_MENU.get(), SatDockScreen::new);
            MenuScreens.register(SatelliteRegistration.SAT_LINKER_MENU.get(), SatLinkerScreen::new);
        });
    }
}
