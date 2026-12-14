package com.hbm.port.block.crane;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only menu screen wiring for the six crane GUIs. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CraneClientSetup {
    private CraneClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(CraneRegistration.CRANE_EXTRACTOR_MENU.get(), CraneExtractorScreen::new);
            MenuScreens.register(CraneRegistration.CRANE_INSERTER_MENU.get(), CraneInserterScreen::new);
            MenuScreens.register(CraneRegistration.CRANE_GRABBER_MENU.get(), CraneGrabberScreen::new);
            MenuScreens.register(CraneRegistration.CRANE_ROUTER_MENU.get(), CraneRouterScreen::new);
            MenuScreens.register(CraneRegistration.CRANE_BOXER_MENU.get(), CraneBoxerScreen::new);
            MenuScreens.register(CraneRegistration.CRANE_UNBOXER_MENU.get(), CraneUnboxerScreen::new);
        });
    }
}
