package com.hbm.port.client.tesr;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

/**
 * Common-safe (strings and floats only) transcription of the original 1.7.10 item-form
 * renderers for the render2 slice: the {@code IItemRendererProvider} entries of the turret,
 * nuke and machine TESRs plus the matching {@code ItemRenderLibrary} entries. Each spec is the
 * original {@code renderInventory} op list (GUI pixel units, converted by the renderer) and
 * the {@code renderCommon} step list (model units): {@link Op} transforms and {@link Part}
 * draws interleaved exactly as the original GL calls. The autosaw spec carries only its
 * common scale/rotate; its arm chain is drawn by {@link Render2ItemRenderer} because it is
 * stateful (wall-clock spin), and the precass {@code ARMS} op draws the four fixed arms.
 */
public final class Render2ItemSpecs {
    /** One GL transform: kind 0=T(xyz) 1=S(xyz) 2=RX 3=RY 4=RZ 5=precass arms(a,b,c angles). */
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
    private static Op arms() { return new Op(5, 45, -30, 45); }
    private static Part p(String mesh, String part, String tex) { return new Part(mesh, part, tex); }
    private static Part all(String mesh, String tex) { return new Part(mesh, null, tex); }
    private static List<Object> inv(Object... ops) { return List.of(ops); }
    private static List<Object> common(Object... steps) { return List.of(steps); }
    private static Spec spec(String id, String particle, List<Object> inv, List<Object> common) {
        return new Spec(id, particle, inv, common);
    }

    private static final String STEEL = "hbm:block/block_steel";
    private static final String RUST = "hbm:block/block_rust";
    private static final String CHEKHOV = "models/turrets/turret_chekhov.obj";
    private static final String T_BASE = "textures/models/turrets/base.png";
    private static final String T_CARR = "textures/models/turrets/carriage.png";

