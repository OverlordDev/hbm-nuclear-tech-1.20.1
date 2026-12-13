package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only screen and debris renderer binding for stage 3. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RbmkStage3Client {
    private RbmkStage3Client() { }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(RbmkStage3Registration.RBMK_CONTROL_MENU.get(), RbmkControlScreen::new);
            EntityRenderers.register(RbmkStage3Registration.RBMK_DEBRIS_ENTITY.get(), RbmkDebrisRenderer::new);
        });
    }
}
