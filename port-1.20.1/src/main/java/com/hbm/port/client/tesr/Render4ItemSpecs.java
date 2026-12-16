package com.hbm.port.client.tesr;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Common-safe (strings and floats only) transcription of the 1.7.10 item-form renderers
 * ({@code IItemRendererProvider.getRenderer}) of the tesr4 batch: Crystallizer, Compressor,
 * CompressorCompact, IndustrialTurbine, RotaryFurnace, FusionKlystron,
 * FusionKlystronCreative, FusionBreeder, FusionCollector, FusionBoiler, FusionMHDT,
 * FusionCoupler, FusionTorus, Derrick and Geiger. Each spec holds the original
 * {@code renderInventory} ops (GUI pixel units) and {@code renderCommon} steps (model units).
 * Wall-clock part spins of the original item forms (compressor pump/fan, turbine flywheel,
 * klystron rotor, MHDT coils, torus magnet) are not replayed; the parts are drawn in their
 * rest pose.
 */
public final class Render4ItemSpecs {
    /** One GL transform: kind 0=T(xyz) 1=S(xyz) 2=RX 3=RY 4=RZ. */
    public record Op(int kind, float a, float b, float c) { }
    /** One OBJ draw: {@code part} null draws the whole mesh ({@code renderAll}). */
    public record Part(String mesh, String part, String tex) { }
    /** One item renderer spec; {@code particle} is the item-model fallback texture id. */
    public record Spec(String id, String particle, List<Object> inv, List<Object> common) { }

    private static Op t(float x, float y, float z) { return new Op(0, x, y, z); }
    private static Op s(float v) { return new Op(1, v, v, v); }
    private static Op rx(float d) { return new Op(2, d, 0, 0); }
    private static Op ry(float d) { return new Op(3, d, 0, 0); }
    private static Op rz(float d) { return new Op(4, d, 0, 0); }
    private static Part p(String mesh, String part, String tex) { return new Part(mesh, part, tex); }
    private static Part all(String mesh, String tex) { return new Part(mesh, null, tex); }
    private static List<Object> inv(Object... ops) { return List.of(ops); }
    private static List<Object> common(Object... steps) { return List.of(steps); }
    private static Spec spec(String id, String particle, List<Object> inv, List<Object> common) {
        return new Spec(id, particle, inv, common);
    }

    private static final String CRYST = "models/machines/acidizer.obj";
    private static final String CRYST_TEX = "textures/models/machines/acidizer.png";
    private static final String COMP = "models/machines/compressor.obj";
    private static final String COMP_TEX = "textures/models/machines/compressor.png";
    private static final String TURBINE = "models/machines/industrial_turbine.obj";
    private static final String TURBINE_TEX = "textures/models/machines/industrial_turbine.png";
    private static final String ROTARY = "models/machines/rotary_furnace.obj";
    private static final String ROTARY_TEX = "textures/models/machines/rotary_furnace.png";
    private static final String KLYSTRON = "models/fusion/klystron.obj";
    private static final String KLYSTRON_TEX = "textures/models/fusion/klystron.png";
    private static final String KLYSTRON_CREATIVE_TEX = "textures/models/fusion/klystron_creative.png";

