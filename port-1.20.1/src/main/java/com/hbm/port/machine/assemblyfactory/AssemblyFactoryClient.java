package com.hbm.port.machine.assemblyfactory;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen binding for the assembly factory. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AssemblyFactoryClient {
    private AssemblyFactoryClient() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_MENU.get(), AssemblyFactoryScreen::new));
    }
}
