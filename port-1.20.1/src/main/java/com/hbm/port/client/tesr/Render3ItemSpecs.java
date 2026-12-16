package com.hbm.port.client.tesr;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Common-safe (strings and floats only) transcription of the 1.7.10 item-form renderers
 * ({@code IItemRendererProvider.getRenderer}) of the render3 machine batch: Centrifuge (also
 * the gas centrifuge, branched by stack in the original), Electrolyser, Mixer, Arc Welder,
 * Chemical Plant, Arc Furnace and Sawmill. Each spec holds the {@code renderInventory} op list
 * (GUI pixel units, converted by the renderer) and the {@code renderCommon} step list (model
 * units) exactly as the original GL calls. The sawmill's moving parts are wall-clock driven
 * and drawn by {@link Render3ItemRenderer} itself (the spec carries only its rotY 90).
 */
public final class Render3ItemSpecs {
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

    private static final String STEEL = "hbm:block/block_steel";
    private static final String STEEL_MACHINE = "hbm:block/block_steel_machine";
    private static final String MIXER = "models/machines/mixer.obj";
    private static final String MIXER_TEX = "textures/models/machines/mixer.png";
    private static final String CHEM = "models/machines/chemical_plant.obj";
    private static final String CHEM_TEX = "textures/models/machines/chemical_plant.png";
    private static final String ASSEMBLER = "models/machines/assembly_machine.obj";
    private static final String ASSEMBLER_TEX = "textures/models/machines/assembly_machine.png";
    private static final String ARC = "models/machines/arc_furnace.obj";
    private static final String ARC_TEX = "textures/models/machines/arc_furnace.png";

    public static final List<Spec> SPECS = List.of(
            spec("machine_centrifuge", STEEL, inv(t(0, -4, 0), s(3.5F)),
                    common(all("models/machines/centrifuge.obj", "textures/models/machines/centrifuge.png"))),
            spec("machine_gascent", STEEL, inv(t(0, -4, 0), s(3.5F)),
                    common(p("models/machines/gascent.obj", "Centrifuge", "textures/models/machines/gascent.png"))),
            spec("machine_electrolyser", STEEL_MACHINE, inv(t(-1, -1, 0), s(2.5F)),
                    common(s(0.5F), all("models/machines/electrolyser.obj", "textures/models/machines/electrolyser.png"))),
            spec("machine_mixer", STEEL, inv(t(0, -5, 0), s(5)),
                    common(ry(180), p(MIXER, "Main", MIXER_TEX), p(MIXER, "Mixer", MIXER_TEX))),
            spec("machine_arc_welder", STEEL, inv(t(0, -2, 0), s(4)),
                    common(all("models/machines/arc_welder.obj", "textures/models/machines/arc_welder.png"))),
            spec("machine_chemical_plant", STEEL, inv(t(0, -2.75F, 0), s(4.5F)),
                    common(ry(90), s(0.75F), p(CHEM, "Base", CHEM_TEX), p(CHEM, "Slider", CHEM_TEX),
                            p(CHEM, "Spinner", CHEM_TEX), p(CHEM, "Frame", CHEM_TEX))),
            spec("machine_assembly_machine", STEEL, inv(t(0, -2.75F, 0), s(4.5F)),
                    common(ry(90), s(0.75F), all(ASSEMBLER, ASSEMBLER_TEX))),
            spec("machine_arc_furnace", STEEL, inv(t(0, -3, 0), s(3.5F)),
                    common(s(0.5F), p(ARC, "Furnace", ARC_TEX), p(ARC, "Lid", ARC_TEX),
                            p(ARC, "Ring1", ARC_TEX), p(ARC, "Ring2", ARC_TEX), p(ARC, "Ring3", ARC_TEX),
                            p(ARC, "Electrode1", ARC_TEX), p(ARC, "Electrode2", ARC_TEX), p(ARC, "Electrode3", ARC_TEX),
                            p(ARC, "Cable1", ARC_TEX), p(ARC, "Cable2", ARC_TEX), p(ARC, "Cable3", ARC_TEX))),
            spec("machine_sawmill", STEEL, inv(t(0, -1.5F, 0), s(3.25F)), common(ry(90)))
    );

    private static final Map<String, Spec> BY_ID = new LinkedHashMap<>();

    static {
        for (Spec spec : SPECS) BY_ID.put(spec.id(), spec);
    }

    private Render3ItemSpecs() { }

    public static Spec forId(String id) {
        return BY_ID.get(id);
    }
}
