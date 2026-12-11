package com.hbm.port.machine.press;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/** Client-only wiring: screen, cutout render layer and the moving head OBJ model. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PressClient {
    private static final ResourceLocation HEAD_MODEL = new ResourceLocation(HbmPort.MOD_ID, "block/press_head");
    private static BakedModel headModel;

    private PressClient() { }

    public static BakedModel headModel() { return headModel; }

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(PressRegistration.PRESS_MENU.get(), PressScreen::new);
            ItemBlockRenderTypes.setRenderLayer(PressRegistration.PRESS.get(), RenderType.cutout());
        });
    }

    @SubscribeEvent public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(PressRegistration.PRESS_ENTITY.get(), PressRenderer::new);
    }

    @SubscribeEvent public static void registerAdditional(ModelEvent.RegisterAdditional event) { event.register(HEAD_MODEL); }

    @SubscribeEvent public static void bakingCompleted(ModelEvent.BakingCompleted event) {
        headModel = event.getModels().get(HEAD_MODEL);
        if (headModel == null) headModel = event.getModelManager().getModel(HEAD_MODEL);
    }
}
