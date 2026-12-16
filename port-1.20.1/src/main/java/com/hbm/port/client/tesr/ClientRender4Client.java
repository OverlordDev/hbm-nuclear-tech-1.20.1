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
 * Client-only block-entity renderer registration for the tesr4 slice (crystallizer,
 * compressors, pumpjack, large/industrial turbines, rotary furnace, FEL, gas flare, fusion
 * klystrons/stage-2 bodies/torus, derrick and geiger). Self-registration in this worktree:
 * the {@code @Mod.EventBusSubscriber} annotation wires the handlers on the client and
 * {@link #construct(FMLConstructModEvent)} marks the wiring done. Merge call (in
 * {@code HbmPort}'s mod-bus setup): {@code ClientRender4Client.register(modBus);} — guarded,
 * a second call is a no-op. Types resolve by registry id; an unresolvable id logs a warning
 * instead of crashing (the GameTests assert every id in {@link ClientRender4Mapping}).
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientRender4Client {
    private static final Logger LOGGER = LogManager.getLogger("hbm-tesr4");
    private static boolean wired;
    private static boolean renderersRegistered;

    private ClientRender4Client() { }

    /** Explicit merge entry point; see class notes. */
    public static void register(IEventBus modBus) {
        if (wired) return;
        wired = true;
        modBus.register(ClientRender4Client.class);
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
        block(event, "machine_crystallizer", CrystallizerRenderer::new);
        block(event, "machine_compressor", CompressorRenderer::new);
        block(event, "machine_compressor_compact", CompressorCompactRenderer::new);
        block(event, "machine_pumpjack", PumpjackRenderer::new);
        block(event, "machine_large_turbine", LargeTurbineRenderer::new);
        block(event, "machine_industrial_turbine", IndustrialTurbineRenderer::new);
        block(event, "machine_rotary_furnace", RotaryFurnaceRenderer::new);
        block(event, "machine_fel", FelRenderer::new);
        block(event, "machine_flare", FlareRenderer::new);
        block(event, "fusion_klystron", KlystronRenderer::new);
        block(event, "fusion_klystron_creative", KlystronRenderer::new);
        block(event, "fusion_mhdt", MhdtRenderer::new);
        block(event, "fusion_breeder", FusionBreederRenderer::new);
        block(event, "fusion_collector", FusionCollectorRenderer::new);
        block(event, "fusion_boiler", FusionBoilerRenderer::new);
        block(event, "fusion_coupler", FusionCouplerRenderer::new);
        block(event, "fusion_torus", FusionTorusRenderer::new);
        block(event, "machine_well", DerrickRenderer::new);
        block(event, "geiger", GeigerRenderer::new);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void block(EntityRenderersEvent.RegisterRenderers event, String id, Supplier<?> renderer) {
        BlockEntityType<?> type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(
                ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, id));
        if (type == null) {
            LOGGER.warn("tesr4: no block entity type hbm:{}; renderer {} skipped", id, renderer.getClass());
            return;
        }
        event.registerBlockEntityRenderer((BlockEntityType) type, context -> (BlockEntityRenderer) renderer.get());
    }
}
