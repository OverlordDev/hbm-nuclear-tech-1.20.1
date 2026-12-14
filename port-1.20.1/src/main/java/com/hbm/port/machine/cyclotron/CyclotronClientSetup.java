package com.hbm.port.machine.cyclotron;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen binding for the cyclotron and the PUREX. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CyclotronClientSetup {
    private CyclotronClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(CyclotronRegistration.MACHINE_CYCLOTRON_MENU.get(), CyclotronScreen::new);
            MenuScreens.register(CyclotronRegistration.MACHINE_PUREX_MENU.get(), PurexScreen::new);
        });
    }
}
