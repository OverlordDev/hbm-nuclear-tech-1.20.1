package com.hbm.port.machine.fusion;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen bindings for the two fusion stage 2 menus. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FusionStage2Client {
    private FusionStage2Client() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(FusionStage2Registration.FUSION_BREEDER_MENU.get(), FusionBreederScreen::new);
            MenuScreens.register(FusionStage2Registration.FUSION_PLASMA_FORGE_MENU.get(), FusionPlasmaForgeScreen::new);
        });
    }
}
