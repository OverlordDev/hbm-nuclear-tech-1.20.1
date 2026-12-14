package com.hbm.port.machine.epresschamber;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only menu screen wiring of the electric press and the exposure chamber. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EPressChamberClient {
    private EPressChamberClient() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(EPressChamberRegistration.EPRESS_MENU.get(), EPressScreen::new);
            MenuScreens.register(EPressChamberRegistration.EXPOSURE_CHAMBER_MENU.get(), ExposureChamberScreen::new);
        });
    }
}
