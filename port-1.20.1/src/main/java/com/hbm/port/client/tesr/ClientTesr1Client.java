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
 * Client-only block entity renderer registration for the clienttesr1 slice (the priority
 * TESRs of {@code merge/audit_gaps/REPORT.md} section D/E). Self-registration in this
 * isolated worktree: the {@code @Mod.EventBusSubscriber} annotation wires the handlers on
 * the client, and {@link #construct(FMLConstructModEvent)} marks the wiring as done so the
 * explicit entry point stays harmless. Merge call (in {@code HbmPort}'s mod-bus setup):
 * {@code ClientTesr1Client.register(modBus);} — guarded, a second call is a no-op, and the
 * renderer registration itself is idempotent. Block entity types are resolved by registry
 * id through {@link ForgeRegistries} so this class carries no common-side references beyond
 * ids; an unresolvable id logs a warning instead of failing client startup (the GameTests
 * assert every id in {@link ClientTesr1Mapping} resolves).
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientTesr1Client {
    private static final Logger LOGGER = LogManager.getLogger("hbm-clienttesr1");
    private static boolean wired;
    private static boolean renderersRegistered;

    private ClientTesr1Client() { }

    /** Explicit merge entry point; see class notes. */
    public static void register(IEventBus modBus) {
        if (wired) return;
        wired = true;
        modBus.register(ClientTesr1Client.class);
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
        one(event, "machine_chemical_factory", ChemFactoryRenderer::new);
        one(event, "ammo_press", AmmoPressRenderer::new);
        one(event, "machine_cyclotron", CyclotronRenderer::new);
        one(event, "machine_purex", PurexRenderer::new);
        one(event, "machine_orbus", OrbusRenderer::new);
        one(event, "machine_mining_laser", MiningLaserRenderer::new);
        one(event, "icf", IcfRenderer::new);
        one(event, "icf_controller", IcfControllerRenderer::new);
        one(event, "machine_autosaw", AutosawRenderer::new);
        one(event, "epress", EPressRenderer::new);
        one(event, "exposure_chamber", ExposureChamberRenderer::new);
        one(event, "machine_industrial_boiler", IndustrialBoilerRenderer::new);
        one(event, "machine_hydrotreater", HydrotreaterRenderer::new);
        one(event, "machine_microwave", MicrowaveRenderer::new);
        one(event, "machine_rtg", RtgRenderer::new);
        one(event, "machine_combustion_engine", CombustionEngineRenderer::new);
        one(event, "machine_turbofan", TurbofanRenderer::new);
        one(event, "machine_pyrooven", PyroOvenRenderer::new);
        one(event, "machine_coker", CokerRenderer::new);
        one(event, "machine_ore_slopper", OreSlopperRenderer::new);
        one(event, "machine_radiolysis", RadiolysisRenderer::new);
        one(event, "furnace_combination", CombinationOvenRenderer::new);
        one(event, "machine_chungus", ChungusRenderer::new);
        one(event, "machine_satlink", SatLinkRenderer::new);
        one(event, "machine_tracking_radar", TrackingRadarRenderer::new);
        one(event, "machine_lpw2", Lpw2Renderer::new);
        one(event, "machine_battery_socket", BatterySocketRenderer::new);
        one(event, "machine_bat9000", Bat9000Renderer::new);
        one(event, "machine_battery_redd", BatteryReddRenderer::new);
        one(event, "machine_drain", DrainRenderer::new);
        one(event, "rbmk_crane_console", CraneConsoleRenderer::new);
        one(event, "tileentity_bombmulti", BombMultiRenderer::new);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void one(EntityRenderersEvent.RegisterRenderers event, String id, Supplier<?> renderer) {
        BlockEntityType<?> type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(
                ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, id));
        if (type == null) {
            LOGGER.warn("clienttesr1: no block entity type hbm:{}; renderer {} skipped", id, renderer.getClass());
            return;
        }
        event.registerBlockEntityRenderer((BlockEntityType) type, context -> (BlockEntityRenderer) renderer.get());
    }
}
