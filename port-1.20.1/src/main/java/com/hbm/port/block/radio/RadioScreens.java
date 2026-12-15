package com.hbm.port.block.radio;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RadioScreens {
    private RadioScreens() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(RadioRegistration.AUTOCAL_MENU.get(), AutocalScreen::new);
            MenuScreens.register(RadioRegistration.TELEX_MENU.get(), TelexScreen::new);
            MenuScreens.register(RadioRegistration.RADIOREC_MENU.get(), RadioRecScreen::new);
        });
    }
}
