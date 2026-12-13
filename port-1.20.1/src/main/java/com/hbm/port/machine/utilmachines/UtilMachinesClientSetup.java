package com.hbm.port.machine.utilmachines;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only menu screen wiring for the combination oven and the fracking tower. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class UtilMachinesClientSetup {
    private UtilMachinesClientSetup() { }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(UtilMachinesRegistration.FURNACE_COMBINATION_MENU.get(), CombinationOvenScreen::new);
            MenuScreens.register(UtilMachinesRegistration.MACHINE_FRACKING_TOWER_MENU.get(), FrackingTowerScreen::new);
        });
    }
}
