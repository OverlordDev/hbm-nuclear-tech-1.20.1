package com.hbm.port.client.tesr;

import java.util.List;

/**
 * Common-safe (strings only) twin of the tesr4 client registration table, so the dedicated
 * GameTests can assert every renderer class, registry id and asset without loading client
 * classes. Each entry is one registered block entity type; {@code KlystronRenderer} covers
 * both klystrons and is listed twice.
 */
public final class ClientRender4Mapping {
    /** original renderer class, port renderer class, block entity id, model, texture. */
    public record Entry(String originalRenderer, String portRenderer, String blockEntityId,
            String model, String texture) { }

    public static final List<Entry> ENTRIES = List.of(
            new Entry("RenderCrystallizer", "CrystallizerRenderer", "machine_crystallizer",
                    "models/machines/acidizer.obj", "textures/models/machines/acidizer.png"),
            new Entry("RenderCompressor", "CompressorRenderer", "machine_compressor",
                    "models/machines/compressor.obj", "textures/models/machines/compressor.png"),
            new Entry("RenderCompressorCompact", "CompressorCompactRenderer", "machine_compressor_compact",
                    "models/machines/compressor_compact.obj", "textures/models/machines/compressor_compact.png"),
            new Entry("RenderPumpjack", "PumpjackRenderer", "machine_pumpjack",
                    "models/machines/pumpjack.obj", "textures/models/machines/pumpjack.png"),
            new Entry("RenderBigTurbine", "LargeTurbineRenderer", "machine_large_turbine",
                    "models/machines/turbine.obj", "textures/models/machines/turbine.png"),
            new Entry("RenderIndustrialTurbine", "IndustrialTurbineRenderer", "machine_industrial_turbine",
                    "models/machines/industrial_turbine.obj", "textures/models/machines/industrial_turbine.png"),
            new Entry("RenderRotaryFurnace", "RotaryFurnaceRenderer", "machine_rotary_furnace",
                    "models/machines/rotary_furnace.obj", "textures/models/machines/rotary_furnace.png"),
            new Entry("RenderFEL", "FelRenderer", "machine_fel",
                    "models/machines/fel.obj", "textures/models/machines/fel.png"),
            new Entry("RenderGasFlare", "FlareRenderer", "machine_flare",
                    "models/machines/flare_stack.obj", "textures/models/machines/flare_stack.png"),
            new Entry("RenderFusionKlystron", "KlystronRenderer", "fusion_klystron",
                    "models/fusion/klystron.obj", "textures/models/fusion/klystron.png"),
            new Entry("RenderFusionKlystronCreative", "KlystronRenderer", "fusion_klystron_creative",
                    "models/fusion/klystron.obj", "textures/models/fusion/klystron_creative.png"),
            new Entry("RenderFusionMHDT", "MhdtRenderer", "fusion_mhdt",
                    "models/fusion/mhdt.obj", "textures/models/fusion/mhdt.png"),
            new Entry("RenderFusionBreeder", "FusionBreederRenderer", "fusion_breeder",
                    "models/fusion/breeder.obj", "textures/models/fusion/breeder.png"),
            new Entry("RenderFusionCollector", "FusionCollectorRenderer", "fusion_collector",
                    "models/fusion/collector.obj", "textures/models/fusion/collector.png"),
            new Entry("RenderFusionBoiler", "FusionBoilerRenderer", "fusion_boiler",
                    "models/fusion/boiler.obj", "textures/models/fusion/boiler.png"),
            new Entry("RenderFusionCoupler", "FusionCouplerRenderer", "fusion_coupler",
                    "models/fusion/coupler.obj", "textures/models/fusion/coupler.png"),
            new Entry("RenderFusionTorus", "FusionTorusRenderer", "fusion_torus",
                    "models/fusion/torus.obj", "textures/models/fusion/torus.png"),
            new Entry("RenderDerrick", "DerrickRenderer", "machine_well",
                    "models/machines/derrick.obj", "textures/models/machines/derrick.png"),
            new Entry("RenderGeiger", "GeigerRenderer", "geiger",
                    "models/blocks/geiger_counter.obj", "textures/blocks/geiger.png"));

    /** Supplementary assets used by the renderers beyond the per-entry model/texture pair. */
    public static final List<String> EXTRA_ASSETS = List.of(
            "textures/models/turbofan_blades.png",
            "textures/models/fusion/plasma.png",
            "textures/models/fusion/plasma_glow.png",
            "textures/models/fusion/plasma_sparkle.png",
            "textures/gui/fluids/peroxide.png");

    private ClientRender4Mapping() { }
}
