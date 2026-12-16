package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Client-only block-entity and entity renderer registration for the render3 slice (the
 * machine TESRs deferred for missing synced state and the cloud/falling-nuke/primed-TNT
 * entity renderers). Self-registration in this isolated worktree: the
 * {@code @Mod.EventBusSubscriber} annotation wires the handlers on the client, and
 * {@link #construct(FMLConstructModEvent)} marks the wiring done. Merge call (in
 * {@code HbmPort}'s mod-bus setup): {@code ClientRender3Client.register(modBus);} — guarded,
 * a second call is a no-op. Types resolve by registry id; an unresolvable id logs a warning
 * instead of crashing (the GameTests assert every id in {@link ClientRender3Mapping}).
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientRender3Client {
    private static final Logger LOGGER = LogManager.getLogger("hbm-render3");
    private static boolean wired;
    private static boolean renderersRegistered;

    private ClientRender3Client() { }

    /** Explicit merge entry point; see class notes. */
    public static void register(IEventBus modBus) {
        if (wired) return;
        wired = true;
        modBus.register(ClientRender3Client.class);
    }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        wired = true;
    }

    @SubscribeEvent
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        if (renderersRegistered) return;
        renderersRegistered = true;
        block(event, "machine_silex", SilexRenderer::new);
        block(event, "machine_centrifuge", CentrifugeRenderer::new);
        block(event, "machine_gascent", CentrifugeRenderer::new);
        block(event, "machine_electrolyser", ElectrolyserRenderer::new);
        block(event, "machine_arc_welder", ArcWelderRenderer::new);
        block(event, "machine_mixer", MixerRenderer::new);
        block(event, "machine_liquefactor", LiquefactorRenderer::new);
        block(event, "machine_solidifier", SolidifierRenderer::new);
        block(event, "machine_chemical_plant", ChemicalPlantRenderer::new);
        block(event, "machine_assembly_machine", AssemblyMachineRenderer::new);
        block(event, "machine_arc_furnace", ArcFurnaceRenderer::new);
        block(event, "machine_refinery", RefineryRenderer::new);
        block(event, "machine_catalytic_cracker", CrackerRenderer::new);
        block(event, "machine_fraction_tower", FractionTowerRenderer::new);
        block(event, "machine_sawmill", SawmillRenderer::new);

        entity(event, "entity_cloud_fleija", NukeCloudRenderer::new);
        entity(event, "entity_cloud_solinium", NukeCloudRenderer::new);
        entity(event, "entity_cloud_rainbow", NukeCloudRenderer::new);
        entity(event, "entity_falling_bomb", FallingNukeRenderer::new);
        entity(event, "entity_ntm_tnt_primed", PrimedTntRenderer::new);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void block(EntityRenderersEvent.RegisterRenderers event, String id, Supplier<?> renderer) {
        BlockEntityType<?> type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(
                ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, id));
        if (type == null) {
            LOGGER.warn("render3: no block entity type hbm:{}; renderer {} skipped", id, renderer.getClass());
            return;
        }
        event.registerBlockEntityRenderer((BlockEntityType) type, context -> (BlockEntityRenderer) renderer.get());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void entity(EntityRenderersEvent.RegisterRenderers event, String id,
            Function<EntityRendererProvider.Context, ?> factory) {
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(
                ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, id));
        if (type == null) {
            LOGGER.warn("render3: no entity type hbm:{}; renderer {} skipped", id, factory.getClass());
            return;
        }
        event.registerEntityRenderer((EntityType) type, context -> (EntityRenderer) factory.apply(context));
    }
}
