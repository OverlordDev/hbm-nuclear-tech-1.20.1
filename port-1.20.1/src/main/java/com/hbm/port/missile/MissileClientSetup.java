package com.hbm.port.missile;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen binding for the normal/large launch pad and the rusted launch pad. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MissileClientSetup {
    private MissileClientSetup() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(MissileRegistration.LAUNCH_PAD_MENU.get(), LaunchPadScreen::new);
            MenuScreens.register(Missile3Registration.LAUNCH_PAD_RUSTED_MENU.get(), LaunchPadRustedScreen::new);
        });
    }
}