    public static final List<Spec> SPECS = List.of(
            // ---- clienttesr1 machines with an original item renderer ----
            spec("machine_chemical_factory", STEEL, inv(t(0, -1.5F, 0), s(3)),
                    common(s(0.75F), p("models/machines/chemical_factory.obj", "Base", "textures/models/machines/chemical_factory.png"),
                            p("models/machines/chemical_factory.obj", "Frame", "textures/models/machines/chemical_factory.png"),
                            p("models/machines/chemical_factory.obj", "Fan1", "textures/models/machines/chemical_factory.png"),
                            p("models/machines/chemical_factory.obj", "Fan2", "textures/models/machines/chemical_factory.png"))),
            spec("machine_ammo_press", STEEL, inv(t(0, -2.5F, 0), s(5)),
                    common(ry(90), all("models/machines/ammo_press.obj", "textures/models/machines/ammo_press.png"))),
            spec("machine_cyclotron", STEEL, inv(t(0, -1, 0), s(2.75F)),
                    common(p("models/machines/cyclotron.obj", "Body", "textures/models/machines/cyclotron.png"),
                            p("models/machines/cyclotron.obj", "B1", "textures/models/machines/cyclotron_ashes.png"),
                            p("models/machines/cyclotron.obj", "B2", "textures/models/machines/cyclotron_book.png"),
                            p("models/machines/cyclotron.obj", "B3", "textures/models/machines/cyclotron_gavel.png"),
                            p("models/machines/cyclotron.obj", "B4", "textures/models/machines/cyclotron_coin.png"))),
            spec("machine_purex", STEEL, inv(t(0, -2.5F, 0), s(2.5F)),
                    common(s(0.75F), p("models/machines/purex.obj", "Base", "textures/models/machines/purex.png"),
                            p("models/machines/purex.obj", "Frame", "textures/models/machines/purex.png"),
                            p("models/machines/purex.obj", "Fan", "textures/models/machines/purex.png"),
                            p("models/machines/purex.obj", "Pump", "textures/models/machines/purex.png"))),
            spec("machine_orbus", STEEL, inv(t(0, -3, 0), s(2)),
                    common(all("models/machines/orbus.obj", "textures/models/machines/orbus.png"))),
            spec("machine_mining_laser", STEEL, inv(t(0, -0.5F, 0), s(3)),
                    common(p("models/machines/mining_laser.obj", "Base", "textures/models/machines/mining_laser_base.png"),
                            p("models/machines/mining_laser.obj", "Pivot", "textures/models/machines/mining_laser_pivot.png"),
                            t(0, -1, 0.75F), rx(90),
                            p("models/machines/mining_laser.obj", "Laser", "textures/models/machines/mining_laser_laser.png"))),
            spec("icf", STEEL, inv(t(0, -1.5F, 0), s(2.125F)),
                    common(s(0.5F), ry(90), all("models/reactors/icf.obj", "textures/models/machines/icf.png"))),
            spec("machine_autosaw", STEEL, inv(t(0, -3.5F, -3), s(5)),
                    common(s(0.5F), ry(-90))),
            spec("machine_epress", STEEL, inv(t(0, -4, 0), s(4.5F)),
                    common(all("models/epress_body.obj", "textures/models/epress_body.png"), t(0, 1.5F, 0),
                            all("models/epress_head.obj", "textures/models/epress_head.png"))),
            spec("machine_exposure_chamber", STEEL, inv(t(0, -1.5F, 0), s(3)),
                    common(t(1.5F, 0, 0), ry(90), s(0.5F),
                            all("models/machines/exposure_chamber.obj", "textures/models/machines/exposure_chamber.png"))),
            spec("machine_industrial_boiler", STEEL, inv(t(0, -3, 0), s(2.5F)),
                    common(ry(90), all("models/machines/industrial_boiler.obj", "textures/models/machines/industrial_boiler.png"))),
            spec("machine_hydrotreater", STEEL, inv(t(0, -4, 0), s(4)),
                    common(s(0.5F), all("models/machines/hydrotreater.obj", "textures/models/machines/hydrotreater.png"))),
            spec("machine_microwave", STEEL, inv(t(0, -4, 4), s(5)),
                    common(t(-2, -2, 1), s(3),
                            p("models/machines/microwave.obj", "mainbody_Cube.001", "textures/models/machines/microwave.png"),
                            p("models/machines/microwave.obj", "window_Cube.002", "textures/models/machines/microwave.png"))),
            spec("machine_combustion_engine", STEEL, inv(t(0, -1, 0), s(2.75F)),
                    common(ry(90), t(0, 0, 2.75F),
                            all("models/machines/combustion_engine.obj", "textures/models/machines/combustion_engine.png"))),
            spec("machine_turbofan", STEEL, inv(ry(90), s(2.25F)),
                    common(p("models/machines/turbofan.obj", "Body", "textures/models/machines/turbofan.png"),
                            p("models/machines/turbofan.obj", "Blades", "textures/models/machines/turbofan.png"),
                            p("models/machines/turbofan.obj", "Afterburner", "textures/models/machines/turbofan_back.png"))),
            spec("machine_pyrooven", STEEL, inv(t(0, -1, 0), s(3.5F)),
                    common(s(0.5F), ry(90), all("models/machines/pyrooven.obj", "textures/models/machines/pyrooven.png"))),
            spec("machine_coker", STEEL, inv(t(0, -5, 0), s(2.75F)),
                    common(s(0.25F), all("models/machines/coker.obj", "textures/models/machines/coker.png"))),
            spec("machine_ore_slopper", STEEL, inv(t(0, -3, 0), s(3.75F)),
                    common(s(0.5F), ry(-90), all("models/machines/ore_slopper.obj", "textures/models/machines/ore_slopper.png"))),
            spec("machine_radiolysis", STEEL, inv(t(0, -2.5F, 0), s(3)),
                    common(all("models/radiolysis.obj", "textures/models/radiolysis.png"))),
            spec("furnace_combination", STEEL, inv(t(0, -1.5F, 0), s(3.25F)),
                    common(all("models/machines/combination_oven.obj", "textures/models/machines/combination_oven.png"))),
            spec("machine_chungus", STEEL, inv(t(0.5F, 0, 0), s(2.5F)),
                    common(s(0.5F), ry(90),
                            p("models/machines/chungus.obj", "Body", "textures/models/machines/chungus.png"),
                            p("models/machines/chungus.obj", "Lever", "textures/models/machines/chungus.png"),
                            p("models/machines/chungus.obj", "Blades", "textures/models/machines/chungus.png"))),
            spec("machine_satlink", STEEL, inv(t(0, -5, 0), s(3.5F)),
                    common(s(0.5F), p("models/machines/satlink.obj", "Base", "textures/models/machines/satlink.png"),
                            ry(15), p("models/machines/satlink.obj", "Rotor", "textures/models/machines/satlink.png"),
                            t(0, 7.375F, 0), rz(-45), t(0, -7.375F, 0),
                            p("models/machines/satlink.obj", "Dish", "textures/models/machines/satlink.png"))),
            spec("machine_tracking_radar", STEEL, inv(t(0, -5, 0), s(2.25F)),
                    common(s(0.5F), ry(-90), p("models/machines/tracking_radar.obj", "Base", "textures/models/machines/tracking_radar.png"),
                            ry(15), p("models/machines/tracking_radar.obj", "Mount", "textures/models/machines/tracking_radar.png"),
                            t(0, 9.375F, 0), rx(45), t(0, -9.375F, 0),
                            p("models/machines/tracking_radar.obj", "Dish", "textures/models/machines/tracking_radar.png"))),
            spec("machine_battery_socket", STEEL, inv(t(0, -2, 0), s(5)),
                    common(p("models/machines/battery.obj", "Socket", "textures/models/machines/battery_socket.png"))),
            spec("machine_bat9000", STEEL, inv(t(0, -3, 0), s(2)),
                    common(all("models/machines/bat9000.obj", "textures/models/machines/bat9000.png"))),
            spec("machine_battery_redd", STEEL, inv(t(0, -3, 0), s(2.5F)),
                    common(ry(-90), s(0.5F),
                            p("models/machines/fensu2.obj", "Base", "textures/models/machines/fensu2.png"),
                            p("models/machines/fensu2.obj", "Wheel", "textures/models/machines/fensu2.png"),
                            p("models/machines/fensu2.obj", "Lights", "textures/models/machines/fensu2.png"))),
            spec("machine_drain", STEEL, inv(t(-1, -1, 0), s(5)),
                    common(ry(180), t(0.75F, 0, 0), all("models/machines/drain.obj", "textures/models/machines/drain.png"))),
            spec("rbmk_crane_console", STEEL, inv(t(0, -3, 0), s(3.5F)),
                    common(p("models/rbmk/crane_console.obj", "Console_Coonsole", "textures/models/machines/crane_console.png"),
                            p("models/rbmk/crane_console.obj", "Joystick", "textures/models/machines/crane_console.png"),
                            p("models/rbmk/crane_console.obj", "Meter1", "textures/models/machines/crane_console.png"),
                            p("models/rbmk/crane_console.obj", "Meter2", "textures/models/machines/crane_console.png"))),
            spec("bomb_multi", STEEL, inv(t(0, -1, 0), s(4)),
                    common(t(0.75F, 0, 0), s(3), t(0, 0.5F, 0), rx(180), ry(90),
                            all("models/bombgeneric.obj", "textures/models/bombgeneric.png"))),
            spec("machine_precass", STEEL, inv(t(0, -2.75F, 0), s(4.5F)),
                    common(ry(90), s(0.75F),
                            p("models/machines/assembly_machine.obj", "Base", "textures/models/machines/precass.png"),
                            p("models/machines/assembly_machine.obj", "Frame", "textures/models/machines/precass.png"),
                            p("models/machines/assembly_machine.obj", "Ring", "textures/models/machines/precass.png"),
                            p("models/machines/assembly_machine.obj", "Ring2", "textures/models/machines/precass.png"),
                            arms())),
            // ---- turrets ----
            spec("turret_chekhov", STEEL, inv(t(0, -3, 0), s(4)),
                    common(t(-0.75F, 0, 0), p(CHEKHOV, "Base", T_BASE), p(CHEKHOV, "Carriage", T_CARR),
                            p(CHEKHOV, "Body", "textures/models/turrets/chekhov.png"),
                            p(CHEKHOV, "Barrels", "textures/models/turrets/chekhov_barrels.png"))),
            spec("turret_friendly", STEEL, inv(t(0, -3, 0), s(4)),
                    common(t(-0.75F, 0, 0), p(CHEKHOV, "Base", "textures/models/turrets/base_friendly.png"),
                            p(CHEKHOV, "Carriage", "textures/models/turrets/carriage_friendly.png"),
                            p(CHEKHOV, "Body", "textures/models/turrets/chekhov.png"),
                            p(CHEKHOV, "Barrels", "textures/models/turrets/chekhov_barrels.png"))),
            spec("turret_jeremy", STEEL, inv(t(0, -2, 0), s(2.5F)),
                    common(t(-0.5F, 0, 0), p(CHEKHOV, "Base", T_BASE), p(CHEKHOV, "Carriage", T_CARR),
                            p("models/turrets/turret_jeremy.obj", "Gun", "textures/models/turrets/jeremy.png"))),
            spec("turret_tauon", STEEL, inv(t(0, -2, 0), s(5)),
                    common(p(CHEKHOV, "Base", T_BASE), p(CHEKHOV, "Carriage", T_CARR),
                            p("models/turrets/turret_tauon.obj", "Cannon", "textures/models/turrets/tauon.png"),
                            p("models/turrets/turret_tauon.obj", "Rotor", "textures/models/turrets/tauon.png"))),
            spec("turret_richard", STEEL, inv(t(0, -2, 0), s(5)),
                    common(p(CHEKHOV, "Base", T_BASE), p(CHEKHOV, "Carriage", T_CARR),
                            p("models/turrets/turret_richard.obj", "Launcher", "textures/models/turrets/richard.png"))),
            spec("turret_howard", STEEL, inv(t(0, -4.5F, 0), s(4)),
                    common(t(-0.75F, 0, 0), p(CHEKHOV, "Base", T_BASE),
                            p("models/turrets/turret_howard.obj", "Carriage", "textures/models/turrets/carriage_ciws.png"),
                            p("models/turrets/turret_howard.obj", "Body", "textures/models/turrets/howard.png"),
                            p("models/turrets/turret_howard.obj", "BarrelsTop", "textures/models/turrets/howard_barrels.png"),
                            p("models/turrets/turret_howard.obj", "BarrelsBottom", "textures/models/turrets/howard_barrels.png"))),
            spec("turret_howard_damaged", RUST, inv(t(0, -4.5F, 0), s(4)),
                    common(t(-0.75F, 0, 0), p(CHEKHOV, "Base", "textures/models/turrets/rusted/base.png"),
                            p("models/turrets/turret_howard.obj", "Carriage", "textures/models/turrets/rusted/carriage_ciws.png"),
                            p("models/turrets/turret_howard_damaged.obj", "Body", "textures/models/turrets/rusted/howard.png"),
                            p("models/turrets/turret_howard_damaged.obj", "BarrelsTop", "textures/models/turrets/rusted/howard_barrels.png"),
                            p("models/turrets/turret_howard_damaged.obj", "BarrelsBottom", "textures/models/turrets/rusted/howard_barrels.png"))),
            spec("turret_maxwell", STEEL, inv(t(-1, -3, 0), s(4)),
                    common(p(CHEKHOV, "Base", T_BASE),
                            p("models/turrets/turret_howard.obj", "Carriage", "textures/models/turrets/carriage_ciws.png"),
                            p("models/turrets/turret_microwave.obj", "Microwave", "textures/models/turrets/maxwell.png"))),
            spec("turret_fritz", STEEL, inv(t(0, -2, 0), s(4)),
                    common(p(CHEKHOV, "Base", T_BASE), p(CHEKHOV, "Carriage", T_CARR),
                            p("models/turrets/turret_fritz.obj", "Gun", "textures/models/turrets/fritz.png"))),
            spec("turret_sentry", STEEL, inv(t(0, -4, 0), s(7)),
                    common(ry(90),
                            p("models/turrets/turret_sentry.obj", "Base", "textures/models/turrets/sentry.png"),
                            p("models/turrets/turret_sentry.obj", "Pivot", "textures/models/turrets/sentry.png"),
                            p("models/turrets/turret_sentry.obj", "Body", "textures/models/turrets/sentry.png"),
                            p("models/turrets/turret_sentry.obj", "Drum", "textures/models/turrets/sentry.png"),
                            p("models/turrets/turret_sentry.obj", "BarrelL", "textures/models/turrets/sentry.png"),
                            p("models/turrets/turret_sentry.obj", "BarrelR", "textures/models/turrets/sentry.png"))),
            spec("turret_arty", STEEL, inv(t(-3, -4, 0), s(3.5F)),
                    common(ry(-90), s(0.5F),
                            p("models/turrets/turret_arty.obj", "Base", "textures/models/turrets/arty.png"),
                            p("models/turrets/turret_arty.obj", "Carriage", "textures/models/turrets/arty.png"),
                            t(0, 3, 0), rx(45), t(0, -3, 0),
                            p("models/turrets/turret_arty.obj", "Cannon", "textures/models/turrets/arty.png"),
                            p("models/turrets/turret_arty.obj", "Barrel", "textures/models/turrets/arty.png"))),
            spec("turret_himars", STEEL, inv(t(0, -2, 0), s(3.5F)),
                    common(ry(-90), s(0.5F),
                            p("models/turrets/turret_arty.obj", "Base", "textures/models/turrets/arty.png"),
                            p("models/turrets/turret_himars.obj", "Carriage", "textures/models/turrets/himars.png"),
                            p("models/turrets/turret_himars.obj", "Launcher", "textures/models/turrets/himars.png"),
                            p("models/turrets/turret_himars.obj", "Crane", "textures/models/turrets/himars.png"),
                            p("models/turrets/turret_himars.obj", "TubeStandard", "textures/models/projectiles/himars_standard.png"))),
            // ---- nukes ----
            spec("nuke_gadget", "hbm:block/the_gadget", inv(t(0, -3, 0), s(5)),
                    common(ry(-90),
                            p("models/bombs/gadget.obj", "Body", "textures/models/bombs/gadget.png"),
                            p("models/bombs/gadget.obj", "Wires", "textures/models/bombs/gadget.png"))),
            spec("nuke_boy", "hbm:block/lil_boy", inv(s(5)),
                    common(t(-1, 0, 0), all("models/lilboy1.obj", "textures/models/lilboy.png"))),
            spec("nuke_custom", "hbm:block/custom", inv(s(5)),
                    common(t(-1, 0, 0), all("models/lilboy1.obj", "textures/models/customnuke.png"))),
            spec("nuke_fstbmb", "hbm:block/nuke_fstbmb", inv(s(2.25F)),
                    common(t(1, 0, 0), ry(90),
                            p("models/bombs/fstbmb.obj", "Body", "textures/models/bombs/fstbmb.png"),
                            p("models/bombs/fstbmb.obj", "Balefire", "textures/models/bombs/fstbmb.png"))),
            spec("nuke_man", "hbm:block/fat_man", inv(t(0, -2, 0), s(5)),
                    common(ry(180), t(-0.75F, 0, 0), all("models/bombs/fat_man.obj", "textures/models/fatman.png"))),
            spec("nuke_mike", "hbm:block/ivy_mike", inv(t(0, -5, 0), s(2.25F)),
                    common(all("models/bombs/ivymike.obj", "textures/models/bombs/ivymike.png"))),
            spec("nuke_fleija", "hbm:block/fleija", inv(s(6.8F)),
                    common(t(0.125F, 0, 0), ry(90), all("models/bombs/fleija.obj", "textures/models/bombs/fleija.png"))),
            spec("nuke_tsar", "hbm:block/tsar_bomba", inv(s(2.25F)),
                    common(t(1.5F, 0, 0), all("models/bombs/tsar.obj", "textures/models/bombs/tsar.png"))),
            spec("nuke_prototype", "hbm:block/prototype", inv(t(0, 0.125F, 0), s(3)),
                    common(ry(90), t(0, 0.125F, 0), all("models/bombs/prototype.obj", "textures/models/bombs/prototype.png"))),
            spec("nuke_solinium", "hbm:block/nuke_solinium", inv(t(0, -0.125F, 0), s(5)),
                    common(ry(90), t(0, -0.125F, 0), all("models/bombs/ufp.obj", "textures/models/bombs/ufp.png"))),
            spec("nuke_n2", "hbm:block/nuke_n2", inv(t(0, -5, 0), s(2.25F)),
                    common(all("models/bombs/n2.obj", "textures/models/bombs/n2.png"))));

    private static final Map<String, Spec> BY_ID = new LinkedHashMap<>();

    static {
        for (Spec spec : SPECS) BY_ID.put(spec.id(), spec);
    }

    /** The spec for one registry path, or {@code null} when the item has no item renderer. */
    public static Spec forId(String id) { return BY_ID.get(id); }

    private Render2ItemSpecs() { }
}
