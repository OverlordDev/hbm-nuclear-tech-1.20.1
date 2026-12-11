package com.hbm.port.machine.solar;

import com.hbm.port.HbmPort;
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

/** Client-only wiring for the solar mirror panel model and renderer. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SolarClient {
    private static final ResourceLocation PANEL_MODEL = new ResourceLocation(HbmPort.MOD_ID, "block/solar_mirror_panel");
    private static BakedModel panelModel;

    private SolarClient() { }

    public static BakedModel panelModel() { return panelModel; }

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(SolarRegistration.MACHINE_SOLAR_BOILER.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(SolarRegistration.SOLAR_MIRROR.get(), RenderType.cutout());
        });
    }

    @SubscribeEvent public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SolarRegistration.SOLAR_MIRROR_ENTITY.get(), SolarMirrorRenderer::new);
    }

    @SubscribeEvent public static void registerAdditional(ModelEvent.RegisterAdditional event) {
        event.register(PANEL_MODEL);
    }

    @SubscribeEvent public static void bakingCompleted(ModelEvent.BakingCompleted event) {
        panelModel = event.getModels().get(PANEL_MODEL);
        if (panelModel == null) panelModel = event.getModelManager().getModel(PANEL_MODEL);
    }
}
