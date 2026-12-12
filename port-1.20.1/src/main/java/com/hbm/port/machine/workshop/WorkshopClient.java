package com.hbm.port.machine.workshop;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen binding for the two workshop machines. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WorkshopClient {
    private WorkshopClient() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(WorkshopRegistration.SOLDERING_STATION_MENU.get(), SolderingStationScreen::new);
            MenuScreens.register(WorkshopRegistration.ROTARY_FURNACE_MENU.get(), RotaryFurnaceScreen::new);
        });
    }
}
