package com.hbm.port.entity.mob.client;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.glyphid.Glyphid2Registration;
import com.hbm.port.entity.glyphid.GlyphidRegistration;
import com.hbm.port.entity.mob.MobRegistration;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client registration of the reserved mob batch and of the glyphid stage 1+2 renderers the
 * glyphid slices left invisible, following the port's client-only renderer pattern
 * ({@code RenderDeliveryDrone}): a {@code Dist.CLIENT} mod-bus subscriber for
 * {@code EntityRenderersEvent.RegisterRenderers} plus the two box-model layer definitions.
 *
 * <p>Renderer mapping is the original {@code ClientProxy} one: one universal creeper renderer
 * per variant texture, the three crab renderers, {@code RenderWormHead}/{@code Body} for BOT
 * Prime, {@code RenderMaggot}, {@code RenderRubble}, {@code RenderGlyphid} for every glyphid
 * except the nuclear one, and {@code RenderGlyphidNuclear} for BIG MAN JOHNSON.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MobClient {
    /** Cyber crab box model layer. */
    public static final ModelLayerLocation CRAB_LAYER =
            new ModelLayerLocation(new ResourceLocation(HbmPort.MOD_ID, "cyber_crab"), "main");
    /** Rubble box model layer. */
    public static final ModelLayerLocation RUBBLE_LAYER =
            new ModelLayerLocation(new ResourceLocation(HbmPort.MOD_ID, "rubble"), "main");

    private MobClient() { }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CRAB_LAYER, CrabModel::createLayer);
        event.registerLayerDefinition(RUBBLE_LAYER, RubbleModel::createLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MobRegistration.CYBER_CRAB.get(), MobCrabRenderers.Cyber::new);
        event.registerEntityRenderer(MobRegistration.TESLA_CRAB.get(), MobCrabRenderers.Tesla::new);
        event.registerEntityRenderer(MobRegistration.TAINT_CRAB.get(), MobCrabRenderers.Taint::new);
        event.registerEntityRenderer(MobRegistration.NUCLEAR_CREEPER.get(),
                context -> new MobCreeperRenderer(context,
                        new ResourceLocation(HbmPort.MOD_ID, "textures/entity/creeper.png")));
        event.registerEntityRenderer(MobRegistration.TAINTED_CREEPER.get(),
                context -> new MobCreeperRenderer(context,
                        new ResourceLocation(HbmPort.MOD_ID, "textures/entity/creeper_tainted.png")));
        event.registerEntityRenderer(MobRegistration.PHOSGENE_CREEPER.get(),
                context -> new MobCreeperRenderer(context,
                        new ResourceLocation(HbmPort.MOD_ID, "textures/entity/creeper_phosgene.png")));
        event.registerEntityRenderer(MobRegistration.VOLATILE_CREEPER.get(),
                context -> new MobCreeperRenderer(context,
                        new ResourceLocation(HbmPort.MOD_ID, "textures/entity/creeper_volatile.png")));
        event.registerEntityRenderer(MobRegistration.GOLD_CREEPER.get(),
                context -> new MobCreeperRenderer(context,
                        new ResourceLocation(HbmPort.MOD_ID, "textures/entity/creeper_gold.png")));
        event.registerEntityRenderer(MobRegistration.PARASITE_MAGGOT.get(), RenderMaggot::new);
        event.registerEntityRenderer(MobRegistration.RUBBLE.get(), RenderRubble::new);
        event.registerEntityRenderer(MobRegistration.BOT_HEAD.get(), RenderWorm.Head::new);
        event.registerEntityRenderer(MobRegistration.BOT_BODY.get(), RenderWorm.Body::new);
        // Glyphid stage 1 (ClientProxy: RenderGlyphid for every glyphid but the nuclear one).
        event.registerEntityRenderer(GlyphidRegistration.GLYPHID.get(), RenderGlyphid::new);
        event.registerEntityRenderer(GlyphidRegistration.GLYPHID_BRAWLER.get(), RenderGlyphid::new);
        event.registerEntityRenderer(GlyphidRegistration.GLYPHID_BEHEMOTH.get(), RenderGlyphid::new);
        event.registerEntityRenderer(GlyphidRegistration.GLYPHID_BOMBARDIER.get(), RenderGlyphid::new);
        event.registerEntityRenderer(GlyphidRegistration.GLYPHID_DIGGER.get(), RenderGlyphid::new);
        event.registerEntityRenderer(GlyphidRegistration.GLYPHID_SCOUT.get(), RenderGlyphid::new);
        // Glyphid stage 2.
        event.registerEntityRenderer(Glyphid2Registration.GLYPHID_BLASTER.get(), RenderGlyphid::new);
        event.registerEntityRenderer(Glyphid2Registration.GLYPHID_BRENDA.get(), RenderGlyphid::new);
        event.registerEntityRenderer(Glyphid2Registration.GLYPHID_NUCLEAR.get(), RenderGlyphidNuclear::new);
    }
}
