package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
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
 * Client-only block entity renderer registration for the render2 slice (the turret, nuke and
 * precision-assembler TESRs deferred by clienttesr1). Self-registration in this isolated
 * worktree: the {@code @Mod.EventBusSubscriber} annotation wires the handlers on the client,
 * and {@link #construct(FMLConstructModEvent)} marks the wiring done. Merge call (in
 * {@code HbmPort}'s mod-bus setup): {@code ClientRender2Client.register(modBus);} — guarded,
 * a second call is a no-op. Types resolve by registry id; an unresolvable id logs a warning
 * instead of crashing (the GameTests assert every id in {@link ClientRender2Mapping}).
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientRender2Client {
    private static final Logger LOGGER = LogManager.getLogger("hbm-render2");
    private static boolean wired;
    private static boolean renderersRegistered;

    private ClientRender2Client() { }

    /** Explicit merge entry point; see class notes. */
    public static void register(IEventBus modBus) {
        if (wired) return;
        wired = true;
        modBus.register(ClientRender2Client.class);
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
        one(event, "turret_chekhov", TurretChekhovRenderer::new);
        one(event, "turret_friendly", TurretFriendlyRenderer::new);
        one(event, "turret_jeremy", TurretJeremyRenderer::new);
        one(event, "turret_richard", TurretRichardRenderer::new);
        one(event, "turret_howard", TurretHowardRenderer::new);
        one(event, "turret_howard_damaged", TurretHowardDamagedRenderer::new);
        one(event, "turret_maxwell", TurretMaxwellRenderer::new);
        one(event, "turret_fritz", TurretFritzRenderer::new);
        one(event, "turret_tauon", TurretTauonRenderer::new);
        one(event, "turret_sentry", TurretSentryRenderer::new);
        one(event, "turret_sentry_damaged", TurretSentryRenderer::new);
        one(event, "turret_arty", TurretArtyRenderer::new);
        one(event, "turret_himars", TurretHimarsRenderer::new);
        one(event, "tileentity_nuke_gadget", NukeGadgetRenderer::new);
        one(event, "tileentity_nuke_boy", NukeBoyRenderer::new);
        one(event, "tileentity_nuke_man", NukeManRenderer::new);
        one(event, "tileentity_nuke_mike", NukeMikeRenderer::new);
        one(event, "tileentity_nuke_custom", NukeCustomRenderer::new);
        one(event, "tileentity_nuke_fleija", NukeFleijaRenderer::new);
        one(event, "tileentity_nuke_tsar", NukeTsarRenderer::new);
        one(event, "tileentity_nuke_prototype", NukePrototypeRenderer::new);
        one(event, "tileentity_nuke_solinium", NukeSoliniumRenderer::new);
        one(event, "tileentity_nuke_n2", NukeN2Renderer::new);
        one(event, "tileentity_nuke_fstbmb", NukeFstbmbRenderer::new);
        one(event, "machine_precass", PrecAssRenderer::new);
        one(event, "struct_icf_core", IcfMultiblockRenderer::new);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void one(EntityRenderersEvent.RegisterRenderers event, String id, Supplier<?> renderer) {
        BlockEntityType<?> type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(
                ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, id));
        if (type == null) {
            LOGGER.warn("render2: no block entity type hbm:{}; renderer {} skipped", id, renderer.getClass());
            return;
        }
        event.registerBlockEntityRenderer((BlockEntityType) type, context -> (BlockEntityRenderer) renderer.get());
    }
}
