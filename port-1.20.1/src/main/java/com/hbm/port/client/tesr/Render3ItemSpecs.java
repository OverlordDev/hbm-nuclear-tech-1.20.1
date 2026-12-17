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
            spec("machine_sawmill", STEEL, inv(t(0, -1.5F, 0), s(3.25F)), common(ry(90))),
            spec("machine_annihilator", STEEL, inv(t(0, -3, 0), s(2.75F)),
                    common(s(0.5F),
                            p("models/machines/annihilator.obj", "Annihilator", "textures/models/machines/annihilator.png"),
                            p("models/machines/annihilator.obj", "Roller", "textures/models/machines/annihilator.png"),
                            p("models/machines/annihilator.obj", "Belt", "textures/models/machines/annihilator_belt.png"))),
            spec("machine_assembly_factory", STEEL, inv(t(0, -1.5F, 0), s(3)),
                    common(s(0.75F),
                            all("models/machines/assembly_factory.obj", "textures/models/machines/assembly_factory.png"))),
            spec("machine_catalytic_cracker", STEEL, inv(t(0, -3.5F, 0), s(1.8F)),
                    common(s(0.5F),
                            all("models/machines/catalytic_cracker.obj", "textures/models/machines/catalytic_cracker.png"))),
            spec("machine_catalytic_reformer", STEEL, inv(t(0, -3, 0), s(3.5F)),
                    common(s(0.5F),
                            all("models/machines/catalytic_reformer.obj", "textures/models/machines/catalytic_reformer.png"))),
            spec("machine_diesel", STEEL, inv(t(0, -2.5F, 0), s(5)),
                    common(s(2),
                            all("models/machines/dieselgen.obj", "textures/models/machines/dieselgen.png"))),
            spec("machine_fel", STEEL, inv(t(0, -1, 0), s(2)),
                    common(t(1, 0, 0),
                            ry(-90),
                            all("models/machines/fel.obj", "textures/models/machines/fel.png"))),
            spec("machine_flare", STEEL, inv(t(0, -4, 0), s(2.25F)),
                    common(s(0.5F),
                            all("models/machines/flare_stack.obj", "textures/models/machines/flare_stack.png"))),
            spec("machine_fracking_tower", STEEL, inv(t(0, -4.5F, 0), s(2.5F)),
                    common(s(0.25F),
                            all("models/machines/fracking_tower.obj", "textures/models/machines/fracking_tower.png"))),
            spec("machine_fraction_tower", STEEL, inv(t(0, -2.5F, 0), s(3.25F)),
                    common(all("models/machines/fraction_tower.obj", "textures/models/machines/fraction_tower.png"))),
            spec("machine_large_turbine", STEEL, inv(t(0, -1, 0), s(2.5F)),
                    common(ry(90),
                            p("models/machines/turbine.obj", "Body", "textures/models/machines/turbine.png"),
                            p("models/machines/turbine.obj", "Blades", "textures/models/turbofan_blades.png"))),
            spec("machine_liquefactor", STEEL, inv(t(0, -2.5F, 0), s(3)),
                    common(p("models/machines/liquefactor.obj", "Main", "textures/models/machines/liquefactor.png"))),
            spec("machine_lpw2", STEEL, inv(t(0, -1.5F, 0), s(0.8F)),
                    common(p("models/machines/lpw2.obj", "Frame", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "Center", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "Rotor", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "TurbineFront", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "TurbineBack", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "Piston", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "Engine", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "ShroudH", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "ShroudV", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "SuspensionLeft", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "SuspensionRight", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "SuspensionTop", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "SuspensionBottom", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "WireLeft", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "WireRight", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "Cover", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "SuspensionCoverFront", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "SuspensionCoverBack", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "SuspensionBackOuter", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "SuspensionBackCenter", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "Server1", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "Server2", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "Server3", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "Server4", "textures/models/machines/lpw2.png"),
                            p("models/machines/lpw2.obj", "Monitor", "textures/models/machines/lpw2.png"))),
            spec("machine_pumpjack", STEEL, inv(t(0, -2, 0), ry(90), s(4)),
                    common(s(0.5F),
                            t(0, 0, 3),
                            all("models/machines/pumpjack.obj", "textures/models/machines/pumpjack.png"))),
            spec("machine_radar_large", STEEL, inv(t(0, -5, 0), s(3)),
                    common(ry(180),
                            s(0.5F),
                            p("models/machines/radar_large.obj", "Radar", "textures/models/machines/radar_large.png"),
                            p("models/machines/radar_large.obj", "Dish", "textures/models/machines/radar_large.png"))),
            spec("machine_refinery", STEEL, inv(t(0, -4, 0), s(3)),
                    common(ry(180),
                            s(0.5F),
                            all("models/refinery.obj", "textures/models/refinery.png"))),
            spec("machine_rtg", STEEL, inv(t(0, -4.5F, 0), s(10)),
                    common(p("models/machines/rtg.obj", "Gen", "textures/models/machines/rtg.png"))),
            spec("machine_silex", STEEL, inv(t(0, -2.5F, 0), s(3.25F)),
                    common(all("models/machines/silex.obj", "textures/models/machines/silex.png"))),
            spec("machine_soldering_station", STEEL, inv(t(0, -1, 0), s(5)),
                    common(all("models/machines/soldering_station.obj", "textures/models/machines/soldering_station.png"))),
            spec("machine_solidifier", STEEL, inv(t(0, -2.5F, 0), s(3)),
                    common(p("models/machines/solidifier.obj", "Main", "textures/models/machines/solidifier.png"))),
            spec("machine_excavator", STEEL, inv(t(0, -2, 0), s(3)),
                    common(ry(90), s(0.5F),
                            all("models/machines/mining_drill.obj", "textures/models/machines/mining_drill.png"))),
            spec("machine_boiler", STEEL, inv(t(0, -3, 0), s(3)),
                    common(ry(90), all("models/machines/boiler.obj", "textures/models/machines/boiler.png"))),
            spec("pump_steam", STEEL, inv(t(0, -3, 0), s(2.5F)),
                    common(p("models/machines/pump.obj", "Base", "textures/models/machines/pump_steam.png"),
                            p("models/machines/pump.obj", "Rotor", "textures/models/machines/pump_steam.png"),
                            p("models/machines/pump.obj", "Arms", "textures/models/machines/pump_steam.png"),
                            p("models/machines/pump.obj", "Piston", "textures/models/machines/pump_steam.png"))),
            spec("pump_electric", STEEL, inv(t(0, -3, 0), s(2.5F)),
                    common(p("models/machines/pump.obj", "Base", "textures/models/machines/pump_electric.png"),
                            p("models/machines/pump.obj", "Rotor", "textures/models/machines/pump_electric.png"),
                            p("models/machines/pump.obj", "Arms", "textures/models/machines/pump_electric.png"),
                            p("models/machines/pump.obj", "Piston", "textures/models/machines/pump_electric.png"))),
            spec("fusion_plasma_forge", STEEL, inv(t(0, -1, 0), s(2.75F), ry(90)),
                    common(s(0.5F), ry(90), all("models/fusion/plasma_forge.obj", "textures/models/fusion/plasma_forge.png"))),
            spec("radar_screen", STEEL, inv(t(0, -3, 0), s(5.5F)),
                    common(t(0, 0, -0.5F), all("models/machines/radar_screen.obj", "textures/models/machines/radar_screen.png"))),
            spec("launch_pad_large", STEEL, inv(t(0, -3.75F, 0), s(1.625F)),
                    common(s(0.5F), ry(90), p("models/weapons/launch_pad_erector.obj", "Pad", "textures/models/launchpad/pad.png"),
                            p("models/weapons/launch_pad_erector.obj", "Atlas_Pad", "textures/models/launchpad/erector_atlas.png"), p("models/weapons/launch_pad_erector.obj", "Atlas_Erector", "textures/models/launchpad/erector_atlas.png"), p("models/weapons/launch_pad_erector.obj", "Atlas_Pivot", "textures/models/launchpad/erector_atlas.png"))),
            spec("machine_zirnox", STEEL, inv(t(0, -2, 0), s(2.8F)),
                    common(s(0.75F),
                            all("models/zirnox.obj", "textures/models/zirnox.png"))),
            spec("machine_press", STEEL, inv(t(0, -4, 0), s(4.5F)),
                    common(t(-0.5F, 0, -0.5F),
                            all("models/press_body.obj", "textures/models/press_body.png"),
                            t(0.5F, 0.5F, 0.5F),
                            all("models/press_head.obj", "textures/models/press_head.png")))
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
