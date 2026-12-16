package com.hbm.port.client.gui;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.client.gui.FluidGaugeSpecs.Gauge;
import com.hbm.port.client.gui.FluidGaugeSpecs.Orientation;
import com.hbm.port.machine.assembly.AssemblyEntity;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.assemblyfactory.AssemblyFactoryEntity;
import com.hbm.port.machine.chemical.ChemicalPlantEntity;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.machine.cyclotron.PurexEntity;
import com.hbm.port.machine.electrolyser.ElectrolyserEntity;
import com.hbm.port.machine.fusion.FusionPlasmaForgeEntity;
import com.hbm.port.machine.fusion.FusionTorusEntity;
import com.hbm.port.machine.industrial.HydrotreaterEntity;
import com.hbm.port.machine.pwr.PwrControllerEntity;
import com.hbm.port.machine.turbinereformer.LargeTurbineEntity;
import com.hbm.port.machine.turbinereformer.ReformerEntity;
import com.hbm.port.machine.turret.TurretFritzEntity;
import com.hbm.port.machine.turret.TurretMenu;
import com.hbm.port.machine.turret.Turret2Registration;
import com.hbm.port.machine.welder.ArcWelderEntity;
import com.hbm.port.missile.LaunchPadEntity;
import com.hbm.port.missile.assembly.CompactLauncherEntity;
import com.hbm.port.missile.assembly.LaunchTableEntity;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the clientgui2 slice: the per-screen gauge geometry converted from tinted
 * colour fills to the fluid atlas ({@link FluidGaugeSpecs}), the atlas tile math for the new
 * orientations and capacities, the sprite/needle conversions where the originals do not use the
 * atlas, the Fritz turret tank sync, fluid tile assets and server-safe loading. Live rendering
 * cannot run on the dedicated server, so screens are pinned through their class bytes.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClientGui2GameTests {
    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    @GameTest(template = "empty", batch = "clientgui2")
    public static void gaugeSpecsMatchOriginalGeometry(GameTestHelper helper) {
        List<Gauge> all = FluidGaugeSpecs.gauges();
        if (all.size() != 131) { helper.fail("Expected 131 clientgui2 gauges, found " + all.size()); return; }
        long horizontal = all.stream().filter(g -> g.orientation() == Orientation.HORIZONTAL).count();
        if (horizontal != 14) { helper.fail("Expected 14 horizontal gauges, found " + horizontal); return; }
        Orientation v = Orientation.VERTICAL;
        Orientation h = Orientation.HORIZONTAL;
        if (!has(all, "AssemblyScreen", 8, 99, 52, 16, h, AssemblyEntity.TANK_CAPACITY)
                || !has(all, "AssemblyScreen", 80, 99, 52, 16, h, AssemblyEntity.TANK_CAPACITY)
                || !has(all, "CyclotronScreen", 11, 81, 34, 7, h, -1)
                || !has(all, "CyclotronScreen", 11, 90, 34, 7, h, -1)
                || !has(all, "CyclotronScreen", 107, 81, 34, 16, h, -1)
                || !has(all, "AssemblyFactoryScreen", 105, 20, 5, 32, v, AssemblyFactoryEntity.TANK_CAPACITY)
                || !has(all, "AssemblyFactoryScreen", 214, 76, 5, 32, v, AssemblyFactoryEntity.TANK_CAPACITY)
                || !has(all, "AssemblyFactoryScreen", 105, 54, 5, 16, v, AssemblyFactoryEntity.TANK_CAPACITY)
                || !has(all, "AssemblyFactoryScreen", 232, 149, 7, 52, v, AssemblyFactoryEntity.TANK_CAPACITY)
                || !has(all, "AssemblyFactoryScreen", 241, 149, 7, 52, v, AssemblyFactoryEntity.TANK_CAPACITY)
                || !has(all, "ChemicalPlantScreen", 44, 18, 16, 34, v, ChemicalPlantEntity.TANK_CAPACITY)
                || !has(all, "ChemicalPlantScreen", 116, 18, 16, 34, v, ChemicalPlantEntity.TANK_CAPACITY)
                || !has(all, "PurexScreen", 116, 36, 16, 52, v, PurexEntity.TANK_CAPACITY)
                || !has(all, "ElectrolyserScreen", 116, 18, 16, 52, v, ElectrolyserEntity.TANK_CAPACITY)
                || !has(all, "TurbofanScreen", 35, 17, 34, 52, v, -1)
                || !has(all, "MiningLaserScreen", 35, 72, 7, 52, v, -1)
                || !has(all, "RefineryScreen", 12, 18, 16, 70, v, -1)
                || !has(all, "RefineryScreen", 118, 36, 16, 52, v, -1)
                || !has(all, "FrackingTowerScreen", 54, 45, 6, 32, v, -1)
                || !has(all, "HydrotreaterScreen", 35, 18, 16, 52, v, HydrotreaterEntity.INPUT_CAPACITY)
                || !has(all, "HydrotreaterScreen", 143, 18, 16, 52, v, HydrotreaterEntity.OUTPUT_CAPACITY)
                || !has(all, "ReformerScreen", 35, 18, 16, 52, v, ReformerEntity.INPUT_CAPACITY)
                || !has(all, "ReformerScreen", 143, 18, 16, 52, v, ReformerEntity.OUTPUT_CAPACITY)
                || !has(all, "LargeTurbineScreen", 62, 17, 16, 52, v, LargeTurbineEntity.INPUT_CAPACITY)
                || !has(all, "LargeTurbineScreen", 134, 17, 16, 52, v, LargeTurbineEntity.OUTPUT_CAPACITY)
                || !has(all, "FusionPlasmaForgeScreen", 80, 18, 16, 52, v, FusionPlasmaForgeEntity.TANK_CAPACITY)
                || !has(all, "FusionTorusScreen", 188, 46, 16, 52, v, FusionTorusEntity.COOLANT_CAPACITY)
                || !has(all, "GasCentScreen", 154, 16, 6, 52, v, -1)
                || !has(all, "PwrScreen", 26, 5, 16, 52, v, PwrControllerEntity.TANK_CAPACITY)
                || !has(all, "RbmkHeaterScreen", 68, 24, 14, 58, v, -1)
                || !has(all, "RbmkHeaterScreen", 126, 24, 14, 58, v, -1)
                || !has(all, "ArcWelderScreen", 35, 63, 34, 16, h, ArcWelderEntity.TANK_CAPACITY)
                || !has(all, "ZirnoxScreen", 154, 74, 52, 16, h, -1)
                || !has(all, "RotaryFurnaceScreen", 8, 36, 52, 16, h, -1)
                || !has(all, "RotaryFurnaceScreen", 152, 18, 16, 52, v, -1)
                || !has(all, "BarrelScreen", 71, 17, 34, 52, v, -1)
                || !has(all, "BatteryTankScreen", 71, 17, 34, 52, v, -1)
                || !has(all, "MachineFluidTankScreen", 71, 17, 34, 52, v, -1)
                || !has(all, "BigAssTankScreen", 71, 17, 34, 52, v, -1)
                || !has(all, "DfcScreen", 26, 17, 16, 52, v, 128_000)
                || !has(all, "DfcScreen", 8, 17, 16, 52, v, 64_000)
                || !has(all, "machines3.MachineScreen", 8, 63, 52, 16, h, -1)
                || !has(all, "machines3.MachineScreen", 82, 65, 16, 24, v, -1)
                || !has(all, "VacuumScreen", 134, 18, 16, 52, v, -1)
                || !has(all, "machines7.MachineScreen", 80, 54, 52, 16, h, -1)
                || !has(all, "UtilityScreen", 112, 22, 16, 52, v, 64_000)
                || !has(all, "UtilityScreen", 44, 17, 16, 52, v, 16_000)
                || !has(all, "WatzScreen", 155, 26, 4, 43, v, -1)
                || !has(all, "PAScreen", 89, 36, 16, 52, v, 4_000)
                || !has(all, "PAScreen", 152, 36, 16, 52, v, 4_000)
                || !has(all, "SoyuzScreen", 170, 44, 16, 52, v, 128_000)
                || !has(all, "SoyuzScreen", 125, 26, 16, 52, v, 64_000)
                || !has(all, "LaunchPadScreen", 143, 36, 16, 52, v, LaunchPadEntity.TANK_CAPACITY)
                || !has(all, "CompactLauncherScreen", 134, 36, 16, 34, v, CompactLauncherEntity.TANK_CAPACITY)
                || !has(all, "LaunchTableScreen", 116, 36, 16, 34, v, LaunchTableEntity.TANK_CAPACITY)
                || !has(all, "TurretScreen", 134, 63, 7, 52, v, TurretFritzEntity.TANK_CAPACITY)) {
            helper.fail("A clientgui2 gauge spec does not match the original geometry"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui2")
    public static void gaugeSpecsCoverEveryConvertedScreen(GameTestHelper helper) {
        Set<String> expected = Set.of(
                "AssemblyScreen", "AssemblyFactoryScreen", "ChemicalPlantScreen", "CyclotronScreen", "PurexScreen",
                "DieselScreen", "CombustionEngineScreen", "FlareScreen", "ExcavatorScreen", "CrystallizerScreen",
                "CombinationOvenScreen", "ElectrolyserScreen", "CompressorScreen", "TurbofanScreen", "MiningLaserScreen",
                "LiquefactorScreen", "SolidifierScreen", "PumpjackScreen", "RefineryScreen", "FrackingTowerScreen",
                "HydrotreaterScreen", "ReformerScreen", "LargeTurbineScreen", "MixerScreen", "FusionBreederScreen",
                "FusionPlasmaForgeScreen", "FusionTorusScreen", "GasCentScreen", "IcfPressScreen", "PwrScreen",
                "RbmkHeaterScreen", "ArcWelderScreen", "SolderingStationScreen", "ZirnoxScreen", "RotaryFurnaceScreen",
                "BarrelScreen", "BatteryTankScreen", "MachineFluidTankScreen", "BigAssTankScreen", "DfcScreen",
                "machines3.MachineScreen", "VacuumScreen", "machines7.MachineScreen", "UtilityScreen", "WatzScreen",
                "PAScreen", "SoyuzScreen", "LaunchPadScreen", "CompactLauncherScreen", "LaunchTableScreen", "TurretScreen");
        Set<String> actual = new HashSet<>();
        for (Gauge g : FluidGaugeSpecs.gauges()) {
            actual.add(g.screen());
            if (g.x() < 0 || g.y() < 0 || g.width() <= 0 || g.height() <= 0 || (g.capacity() != -1 && g.capacity() <= 0)) {
                helper.fail("Invalid gauge spec " + g); return;
            }
        }
        if (!actual.equals(expected)) {
            helper.fail("Gauge screen ids differ: expected " + expected.size() + ", found " + actual); return;
        }
        // Screens whose originals use texture strips, smooth needles or molten material
        // columns instead of FluidTank.renderTank must not appear as atlas gauges.
        for (String skipped : List.of("RbmkBoilerScreen", "RbmkOutgasserScreen", "SilexScreen", "BlastFurnaceScreen",
                "FusionKlystronScreen", "CrucibleScreen", "ArcFurnaceScreen")) {
            if (!FluidGaugeSpecs.forScreen(skipped).isEmpty()) {
                helper.fail(skipped + " must not have an atlas gauge spec"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui2")
    public static void fluidAtlasMathForNewOrientationsAndCapacities(GameTestHelper helper) {
        List<FluidAtlas.Tile> cyclotron = FluidAtlas.horizontalTiles(34, 7, FluidAtlas.fillPixels(50, 100, 34));
        // 17 of 34 px: one full tile column (U unmirrored at 0) plus a 1 px mirrored remainder.
        if (FluidAtlas.fillPixels(50, 100, 34) != 17 || cyclotron.size() != 2
                || cyclotron.get(0).dstX() != 0 || cyclotron.get(0).srcU() != 0 || cyclotron.get(0).width() != 16
                || cyclotron.get(0).height() != 7
                || cyclotron.get(1).dstX() != 16 || cyclotron.get(1).srcU() != 15 || cyclotron.get(1).width() != 1) {
            helper.fail("Cyclotron horizontal tile math changed: " + cyclotron); return;
        }
        List<FluidAtlas.Tile> watz = FluidAtlas.verticalTiles(4, 43, 43);
        if (watz.size() != 3 || watz.get(0).dstY() != 27 || watz.get(0).srcV() != 0
                || watz.get(1).dstY() != 11 || watz.get(2).dstY() != 0 || watz.get(2).srcV() != 5
                || watz.get(2).height() != 11) {
            helper.fail("Watz vertical tile math changed: " + watz); return;
        }
        List<FluidAtlas.Tile> assembly = FluidAtlas.horizontalTiles(52, 16, 52);
        if (assembly.size() != 4 || assembly.get(3).dstX() != 48 || assembly.get(3).srcU() != 12) {
            helper.fail("Assembly horizontal tile math changed: " + assembly); return;
        }
        if (FluidAtlas.fillPixels(1_000_000_000L, 1_000_000_000L, 52) != 52
                || FluidAtlas.fillPixels(50, 0, 52) != 0
                || FluidAtlas.fillPixels(-5, 100, 52) != 0
                || FluidAtlas.fillPixels(250, 100, 52) != 52
                || FluidAtlas.fillPixels(2_500_000L, 2_500_000L, 7) != 7
                || !FluidAtlas.isGas(HbmFluids.UF6) || !FluidAtlas.isGas(HbmFluids.STEAM)
                || !FluidAtlas.isPlasma(HbmFluids.PLASMA_DT) || FluidAtlas.isGas(HbmFluids.WATER)) {
            helper.fail("Fluid fill pixels or gas/plasma classification changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui2")
    public static void convertedScreensReferenceFluidGuiRenderer(GameTestHelper helper) throws IOException {
        String[] screens = {
                "/com/hbm/port/machine/assembly/AssemblyScreen.class",
                "/com/hbm/port/machine/assemblyfactory/AssemblyFactoryScreen.class",
                "/com/hbm/port/machine/chemical/ChemicalPlantScreen.class",
                "/com/hbm/port/machine/cyclotron/CyclotronScreen.class",
                "/com/hbm/port/machine/cyclotron/PurexScreen.class",
                "/com/hbm/port/machine/diesel/DieselScreen.class",
                "/com/hbm/port/machine/powergen/CombustionEngineScreen.class",
                "/com/hbm/port/machine/flare/FlareScreen.class",
                "/com/hbm/port/machine/excavator/ExcavatorScreen.class",
                "/com/hbm/port/machine/oreproc/CrystallizerScreen.class",
                "/com/hbm/port/machine/utilmachines/CombinationOvenScreen.class",
                "/com/hbm/port/machine/electrolyser/ElectrolyserScreen.class",
                "/com/hbm/port/machine/fluidutil/CompressorScreen.class",
                "/com/hbm/port/machine/powergen/TurbofanScreen.class",
                "/com/hbm/port/machine/mininglaser/MiningLaserScreen.class",
                "/com/hbm/port/machine/oil/LiquefactorScreen.class",
                "/com/hbm/port/machine/oil/SolidifierScreen.class",
                "/com/hbm/port/machine/oil/PumpjackScreen.class",
                "/com/hbm/port/machine/oil/RefineryScreen.class",
                "/com/hbm/port/machine/utilmachines/FrackingTowerScreen.class",
                "/com/hbm/port/machine/industrial/HydrotreaterScreen.class",
                "/com/hbm/port/machine/turbinereformer/ReformerScreen.class",
                "/com/hbm/port/machine/turbinereformer/LargeTurbineScreen.class",
                "/com/hbm/port/machine/mixer/MixerScreen.class",
                "/com/hbm/port/machine/fusion/FusionBreederScreen.class",
                "/com/hbm/port/machine/fusion/FusionPlasmaForgeScreen.class",
                "/com/hbm/port/machine/fusion/FusionTorusScreen.class",
                "/com/hbm/port/machine/gascent/GasCentScreen.class",
                "/com/hbm/port/machine/autosawicf/IcfPressScreen.class",
                "/com/hbm/port/machine/pwr/PwrScreen.class",
                "/com/hbm/port/machine/rbmk/RbmkHeaterScreen.class",
                "/com/hbm/port/machine/welder/ArcWelderScreen.class",
                "/com/hbm/port/machine/workshop/SolderingStationScreen.class",
                "/com/hbm/port/machine/zirnox/ZirnoxScreen.class",
                "/com/hbm/port/machine/workshop/RotaryFurnaceScreen.class",
                "/com/hbm/port/machine/storage/BarrelScreen.class",
                "/com/hbm/port/machine/battery/BatteryTankScreen.class",
                "/com/hbm/port/machine/storage/MachineFluidTankScreen.class",
                "/com/hbm/port/machine/deuterium/BigAssTankScreen.class",
                "/com/hbm/port/block/dfc/DfcScreen.class",
                "/com/hbm/port/block/machines3/MachineScreen.class",
                "/com/hbm/port/block/machines5/VacuumScreen.class",
                "/com/hbm/port/block/machines7/MachineScreen.class",
                "/com/hbm/port/block/utility/UtilityScreen.class",
                "/com/hbm/port/block/watz/WatzScreen.class",
                "/com/hbm/port/block/pa/PAScreen.class",
                "/com/hbm/port/block/soyuz/SoyuzScreen.class",
                "/com/hbm/port/missile/LaunchPadScreen.class",
                "/com/hbm/port/missile/assembly/CompactLauncherScreen.class",
                "/com/hbm/port/missile/assembly/LaunchTableScreen.class",
                "/com/hbm/port/machine/turret/TurretScreen.class",
                "/com/hbm/port/machine/orbusprecass/PrecAssScreen.class"};
        for (String screen : screens) {
            if (!classBytesContain(screen, "com/hbm/port/client/gui/FluidGuiRenderer")) {
                helper.fail(screen + " does not reference FluidGuiRenderer"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui2")
    public static void spriteNeedleAndPanelScreensPinned(GameTestHelper helper) throws IOException {
        // Originals that draw their own texture strips: no fluid-colour fill may remain.
        for (String screen : List.of(
                "/com/hbm/port/machine/rbmk/RbmkBoilerScreen.class",
                "/com/hbm/port/machine/rbmk/RbmkOutgasserScreen.class",
                "/com/hbm/port/machine/silex/SilexScreen.class",
                "/com/hbm/port/machine/fusion/FusionKlystronScreen.class")) {
            if (classBytesContain(screen, "getColor")) {
                helper.fail(screen + " still references a fluid colour fill"); return;
            }
        }
        // Smooth-gauge needles and real info panels.
        if (!classBytesContain("/com/hbm/port/machine/BlastFurnaceScreen.class", "drawNeedle")
                || !classBytesContain("/com/hbm/port/machine/fusion/FusionKlystronScreen.class", "drawNeedle")
                || !classBytesContain("/com/hbm/port/machine/gascent/GasCentScreen.class", "GuiInfoPanels")
                || !classBytesContain("/com/hbm/port/machine/zirnox/ZirnoxScreen.class", "GuiInfoPanels")
                || !classBytesContain("/com/hbm/port/missile/assembly/CompactLauncherScreen.class", "GuiInfoPanels")
                || !classBytesContain("/com/hbm/port/missile/assembly/LaunchTableScreen.class", "GuiInfoPanels")
                || !classBytesContain("/com/hbm/port/machine/reactorlegacy/BreedingReactorScreen.class", "GuiInfoPanels")) {
            helper.fail("A needle or info-panel conversion is missing"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui2")
    public static void turretFritzTankSyncsToMenuData(GameTestHelper helper) {
        helper.setBlock(POS, Turret2Registration.TURRET_FRITZ.get());
        BlockEntity entity = helper.getBlockEntity(POS);
        if (!(entity instanceof TurretFritzEntity fritz)) {
            helper.fail("Fritz turret block entity was not created"); return;
        }
        fritz.tank.setTankType(HbmFluids.BALEFIRE);
        fritz.tank.setFill(7_000);
        ContainerData data = fritz.containerData();
        if (data.getCount() != 14 || TurretMenu.DATA_COUNT != 14
                || data.get(11) != 7_000 || data.get(12) != HbmFluids.BALEFIRE.getId()) {
            helper.fail("Fritz tank sync changed: count=" + data.getCount() + " fill=" + data.get(11)
                    + " type=" + data.get(12)); return;
        }
        helper.setBlock(POS, Turret2Registration.TURRET_ARTY.get());
        BlockEntity other = helper.getBlockEntity(POS);
        if (other == null || other.getClass().getSimpleName().contains("Fritz")
                || other.getType() == fritz.getType()) {
            helper.fail("Replacement turret was not created"); return;
        }
        // Non-Fritz turrets report an empty tank through the same slots.
        ContainerData otherData = null;
        try {
            otherData = (ContainerData) other.getClass().getMethod("containerData").invoke(other);
        } catch (ReflectiveOperationException e) {
            helper.fail("Cannot read replacement turret data: " + e); return;
        }
        if (otherData.get(11) != 0 || otherData.get(12) != 0) {
            helper.fail("Non-Fritz turret must report an empty tank"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui2")
    public static void fluidTilesExistForConvertedScreens(GameTestHelper helper) {
        HbmFluid[] fluids = {HbmFluids.UF6, HbmFluids.PUF6, HbmFluids.PERFLUOROMETHYL, HbmFluids.PERFLUOROMETHYL_COLD,
                HbmFluids.WATZ, HbmFluids.COOLANT, HbmFluids.COOLANT_HOT, HbmFluids.GASOLINE_LEADED, HbmFluids.KEROSENE,
                HbmFluids.KEROSENE_REFORM, HbmFluids.OXYGEN, HbmFluids.PEROXIDE, HbmFluids.DIESEL, HbmFluids.BALEFIRE,
                HbmFluids.STEAM, HbmFluids.SPENTSTEAM, HbmFluids.HYDROGEN};
        for (HbmFluid fluid : fluids) {
            Path tile = ROOT.resolve("src/main/resources/assets/hbm").resolve(FluidAtlas.texture(fluid).getPath());
            if (!Files.isRegularFile(tile)) {
                helper.fail("Missing fluid tile for " + fluid.getName() + " at " + tile); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui2")
    public static void registryAndAtlasAreServerSafe(GameTestHelper helper) throws IOException {
        if (classBytesContain("/com/hbm/port/client/gui/FluidAtlas.class", "net/minecraft/client")
                || classBytesContain("/com/hbm/port/client/gui/FluidGaugeSpecs.class", "net/minecraft/client")) {
            helper.fail("FluidAtlas/FluidGaugeSpecs must not reference client classes"); return;
        }
        if (!classBytesContain("/com/hbm/port/client/gui/FluidGuiRenderer.class", "net/minecraft/client")) {
            helper.fail("FluidGuiRenderer sanity check failed (expected client references)"); return;
        }
        if (FluidGaugeSpecs.gauges().isEmpty()) {
            helper.fail("FluidGaugeSpecs did not load on the server"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientgui2")
    public static void recipeCountsUnchanged(GameTestHelper helper) {
        if (ChemicalPlantRecipes.all(helper.getLevel()).size() != 82) {
            helper.fail("Chemical plant recipe count changed from 82"); return;
        }
        if (AssemblyRecipes.all(helper.getLevel()).size() != 557) {
            helper.fail("Assembly recipe count changed from 557"); return;
        }
        helper.succeed();
    }

    private static boolean has(List<Gauge> all, String screen, int x, int y, int w, int h,
            Orientation orientation, long capacity) {
        for (Gauge g : all) {
            if (g.screen().equals(screen) && g.x() == x && g.y() == y && g.width() == w && g.height() == h
                    && g.orientation() == orientation && g.capacity() == capacity) return true;
        }
        return false;
    }

    private static boolean classBytesContain(String resource, String needle) throws IOException {
        try (InputStream stream = ClientGui2GameTests.class.getResourceAsStream(resource)) {
            if (stream == null) throw new IOException("Missing class resource " + resource);
            return new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1).contains(needle);
        }
    }
}