    public static final List<Spec> SPECS = List.of(
            spec("machine_crystallizer", "hbm:block/machine_crystallizer", inv(t(0, -4, 0), s(2)),
                    common(p(CRYST, "Body", CRYST_TEX), p(CRYST, "Spinner", CRYST_TEX))),
            spec("machine_compressor", "hbm:block/block_steel_machine", inv(t(0, -4, 0), s(3)),
                    common(s(0.5F), p(COMP, "Compressor", COMP_TEX), p(COMP, "Pump", COMP_TEX), p(COMP, "Fan", COMP_TEX))),
            spec("machine_compressor_compact", "hbm:block/block_steel_machine", inv(t(-1, -1, 0), s(2.75F)),
                    common(s(0.75F), t(0.5F, 0, 0), all("models/machines/compressor_compact.obj",
                            "textures/models/machines/compressor_compact.png"))),
            spec("machine_industrial_turbine", "hbm:block/block_steel", inv(t(1, 0, 0), s(3)),
                    common(ry(90), s(0.75F), t(0.5F, 0, 0), p(TURBINE, "Turbine", TURBINE_TEX),
                            t(0, 1.5F, 0), rz(135), t(0, -1.5F, 0), p(TURBINE, "Gauge", TURBINE_TEX),
                            t(0, 1.5F, 0), t(0, -1.5F, 0), p(TURBINE, "Flywheel", TURBINE_TEX))),
            spec("machine_rotary_furnace", "hbm:block/brick_fire", inv(t(0, -2, 0), s(3.5F)),
                    common(s(0.625F), ry(90), all(ROTARY, ROTARY_TEX))),
            spec("fusion_klystron", "hbm:block/block_steel", inv(t(0, -3, 1), s(3.5F), ry(90)),
                    common(s(0.5F), ry(90), p(KLYSTRON, "Klystron", KLYSTRON_TEX),
                            t(0, 2.5F, 0), rx(0), t(0, -2.5F, 0), p(KLYSTRON, "Rotor", KLYSTRON_TEX))),
            spec("fusion_klystron_creative", "hbm:block/block_steel", inv(t(0, -3, 1), s(3.5F), ry(90)),
                    common(s(0.5F), ry(90), p(KLYSTRON, "Klystron", KLYSTRON_CREATIVE_TEX),
                            t(0, 2.5F, 0), rx(0), t(0, -2.5F, 0), p(KLYSTRON, "Rotor", KLYSTRON_CREATIVE_TEX))),
            spec("fusion_breeder", "hbm:block/block_steel", inv(t(0, -3, 0), s(5), ry(90)),
                    common(s(0.5F), ry(90), p("models/fusion/breeder.obj", "Breeder", "textures/models/fusion/breeder.png"))),
            spec("fusion_collector", "hbm:block/block_steel", inv(t(0, -2, 0), s(5), ry(90)),
                    common(s(0.5F), ry(90), all("models/fusion/collector.obj", "textures/models/fusion/collector.png"))),
            spec("fusion_boiler", "hbm:block/block_steel", inv(t(0, -1, 0), s(3.5F), ry(90)),
                    common(s(0.5F), ry(90), all("models/fusion/boiler.obj", "textures/models/fusion/boiler.png"))),
            spec("fusion_mhdt", "hbm:block/block_steel", inv(s(2.5F), ry(90)),
                    common(s(0.5F), ry(90), p("models/fusion/mhdt.obj", "Turbine", "textures/models/fusion/mhdt.png"),
                            t(0, 1.5F, 0), rx(0), t(0, -1.5F, 0), p("models/fusion/mhdt.obj", "Coils", "textures/models/fusion/mhdt.png"))),
            spec("fusion_coupler", "hbm:block/block_steel", inv(t(0, -3, 0), s(6), ry(90)),
                    common(s(0.5F), ry(90), all("models/fusion/coupler.obj", "textures/models/fusion/coupler.png"))),
            spec("fusion_torus", "hbm:block/block_steel", inv(s(2)),
                    common(s(0.5F), ry(90), p("models/fusion/torus.obj", "Torus", "textures/models/fusion/torus.png"),
                            p("models/fusion/torus.obj", "Magnet", "textures/models/fusion/torus.png"))),
            spec("machine_well", "hbm:block/utility/derrick", inv(t(0, -4, 0), s(3)),
                    common(ry(90), s(0.5F), all("models/machines/derrick.obj", "textures/models/machines/derrick.png"))),
            spec("geiger", "hbm:block/geiger", inv(s(10)),
                    common(t(0.2F, 0, 0), ry(90), all("models/blocks/geiger_counter.obj", "textures/blocks/geiger.png")))
    );

    private static final Map<String, Spec> BY_ID = new LinkedHashMap<>();

    static {
        for (Spec spec : SPECS) BY_ID.put(spec.id(), spec);
    }

    private Render4ItemSpecs() { }

    public static Spec forId(String id) {
        return BY_ID.get(id);
    }
}
