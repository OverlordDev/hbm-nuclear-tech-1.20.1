package com.hbm.port.machine.solar;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the solar tower boiler and heliostat mirror.
 *
 * <p>The template is a 16 x 12 x 16 all-air structure so the boiler can be placed at y 4 with its
 * 3 x 3 x 3 shell while a field of 13 mirrors sits on the y 1 layer below it. At solar noon each
 * mirror contributes {@code 15 - 0 - 11 = 4} heat, so thirteen mirrors add 52 heat and one 50 TU
 * operation converts exactly one millibucket of water into 100 mB of steam in a single tick, which
 * is the original rate. Daylight is simulated with {@code setDayTime(6000)} plus
 * {@code updateSkyBrightness()}, the same world/time APIs the mirror reads.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SolarGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos CORE = new BlockPos(4, 4, 4);

    @GameTest(template = "solar_layout")
    public static void blocksHaveOriginalProperties(GameTestHelper helper) {
        BlockState boiler = SolarRegistration.MACHINE_SOLAR_BOILER.get().defaultBlockState();
        BlockState part = SolarRegistration.MACHINE_SOLAR_BOILER_PART.get().defaultBlockState();
        BlockState mirror = SolarRegistration.SOLAR_MIRROR.get().defaultBlockState();

        if (boiler.getBlock().defaultDestroyTime() != 5.0F || boiler.getBlock().getExplosionResistance() != 10.0F
                || mirror.getBlock().defaultDestroyTime() != 5.0F || mirror.getBlock().getExplosionResistance() != 10.0F) {
            helper.fail("Solar blocks do not keep the original hardness 5 / resistance 10"); return;
        }
        if (!boiler.is(BlockTags.MINEABLE_WITH_PICKAXE) || !part.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || !mirror.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Solar blocks are not in the pickaxe tag"); return;
        }
        if (!boiler.getBlock().getLootTable().toString().equals("hbm:blocks/machine_solar_boiler")
                || !mirror.getBlock().getLootTable().toString().equals("hbm:blocks/solar_mirror")) {
            helper.fail("Solar blocks do not use their own loot tables"); return;
        }
        if (!boiler.getBlock().getDescriptionId().equals("tile.machine_solar_boiler.name")
                || !mirror.getBlock().getDescriptionId().equals("tile.solar_mirror.name")) {
            helper.fail("Solar blocks do not use the original tile.* name keys"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "solar_layout")
    public static void boilerBuildsAndDismantlesMultiblock(GameTestHelper helper) {
        SolarBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }

        List<BlockPos> occupied = SolarBoilerLayout.occupiedPositions(CORE);
        if (occupied.size() != SolarBoilerLayout.VOLUME || occupied.size() != 27) {
            helper.fail("Solar boiler volume is not 27 blocks"); return;
        }
        int proxies = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(SolarRegistration.MACHINE_SOLAR_BOILER.get())) { helper.fail("Core block missing at " + pos); return; }
                if (state.getValue(SolarBoilerBlock.FACING) != FACING) { helper.fail("Core lost its facing"); return; }
                continue;
            }
            if (!state.is(SolarRegistration.MACHINE_SOLAR_BOILER_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!SolarBoilerPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = SolarBoilerLayout.isProxyPort(CORE, pos);
            if (state.getValue(SolarBoilerPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof SolarBoilerPortEntity port)
                        || port.getFluidCore() != boiler) {
                    helper.fail("Top port part at " + pos + " does not resolve to the boiler core"); return;
                }
                proxies++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity"); return;
            }
        }
        if (proxies != 1) { helper.fail("Expected one fluid proxy, found " + proxies); return; }

        BlockPos absoluteCore = helper.absolutePos(CORE);
        List<SolarBoilerEntity.Port> ports = boiler.getPorts();
        if (ports.size() != 2
                || !ports.get(0).equals(new SolarBoilerEntity.Port(absoluteCore, Direction.DOWN))
                || !ports.get(1).equals(new SolarBoilerEntity.Port(absoluteCore.above(2), Direction.UP))) {
            helper.fail("getPorts does not match the original core-down/top-centre-up ports"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.offset(0, 1, 0)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "solar_layout")
    public static void boilerPlacesFromTheFrontAnchorForEveryFacing(GameTestHelper helper) {
        for (Direction facing : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            SolarBoilerEntity boiler = buildBoiler(helper, CORE, facing);
            if (boiler == null) { helper.fail("Boiler core was not created for facing " + facing); return; }
            BlockPos absoluteCore = helper.absolutePos(CORE);
            if (!helper.getLevel().getBlockState(absoluteCore).is(SolarRegistration.MACHINE_SOLAR_BOILER.get())
                    || helper.getLevel().getBlockState(absoluteCore).getValue(SolarBoilerBlock.FACING) != facing) {
                helper.fail("Placement lost the core at the core position for facing " + facing); return;
            }
            if (!SolarBoilerLayout.coreFromAnchor(absoluteCore.relative(facing), facing).equals(absoluteCore)) {
                helper.fail("Anchor/core relation is wrong for facing " + facing); return;
            }
            helper.getLevel().destroyBlock(absoluteCore, false);
            for (BlockPos pos : SolarBoilerLayout.occupiedPositions(CORE)) {
                if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                    helper.fail("Facing " + facing + " left " + pos + " behind"); return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "solar_layout")
    public static void boilerConvertsAtTheOriginalRate(GameTestHelper helper) {
        SolarBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }

        // Full 5,000 TU buffer: 100 operations, limited by the 100 mB water tank.
        boiler.waterTank().setFill(100);
        boiler.steamTank().setFill(0);
        boiler.heat = 5_000;
        boiler.tick();
        if (boiler.waterTank().getFill() != 0 || boiler.steamTank().getFill() != 10_000
                || boiler.display != 100 || boiler.heat != 0) {
            helper.fail("5,000 TU did not boil 100 mB water into 10,000 mB steam: water=" + boiler.waterTank().getFill()
                    + " steam=" + boiler.steamTank().getFill() + " display=" + boiler.display); return;
        }

        // 100 TU is two operations, but only 1 mB of water is available.
        boiler.waterTank().setFill(1);
        boiler.steamTank().setFill(0);
        boiler.heat = 100;
        boiler.tick();
        if (boiler.waterTank().getFill() != 0 || boiler.steamTank().getFill() != 100
                || boiler.display != 2 || boiler.heat != 0) {
            helper.fail("Water did not limit the conversion: water=" + boiler.waterTank().getFill()
                    + " steam=" + boiler.steamTank().getFill() + " display=" + boiler.display); return;
        }

        // 99 TU truncates to one operation.
        boiler.waterTank().setFill(10);
        boiler.steamTank().setFill(0);
        boiler.heat = 99;
        boiler.tick();
        if (boiler.waterTank().getFill() != 9 || boiler.steamTank().getFill() != 100
                || boiler.display != 1 || boiler.heat != 0) {
            helper.fail("heat / 50 did not truncate to one operation: water=" + boiler.waterTank().getFill()
                    + " steam=" + boiler.steamTank().getFill()); return;
        }

        // Only 50 mB of steam space: (10,000 - 9,950) / 100 = 0, no operation.
        boiler.waterTank().setFill(10);
        boiler.steamTank().setFill(9_950);
        boiler.heat = 1_000;
        boiler.tick();
        if (boiler.waterTank().getFill() != 10 || boiler.steamTank().getFill() != 9_950
                || boiler.display != 20 || boiler.heat != 0) {
            helper.fail("A nearly full steam tank still converted water: steam=" + boiler.steamTank().getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "solar_layout")
    public static void noHeatMeansNoConversion(GameTestHelper helper) {
        SolarBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        if (boiler.waterTank().getMaxFill() != 100 || boiler.waterTank().getTankType() != HbmFluids.WATER
                || boiler.steamTank().getMaxFill() != 10_000 || boiler.steamTank().getTankType() != HbmFluids.STEAM) {
            helper.fail("Tank types or capacities are not the original WATER 100 / STEAM 10,000"); return;
        }
        boiler.waterTank().setFill(100);
        boiler.steamTank().setFill(0);
        boiler.heat = 0;
        boiler.tick();
        if (boiler.waterTank().getFill() != 100 || boiler.steamTank().getFill() != 0 || boiler.display != 0) {
            helper.fail("The boiler converted water without heat"); return;
        }
        helper.succeed();
    }

    /**
     * The game test world places every structure at y = -60, far below the surface, so a structure
     * local mirror has no sky light. These two mirror tests build the same boiler and mirror field
     * above the surface (y 80) in the same chunk area, where {@code getBrightness(SKY)} is 15 and
     * {@code canSeeSky} is true; that is the only difference from the original setup.
     */
    @GameTest(template = "solar_layout")
    public static void mirrorRequiresSunAndSky(GameTestHelper helper) {
        BlockPos core = skyCore(helper);
        SolarBoilerEntity boiler = buildBoilerAt(helper, core, FACING);
        if (boiler == null) { helper.fail("Sky boiler core was not created"); return; }
        BlockPos mirrorPos = core.offset(-3, -3, 2);
        SolarMirrorEntity mirror = placeMirrorAt(helper, mirrorPos);
        if (mirror == null || !mirror.linkTo(core)) {
            helper.fail("Mirror did not accept the valid boiler target"); return;
        }

        setNoon(helper);
        int sun = sunAt(helper, mirrorPos);
        if (sun <= 0) { helper.fail("The sky test area has no daylight sky light at the mirror: " + sun); return; }

        boiler.heat = 0;
        mirror.tick();
        if (!mirror.isOn || boiler.heat != sun) {
            helper.fail("The mirror did not deliver " + sun + " heat in daylight: isOn=" + mirror.isOn + " heat=" + boiler.heat); return;
        }

        // Night: stored sky light is unchanged but the sky darkening exceeds it.
        setNight(helper);
        boiler.heat = 0;
        mirror.tick();
        if (mirror.isOn || boiler.heat != 0) {
            helper.fail("The mirror produced heat at night: isOn=" + mirror.isOn + " heat=" + boiler.heat); return;
        }

        // A target below the mirror is rejected by the tY < y rule.
        setNoon(helper);
        mirror.setTarget(mirror.getBlockPos().getX(), mirror.getBlockPos().getY() - 1, mirror.getBlockPos().getZ());
        boiler.heat = 0;
        mirror.tick();
        if (mirror.isOn || boiler.heat != 0) { helper.fail("A target below the mirror produced heat"); return; }

        // A block above the mirror's sky check position removes its view of the sky. The light
        // engine updates asynchronously, so the roof and the check run a few test ticks apart.
        BlockPos roof = mirrorPos.above(2);
        mirror.linkTo(core);
        setNoon(helper);
        helper.runAtTickTime(2, () -> helper.getLevel().setBlockAndUpdate(roof,
                net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()));
        helper.runAtTickTime(4, () -> {
            if (helper.getLevel().canSeeSky(mirrorPos.above())) {
                helper.fail("The test roof did not block the mirror's sky check"); return;
            }
            boiler.heat = 0;
            mirror.tick();
            if (mirror.isOn || boiler.heat != 0) {
                helper.fail("A blocked sky still produced heat: isOn=" + mirror.isOn + " heat=" + boiler.heat); return;
            }
            helper.getLevel().removeBlock(roof, false);
            helper.succeed();
        });
    }

    @GameTest(template = "solar_layout")
    public static void thirteenMirrorsConvertOneWaterPerTick(GameTestHelper helper) {
        BlockPos core = skyCore(helper);
        SolarBoilerEntity boiler = buildBoilerAt(helper, core, FACING);
        if (boiler == null) { helper.fail("Sky boiler core was not created"); return; }
        boiler.waterTank().setFill(1);
        boiler.steamTank().setFill(0);
        boiler.heat = 0;

        List<BlockPos> mirrorPositions = new ArrayList<>();
        int mirrorY = core.getY() - 3;
        for (int dx = -3; dx <= 3; dx++) mirrorPositions.add(new BlockPos(core.getX() + dx, mirrorY, core.getZ() + 2));
        for (int dx = -2; dx <= 2; dx++) mirrorPositions.add(new BlockPos(core.getX() + dx, mirrorY, core.getZ() + 3));
        mirrorPositions.add(new BlockPos(core.getX(), mirrorY, core.getZ() + 4));
        if (mirrorPositions.size() != 13) { helper.fail("Test mirror field is not 13 blocks"); return; }

        setNoon(helper);
        int expectedSun = sunAt(helper, mirrorPositions.get(0));
        if (expectedSun <= 0) { helper.fail("The sky test area has no daylight sky light: " + expectedSun); return; }

        for (BlockPos pos : mirrorPositions) {
            SolarMirrorEntity mirror = placeMirrorAt(helper, pos);
            if (mirror == null || !mirror.linkTo(core)) {
                helper.fail("Mirror at " + pos + " did not accept the boiler target"); return;
            }
            mirror.tick();
            if (!mirror.isOn) { helper.fail("Mirror at " + pos + " is not on in daylight"); return; }
        }

        if (boiler.heat != expectedSun * 13) {
            helper.fail("Thirteen mirrors delivered " + boiler.heat + " heat instead of " + (expectedSun * 13)); return;
        }
        boiler.tick();
        if (boiler.waterTank().getFill() != 0 || boiler.steamTank().getFill() != 100 || boiler.display != 1) {
            helper.fail("13 mirrors did not convert one water into 100 steam: water=" + boiler.waterTank().getFill()
                    + " steam=" + boiler.steamTank().getFill() + " display=" + boiler.display); return;
        }
        helper.succeed();
    }

    @GameTest(template = "solar_layout")
    public static void mirrorRejectsInvalidTargets(GameTestHelper helper) {
        SolarBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        BlockPos mirrorPos = new BlockPos(1, 1, 6);
        SolarMirrorEntity mirror = placeMirror(helper, mirrorPos);
        if (mirror == null) { helper.fail("Mirror was not created"); return; }

        // Original tool reach: 100 blocks are accepted, 101 are not.
        BlockPos here = helper.absolutePos(mirrorPos);
        if (!SolarMirrorEntity.isWithinReach(here, here.offset(100, 0, 0))
                || SolarMirrorEntity.isWithinReach(here, here.offset(101, 0, 0))) {
            helper.fail("The 100-block reach rule is wrong"); return;
        }
        // Original tool angle: horizontal^2 must not exceed vertical^2.
        if (SolarMirrorEntity.isWithinAngle(here, here.offset(2, 1, 0))
                || !SolarMirrorEntity.isWithinAngle(here, here.offset(2, 2, 0))) {
            helper.fail("The 45-degree elevation rule is wrong"); return;
        }

        if (mirror.linkTo(helper.absolutePos(new BlockPos(6, 4, 6)))) {
            helper.fail("A target outside the mirror cone was accepted"); return;
        }
        if (mirror.linkTo(helper.absolutePos(new BlockPos(9, 4, 9)))) {
            helper.fail("A non-boiler position was accepted"); return;
        }

        // A boiler core 5 blocks to the side of the mirror is too shallow (5^2 > 4^2).
        helper.setBlock(new BlockPos(6, 4, 6), SolarRegistration.MACHINE_SOLAR_BOILER.get());
        if (mirror.linkTo(helper.absolutePos(new BlockPos(6, 4, 6)))) {
            helper.fail("A boiler below the 45-degree limit was accepted"); return;
        }

        if (!mirror.linkTo(helper.absolutePos(CORE))) { helper.fail("The valid boiler was rejected"); return; }
        BlockPos target = helper.absolutePos(CORE.above());
        if (mirror.tX != target.getX() || mirror.tY != target.getY() || mirror.tZ != target.getZ()) {
            helper.fail("linkTo did not store the block above the core"); return;
        }

        // A syntactically valid target that is not above a boiler heats nothing.
        setNoon(helper);
        boiler.heat = 0;
        BlockPos absoluteMirror = helper.absolutePos(mirrorPos);
        mirror.setTarget(absoluteMirror.getX(), absoluteMirror.getY() + 2, absoluteMirror.getZ() + 3);
        mirror.tick();
        if (boiler.heat != 0) { helper.fail("A target without a boiler still added heat"); return; }
        helper.succeed();
    }

    @GameTest(template = "solar_layout")
    public static void mirrorFillsTheClientRenderQueue(GameTestHelper helper) {
        SolarBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        BlockPos posA = new BlockPos(1, 1, 6);
        BlockPos posB = new BlockPos(2, 1, 6);
        SolarMirrorEntity a = placeMirror(helper, posA);
        SolarMirrorEntity b = placeMirror(helper, posB);
        if (a == null || b == null) { helper.fail("Mirrors were not created"); return; }
        if (!a.linkTo(helper.absolutePos(CORE)) || !b.linkTo(helper.absolutePos(CORE))) {
            helper.fail("Mirrors did not accept the boiler target"); return;
        }
        a.isOn = true;
        b.isOn = true;
        a.clientTick();
        b.clientTick();
        if (!boiler.primary.contains(helper.absolutePos(posA)) || !boiler.primary.contains(helper.absolutePos(posB))
                || !boiler.secondary.isEmpty()) {
            helper.fail("Mirrors did not fill the boiler's primary queue"); return;
        }
        boiler.clientTick();
        if (!boiler.primary.isEmpty() || boiler.secondary.size() != 2
                || !boiler.secondary.contains(helper.absolutePos(posA)) || !boiler.secondary.contains(helper.absolutePos(posB))) {
            helper.fail("The boiler client tick did not rotate primary into secondary"); return;
        }
        // A repeating client tick keeps the set at two entries, exactly like the HashSet original.
        a.clientTick();
        boiler.clientTick();
        if (boiler.secondary.size() != 1) { helper.fail("Queue rotation did not replace the secondary set: " + boiler.secondary.size()); return; }
        helper.succeed();
    }

    @GameTest(template = "solar_layout")
    public static void nbtRoundTripUsesOriginalKeys(GameTestHelper helper) {
        BlockState boilerState = SolarRegistration.MACHINE_SOLAR_BOILER.get().defaultBlockState();
        SolarBoilerEntity boiler = new SolarBoilerEntity(BlockPos.ZERO, boilerState);
        boiler.waterTank().setFill(37);
        boiler.steamTank().setFill(1_234);
        boiler.heat = 999;
        CompoundTag saved = boiler.saveWithFullMetadata();
        if (saved.getInt("water") != 37 || saved.getInt("water_max") != 100
                || saved.getInt("water_type") != HbmFluids.WATER.getId()
                || saved.getInt("steam") != 1_234 || saved.getInt("steam_max") != 10_000
                || saved.getInt("steam_type") != HbmFluids.STEAM.getId()) {
            helper.fail("Boiler NBT does not use the original water/steam keys"); return;
        }
        if (saved.contains("heat")) { helper.fail("The original boiler does not save its transient heat buffer"); return; }

        SolarBoilerEntity loaded = new SolarBoilerEntity(BlockPos.ZERO, boilerState);
        loaded.load(saved);
        if (loaded.waterTank().getFill() != 37 || loaded.waterTank().getMaxFill() != 100
                || loaded.steamTank().getFill() != 1_234 || loaded.steamTank().getMaxFill() != 10_000
                || loaded.heat != 0) {
            helper.fail("Boiler tank data did not survive save and reload"); return;
        }

        BlockState mirrorState = SolarRegistration.SOLAR_MIRROR.get().defaultBlockState();
        SolarMirrorEntity mirror = new SolarMirrorEntity(BlockPos.ZERO, mirrorState);
        mirror.setTarget(12, 34, 56);
        CompoundTag mirrorSaved = mirror.saveWithFullMetadata();
        if (mirrorSaved.getInt("targetX") != 12 || mirrorSaved.getInt("targetY") != 34 || mirrorSaved.getInt("targetZ") != 56) {
            helper.fail("Mirror NBT does not use targetX/targetY/targetZ"); return;
        }
        if (mirrorSaved.contains("isOn")) { helper.fail("The mirror saved its recomputed isOn flag"); return; }
        mirror.isOn = true;
        if (!mirror.getUpdateTag().getBoolean("isOn")) {
            helper.fail("The mirror sync tag does not carry isOn for the client render queue"); return;
        }
        SolarMirrorEntity mirrorLoaded = new SolarMirrorEntity(BlockPos.ZERO, mirrorState);
        mirrorLoaded.load(mirrorSaved);
        if (mirrorLoaded.tX != 12 || mirrorLoaded.tY != 34 || mirrorLoaded.tZ != 56 || mirrorLoaded.isOn) {
            helper.fail("Mirror target did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "solar_layout")
    public static void steamFlowsThroughTopPortIntoBarrel(GameTestHelper helper) {
        FluidNodespace.clearAll();
        SolarBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        boiler.steamTank().setFill(5_000);

        BlockPos ductPos = CORE.above(3);
        BlockPos barrelPos = CORE.above(4);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing steam duct or barrel"); return; }
        duct.setFluidType(HbmFluids.STEAM);
        barrel.setTankType(HbmFluids.STEAM);
        barrel.tank.setFill(15_000);

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 16_000 || boiler.steamTank().getFill() != 4_000) {
            helper.fail("Steam did not flow through the top port into the barrel: barrel=" + barrel.tank.getFill()
                    + " boiler=" + boiler.steamTank().getFill()); return;
        }
        for (int tick = 0; tick < 5; tick++) FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 16_000 || boiler.steamTank().getFill() != 4_000) {
            helper.fail("A full barrel still accepted steam: " + barrel.tank.getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "solar_layout")
    public static void waterFlowsThroughBottomPort(GameTestHelper helper) {
        FluidNodespace.clearAll();
        SolarBoilerEntity boiler = buildBoiler(helper, CORE, FACING);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        boiler.waterTank().setFill(0);

        BlockPos ductPos = CORE.below();
        BlockPos providerPos = CORE.below(2);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        if (duct == null || provider == null) { helper.fail("Missing water duct or provider"); return; }
        duct.setFluidType(HbmFluids.WATER);
        provider.tank.setTankType(HbmFluids.WATER);
        provider.tank.setFill(80);

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (boiler.waterTank().getFill() != 80 || provider.tank.getFill() != 0) {
            helper.fail("Water did not flow through the bottom port into the boiler: " + boiler.waterTank().getFill()); return;
        }
        if (boiler.steamTank().getFill() != 0) { helper.fail("Water input produced steam without heat"); return; }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    private static SolarBoilerEntity buildBoiler(GameTestHelper helper, BlockPos core, Direction facing) {
        return buildBoilerAt(helper, helper.absolutePos(core), facing);
    }

    /** Builds the multiblock at an absolute core position (used by the above-surface sky tests). */
    private static SolarBoilerEntity buildBoilerAt(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing);
        BlockState state = SolarRegistration.MACHINE_SOLAR_BOILER.get().defaultBlockState().setValue(SolarBoilerBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(anchor, state);
        BlockState placed = helper.getLevel().getBlockState(anchor);
        ((SolarBoilerBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), anchor, placed,
                helper.makeMockPlayer(), net.minecraft.world.item.ItemStack.EMPTY);
        BlockEntity be = helper.getLevel().getBlockEntity(core);
        return be instanceof SolarBoilerEntity boiler ? boiler : null;
    }

    private static SolarMirrorEntity placeMirror(GameTestHelper helper, BlockPos relative) {
        return placeMirrorAt(helper, helper.absolutePos(relative));
    }

    private static SolarMirrorEntity placeMirrorAt(GameTestHelper helper, BlockPos absolute) {
        helper.getLevel().setBlockAndUpdate(absolute, SolarRegistration.SOLAR_MIRROR.get().defaultBlockState());
        BlockEntity be = helper.getLevel().getBlockEntity(absolute);
        return be instanceof SolarMirrorEntity mirror ? mirror : null;
    }

    /** Above the terrain of the game test overworld, where sky light is 15. */
    private static BlockPos skyCore(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        int x = origin.getX() + 6;
        int z = origin.getZ() + 6;
        int surface = helper.getLevel().getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        return new BlockPos(x, Math.max(80, surface + 20), z);
    }

    private static int sunAt(GameTestHelper helper, BlockPos absolute) {
        ServerLevel level = helper.getLevel();
        return level.getBrightness(LightLayer.SKY, absolute) - level.getSkyDarken()
                - SolarMirrorEntity.SUN_THRESHOLD;
    }

    /** {@code updateSkyBrightness} is the same recomputation the server performs every tick. */
    private static void setNoon(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setWeatherParameters(10_000, 0, false, false);
        level.setDayTime(6_000L);
        level.updateSkyBrightness();
    }

    private static void setNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.setWeatherParameters(10_000, 0, false, false);
        level.setDayTime(18_000L);
        level.updateSkyBrightness();
    }
}
