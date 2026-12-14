package com.hbm.port.machine.turbinereformer;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only menu screen wiring for the large turbine and the catalytic reformer. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TurbineReformerClientSetup {
    private TurbineReformerClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(TurbineReformerRegistration.MACHINE_LARGE_TURBINE_MENU.get(), LargeTurbineScreen::new);
            MenuScreens.register(TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER_MENU.get(), ReformerScreen::new);
        });
    }
}
