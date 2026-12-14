package com.hbm.port.machine.battery;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-side screen registration for the four battery menus. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BatteryClientSetup {
    private BatteryClientSetup() { }

    @SubscribeEvent public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(BatteryRegistration.BATTERY_MENU.get(), BatteryScreen::new);
            MenuScreens.register(BatteryRegistration.BATTERY_SOCKET_MENU.get(), BatterySocketScreen::new);
            MenuScreens.register(BatteryRegistration.BATTERY_REDD_MENU.get(), BatteryReddScreen::new);
            MenuScreens.register(BatteryRegistration.BATTERY_TANK_MENU.get(), BatteryTankScreen::new);
        });
    }
}
