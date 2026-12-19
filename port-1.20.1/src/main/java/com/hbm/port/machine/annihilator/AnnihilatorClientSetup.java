package com.hbm.port.machine.annihilator;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen binding for the annihilator and the force field. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class AnnihilatorClientSetup {
    private AnnihilatorClientSetup() { }

    /** The force field emitter is a TESR machine, like the original. */
    @SubscribeEvent
    public static void registerRenderers(
            net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(AnnihilatorRegistration.MACHINE_FORCEFIELD_ENTITY.get(),
                com.hbm.port.client.tesr.ForceFieldRenderer::new);
    }

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(AnnihilatorRegistration.ANNIHILATOR_MENU.get(), AnnihilatorScreen::new);
            MenuScreens.register(AnnihilatorRegistration.FORCE_FIELD_MENU.get(), ForceFieldScreen::new);
        });
    }
}
