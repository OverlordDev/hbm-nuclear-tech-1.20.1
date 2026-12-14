package com.hbm.port.machine.orbusprecass;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen wiring of the two machines. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class OrbusPrecassClientSetup {
    private OrbusPrecassClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(OrbusPrecassRegistration.ORBUS_MENU.get(), OrbusScreen::new);
            MenuScreens.register(OrbusPrecassRegistration.PRECASS_MENU.get(), PrecAssScreen::new);
        });
    }
}
