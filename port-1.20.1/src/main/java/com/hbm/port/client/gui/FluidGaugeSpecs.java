package com.hbm.port.client.gui;

import com.hbm.port.machine.assembly.AssemblyEntity;
import com.hbm.port.machine.assemblyfactory.AssemblyFactoryEntity;
import com.hbm.port.machine.chemical.ChemicalPlantEntity;
import com.hbm.port.machine.cyclotron.PurexEntity;
import com.hbm.port.machine.electrolyser.ElectrolyserEntity;
import com.hbm.port.machine.fusion.FusionPlasmaForgeEntity;
import com.hbm.port.machine.fusion.FusionTorusEntity;
import com.hbm.port.machine.industrial.HydrotreaterEntity;
import com.hbm.port.machine.pwr.PwrControllerEntity;
import com.hbm.port.machine.turbinereformer.LargeTurbineEntity;
import com.hbm.port.machine.turbinereformer.ReformerEntity;
import com.hbm.port.machine.turret.TurretFritzEntity;
import com.hbm.port.machine.welder.ArcWelderEntity;
import com.hbm.port.missile.LaunchPadEntity;
import com.hbm.port.missile.assembly.CompactLauncherEntity;
import com.hbm.port.missile.assembly.LaunchTableEntity;
import java.util.ArrayList;
import java.util.List;

/**
 * Exact gauge geometry of every screen converted from tinted colour fills to the fluid atlas in
 * the clientgui2 pass. Coordinates are the gauge's top-left corner and size in original GUI
 * pixels, taken from the 1.7.10 {@code FluidTank.renderTank} calls (whose {@code y} argument is
 * the bottom edge, so {@code y = bottom - height}). {@code capacity} is the tank capacity in mB
 * where the screen uses a fixed entity constant, or {@code -1} where the capacity is synced per
 * tank through the menu. The clientgui1 screens (drone crate, ICF, chemfactory, orbus/precass,
 * pyro/coker, slopper/radiolysis, custom machine, gas turbine/heatex) are covered by
 * {@code ClientGui1GameTests} and are not repeated here.
 */
public final class FluidGaugeSpecs {
    public enum Orientation { VERTICAL, HORIZONTAL }

    /** One converted gauge: {@code screen} is the port screen's simple name (qualified where ambiguous). */
    public record Gauge(String screen, int x, int y, int width, int height, Orientation orientation, long capacity) { }

    private static final List<Gauge> GAUGES = build();

    private FluidGaugeSpecs() { }

    public static List<Gauge> gauges() {
        return GAUGES;
    }

    public static List<Gauge> forScreen(String screen) {
        List<Gauge> out = new ArrayList<>();
        for (Gauge gauge : GAUGES) if (gauge.screen().equals(screen)) out.add(gauge);
        return out;
    }

    private static void v(List<Gauge> g, String screen, int x, int y, int w, int h, long cap) {
        g.add(new Gauge(screen, x, y, w, h, Orientation.VERTICAL, cap));
    }

    private static void h(List<Gauge> g, String screen, int x, int y, int w, int h, long cap) {
        g.add(new Gauge(screen, x, y, w, h, Orientation.HORIZONTAL, cap));
    }

