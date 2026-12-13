package com.hbm.port.machine.fusion;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen bindings for the fusion menus. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FusionClient {
    private FusionClient() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(FusionRegistration.FUSION_TORUS_MENU.get(), FusionTorusScreen::new);
            MenuScreens.register(FusionRegistration.FUSION_KLYSTRON_MENU.get(), FusionKlystronScreen::new);
        });
    }
}
