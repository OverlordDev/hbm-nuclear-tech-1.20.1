package com.hbm.port.machine.reactorlegacy;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen binding for the two legacy reactors. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ReactorLegacyClient {
    private ReactorLegacyClient() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ReactorLegacyRegistration.MACHINE_REACTOR_MENU.get(), BreedingReactorScreen::new);
            MenuScreens.register(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_MENU.get(), ResearchReactorScreen::new);
        });
    }
}