    private static List<Gauge> build() {
        List<Gauge> g = new ArrayList<>();
        // Assembly machine: horizontal, original bottom edge 115 -> top 99.
        h(g, "AssemblyScreen", 8, 99, 52, 16, AssemblyEntity.TANK_CAPACITY);
        h(g, "AssemblyScreen", 80, 99, 52, 16, AssemblyEntity.TANK_CAPACITY);
        // Assembly factory: 5 px module gauges, 7 px water/steam gauges.
        for (int m = 0; m < 4; m++) {
            v(g, "AssemblyFactoryScreen", 105 + (m % 2) * 109, 20 + (m / 2) * 56, 5, 32, AssemblyFactoryEntity.TANK_CAPACITY);
            v(g, "AssemblyFactoryScreen", 105 + (m % 2) * 109, 54 + (m / 2) * 56, 5, 16, AssemblyFactoryEntity.TANK_CAPACITY);
        }
        v(g, "AssemblyFactoryScreen", 232, 149, 7, 52, AssemblyFactoryEntity.TANK_CAPACITY);
        v(g, "AssemblyFactoryScreen", 241, 149, 7, 52, AssemblyFactoryEntity.TANK_CAPACITY);
        // Chemical plant: 16x34 at top 18 (bottom 52).
        for (int x : new int[]{8, 26, 44, 80, 98, 116})
            v(g, "ChemicalPlantScreen", x, 18, 16, 34, ChemicalPlantEntity.TANK_CAPACITY);
        // Cyclotron: horizontal, original bottoms 88/97/97 -> tops 81/90/81.
        h(g, "CyclotronScreen", 11, 81, 34, 7, -1);
        h(g, "CyclotronScreen", 11, 90, 34, 7, -1);
        h(g, "CyclotronScreen", 107, 81, 34, 16, -1);
        // PUREX: inputs bottom 70, output bottom 88.
        for (int x : new int[]{8, 26, 44}) v(g, "PurexScreen", x, 18, 16, 52, PurexEntity.TANK_CAPACITY);
        v(g, "PurexScreen", 116, 36, 16, 52, PurexEntity.TANK_CAPACITY);
        // Single vertical 16x52 gauges (top = original bottom 69/70 minus 52).
        v(g, "DieselScreen", 35, 17, 16, 52, -1);
        v(g, "CombustionEngineScreen", 35, 17, 16, 52, -1);
        v(g, "FlareScreen", 35, 17, 16, 52, -1);
        v(g, "ExcavatorScreen", 202, 18, 16, 52, -1);
        v(g, "CrystallizerScreen", 35, 18, 16, 52, -1);
        v(g, "CombinationOvenScreen", 118, 18, 16, 52, -1);
        for (int x : new int[]{42, 96, 116}) v(g, "ElectrolyserScreen", x, 18, 16, 52, ElectrolyserEntity.TANK_CAPACITY);
        for (int x : new int[]{17, 107}) v(g, "CompressorScreen", x, 18, 16, 52, -1);
        // Turbofan fuel gauge is 34 px wide.
        v(g, "TurbofanScreen", 35, 17, 34, 52, -1);
        // Mining laser: 7 px wide, bottom 124.
        v(g, "MiningLaserScreen", 35, 72, 7, 52, -1);
        // Oil family.
        v(g, "LiquefactorScreen", 71, 36, 16, 52, -1);
        v(g, "SolidifierScreen", 35, 36, 16, 52, -1);
        v(g, "PumpjackScreen", 76, 22, 16, 52, -1);
        v(g, "PumpjackScreen", 112, 22, 16, 52, -1);
        v(g, "RefineryScreen", 12, 18, 16, 70, -1);
        for (int x : new int[]{64, 82, 100, 118}) v(g, "RefineryScreen", x, 36, 16, 52, -1);
        v(g, "FrackingTowerScreen", 76, 22, 16, 52, -1);
        v(g, "FrackingTowerScreen", 112, 22, 16, 52, -1);
        v(g, "FrackingTowerScreen", 54, 45, 6, 32, -1);
        // Hydrotreater: 64k/64k inputs, 24k/24k outputs.
        v(g, "HydrotreaterScreen", 35, 18, 16, 52, HydrotreaterEntity.INPUT_CAPACITY);
        v(g, "HydrotreaterScreen", 53, 18, 16, 52, HydrotreaterEntity.HYDROGEN_CAPACITY);
        v(g, "HydrotreaterScreen", 125, 18, 16, 52, HydrotreaterEntity.OUTPUT_CAPACITY);
        v(g, "HydrotreaterScreen", 143, 18, 16, 52, HydrotreaterEntity.OUTPUT_CAPACITY);
        // Catalytic reformer: 64k input, three 24k products.
        v(g, "ReformerScreen", 35, 18, 16, 52, ReformerEntity.INPUT_CAPACITY);
        for (int x : new int[]{107, 125, 143}) v(g, "ReformerScreen", x, 18, 16, 52, ReformerEntity.OUTPUT_CAPACITY);
        // Large turbine: 512k steam in, 10,240k spent steam out.
        v(g, "LargeTurbineScreen", 62, 17, 16, 52, LargeTurbineEntity.INPUT_CAPACITY);
        v(g, "LargeTurbineScreen", 134, 17, 16, 52, LargeTurbineEntity.OUTPUT_CAPACITY);
        // Mixer: two 7 px inputs, one 16 px output.
        v(g, "MixerScreen", 52, 18, 7, 52, -1);
        v(g, "MixerScreen", 61, 18, 7, 52, -1);
        v(g, "MixerScreen", 126, 18, 16, 52, -1);
        // Fusion machines.
        v(g, "FusionBreederScreen", 26, 18, 16, 52, -1);
        v(g, "FusionBreederScreen", 134, 18, 16, 52, -1);
        v(g, "FusionPlasmaForgeScreen", 80, 18, 16, 52, FusionPlasmaForgeEntity.TANK_CAPACITY);
        for (int x : new int[]{44, 62, 80, 152}) v(g, "FusionTorusScreen", x, 18, 16, 52, -1);
        for (int x : new int[]{188, 206}) v(g, "FusionTorusScreen", x, 46, 16, 52, FusionTorusEntity.COOLANT_CAPACITY);
        // Gas centrifuge pseudo columns (drawn with the real UF6/PUF6 tank fluid).
        for (int x : new int[]{16, 32, 138, 154}) v(g, "GasCentScreen", x, 16, 6, 52, -1);
        // ICF press deuterium/tritium.
        v(g, "IcfPressScreen", 44, 18, 16, 52, -1);
        v(g, "IcfPressScreen", 152, 18, 16, 52, -1);
        // PWR coolant tanks at the top edge (bottom 57).
        v(g, "PwrScreen", 8, 5, 16, 52, PwrControllerEntity.TANK_CAPACITY);
        v(g, "PwrScreen", 26, 5, 16, 52, PwrControllerEntity.TANK_CAPACITY);
        // RBMK heater: original renderTank width 14 (info box 16), bottom 82.
        v(g, "RbmkHeaterScreen", 68, 24, 14, 58, -1);
        v(g, "RbmkHeaterScreen", 126, 24, 14, 58, -1);
        // Horizontal orientation-1 gauges.
        h(g, "ArcWelderScreen", 35, 63, 34, 16, ArcWelderEntity.TANK_CAPACITY);
        h(g, "SolderingStationScreen", 35, 63, 34, 16, -1);
        h(g, "ZirnoxScreen", 154, 56, 52, 16, -1);
        h(g, "ZirnoxScreen", 154, 74, 52, 16, -1);
        // Rotary furnace: horizontal input (bottom 52) + two vertical steam tanks.
        h(g, "RotaryFurnaceScreen", 8, 36, 52, 16, -1);
        v(g, "RotaryFurnaceScreen", 134, 18, 16, 52, -1);
        v(g, "RotaryFurnaceScreen", 152, 18, 16, 52, -1);
        // Barrel family: 34x52 at (71, 17).
        for (String s : new String[]{"BarrelScreen", "BatteryTankScreen", "MachineFluidTankScreen", "BigAssTankScreen"})
            v(g, s, 71, 17, 34, 52, -1);
        // Digamma core family (DfcScreen roles): core/injector 128,000, receiver/emitter 64,000.
        v(g, "DfcScreen", 26, 17, 16, 52, 128_000);
        v(g, "DfcScreen", 134, 17, 16, 52, 128_000);
        v(g, "DfcScreen", 44, 17, 16, 52, 128_000);
        v(g, "DfcScreen", 116, 17, 16, 52, 128_000);
        v(g, "DfcScreen", 8, 17, 16, 52, 64_000);
        // Rock mill (horizontal) and strand caster tanks (vertical).
        h(g, "machines3.MachineScreen", 8, 63, 52, 16, -1);
        h(g, "machines3.MachineScreen", 80, 63, 52, 16, -1);
        v(g, "machines3.MachineScreen", 82, 14, 16, 24, -1);
        v(g, "machines3.MachineScreen", 82, 65, 16, 24, -1);
        // Vacuum distill tanks.
        for (int x : new int[]{44, 80, 98, 116, 134}) v(g, "VacuumScreen", x, 18, 16, 52, -1);
        // Supercomputer tanks (horizontal, bottom 70).
        h(g, "machines7.MachineScreen", 8, 54, 52, 16, -1);
        h(g, "machines7.MachineScreen", 80, 54, 52, 16, -1);
        // Derrick oil/gas (64,000 each) and oil burner fuel (16,000).
        v(g, "UtilityScreen", 76, 22, 16, 52, 64_000);
        v(g, "UtilityScreen", 112, 22, 16, 52, 64_000);
        v(g, "UtilityScreen", 44, 17, 16, 52, 16_000);
        // Watz coolant columns: 4 px wide, height 43, bottom 69.
        for (int x : new int[]{143, 149, 155}) v(g, "WatzScreen", x, 26, 4, 43, -1);
        // Particle accelerator coolant tanks per kind (RFC 89/107, quad 116/134, others 134/152), 4,000 mB.
        for (int x : new int[]{89, 107, 116, 134, 152}) v(g, "PAScreen", x, 36, 16, 52, 4_000);
        // Soyuz/Lambda pads: soyuz+legacy tanks at (152/170, top 44), lambda at (107/125, top 26).
        v(g, "SoyuzScreen", 152, 44, 16, 52, 128_000);
        v(g, "SoyuzScreen", 170, 44, 16, 52, 128_000);
        v(g, "SoyuzScreen", 107, 26, 16, 52, 64_000);
        v(g, "SoyuzScreen", 125, 26, 16, 52, 64_000);
        // Large launch pad (texture-less port screen, original bottom 88).
        v(g, "LaunchPadScreen", 125, 36, 16, 52, LaunchPadEntity.TANK_CAPACITY);
        v(g, "LaunchPadScreen", 143, 36, 16, 52, LaunchPadEntity.TANK_CAPACITY);
        // Compact launcher / launch table: full 16 px width (no 1 px inset).
        v(g, "CompactLauncherScreen", 116, 36, 16, 34, CompactLauncherEntity.TANK_CAPACITY);
        v(g, "CompactLauncherScreen", 134, 36, 16, 34, CompactLauncherEntity.TANK_CAPACITY);
        v(g, "LaunchTableScreen", 116, 36, 16, 34, LaunchTableEntity.TANK_CAPACITY);
        v(g, "LaunchTableScreen", 134, 36, 16, 34, LaunchTableEntity.TANK_CAPACITY);
        // Fritz turret diesel tank (original GUITurretFritz: bottom 115, 7x52).
        v(g, "TurretScreen", 134, 63, 7, 52, TurretFritzEntity.TANK_CAPACITY);
        return List.copyOf(g);
    }
}
