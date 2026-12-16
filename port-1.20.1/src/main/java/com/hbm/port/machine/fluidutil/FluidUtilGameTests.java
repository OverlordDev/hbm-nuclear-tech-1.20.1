package com.hbm.port.machine.fluidutil;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the fluid utility slice: registrations and original block values, the pump
 * and compressor multiblock shells/ports, the original ground scan and per-tick pump production,
 * the exact compressor recipe table, processing, fallback, upgrade math, NBT round trips and the
 * original compressor menu layout.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidUtilGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(5, 2, 5);
    private static final BlockPos PUMP_ANCHOR = CORE.relative(FACING, PumpLayout.OFFSET);
    private static final BlockPos COMPRESSOR_ANCHOR = CORE.relative(FACING, CompressorLayout.NORMAL_OFFSET);
    private static final BlockPos COMPACT_ANCHOR = CORE.relative(FACING, CompressorLayout.COMPACT_OFFSET);
    private static final int PUMP_GROUND_TOP = 1;
    private static final int PUMP_GROUND_DEPTH = 4;

    @GameTest(template = "fluidutil_layout")
    public static void registrationsMatchTheOriginalMachineValues(GameTestHelper helper) {
        Block pumpSteam = FluidUtilRegistration.PUMP_STEAM.get();
        Block pumpElectric = FluidUtilRegistration.PUMP_ELECTRIC.get();
        Block compressor = FluidUtilRegistration.MACHINE_COMPRESSOR.get();
        Block compact = FluidUtilRegistration.MACHINE_COMPRESSOR_COMPACT.get();

        if (pumpSteam.defaultBlockState().getDestroySpeed(helper.getLevel(), helper.absolutePos(CORE)) != 5.0F
                || pumpSteam.getExplosionResistance() != 10.0F
                || pumpElectric.defaultBlockState().getDestroySpeed(helper.getLevel(), helper.absolutePos(CORE)) != 5.0F
                || pumpElectric.getExplosionResistance() != 10.0F) {
            helper.fail("The pumps do not keep the original 5/10 hardness/resistance");
            return;
        }
        if (compressor.defaultBlockState().getDestroySpeed(helper.getLevel(), helper.absolutePos(CORE)) != 10.0F
                || compressor.getExplosionResistance() != 20.0F
                || compact.defaultBlockState().getDestroySpeed(helper.getLevel(), helper.absolutePos(CORE)) != 10.0F
                || compact.getExplosionResistance() != 20.0F) {
            helper.fail("The compressors do not keep the original 10/20 hardness/resistance");
            return;
        }
        if (pumpSteam.asItem() == Items.AIR || pumpElectric.asItem() == Items.AIR
                || compressor.asItem() == Items.AIR || compact.asItem() == Items.AIR) {
            helper.fail("A machine block has no BlockItem");
            return;
        }
        if (FluidUtilRegistration.PUMP_STEAM_ENTITY.get() == null || FluidUtilRegistration.PUMP_ELECTRIC_ENTITY.get() == null
                || FluidUtilRegistration.MACHINE_COMPRESSOR_ENTITY.get() == null
                || FluidUtilRegistration.MACHINE_COMPRESSOR_COMPACT_ENTITY.get() == null
                || FluidUtilRegistration.COMPRESSOR_MENU.get() == null) {
            helper.fail("A block entity type or the menu type is missing");
            return;
        }
        if (FluidUtilRegistration.FLUIDUTIL_PART.get().defaultBlockState().getRenderShape() != RenderShape.INVISIBLE) {
            helper.fail("The shell block is not invisible");
            return;
        }
        if (PumpEntity.groundHeight != 70 || PumpEntity.groundDepth != 4
                || PumpEntity.steamSpeed != 1_000 || PumpEntity.electricSpeed != 10_000) {
            helper.fail("The pump constants do not match the original 70/4/1,000/10,000");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void pumpShellBuildsAndDismantles(GameTestHelper helper) {
        if (!java.util.Arrays.equals(PumpLayout.dimensions(), new int[]{3, 0, 1, 1, 1, 1}) || PumpLayout.OFFSET != 1) {
            helper.fail("Pump dimensions/offset do not match the original {3,0,1,1,1,1}/1");
            return;
        }
        List<BlockPos> occupied = PumpLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != 36 || PumpLayout.ports(CORE, FACING).size() != 4) {
            helper.fail("The pump shell is not 36 cells with four ports");
            return;
        }
        if (!PumpLayout.coreFromAnchor(PUMP_ANCHOR, FACING).equals(CORE)) {
            helper.fail("The pump anchor does not resolve back to the core");
            return;
        }

        Player player = helper.makeMockPlayer();
        player.setYRot(0.0F);
        player.setYHeadRot(0.0F);
        if (!((BlockItem) FluidUtilRegistration.PUMP_ELECTRIC_ITEM.get())
                .place(placementContext(player, helper.absolutePos(PUMP_ANCHOR))).consumesAction()) {
            helper.fail("Electric pump placement failed");
            return;
        }

        BlockState coreState = helper.getLevel().getBlockState(helper.absolutePos(CORE));
        if (!coreState.is(FluidUtilRegistration.PUMP_ELECTRIC.get()) || coreState.getValue(PumpBlock.FACING) != FACING) {
            helper.fail("The pump anchor was not moved to the core position");
            return;
        }
        PumpEntity pump = helper.getLevel().getBlockEntity(helper.absolutePos(CORE)) instanceof PumpEntity entity ? entity : null;
        if (!(pump instanceof ElectricPumpEntity)) {
            helper.fail("The electric pump core block entity was not created");
            return;
        }
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) continue;
            if (!state.is(FluidUtilRegistration.FLUIDUTIL_PART.get())) {
                helper.fail("Pump shell part missing at " + pos);
                return;
            }
            if (!FluidUtilPartBlock.core(pos, state).equals(CORE)) {
                helper.fail("Pump shell part at " + pos + " points at the wrong core");
                return;
            }
            boolean port = PumpLayout.isPort(CORE, FACING, pos);
            if (state.getValue(FluidUtilPartBlock.PORT) != port) {
                helper.fail("Wrong pump port flag at " + pos);
                return;
            }
            if (port) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof FluidUtilPartEntity proxy)
                        || proxy.getFluidCore() != pump || proxy.getEnergyHandler() != pump) {
                    helper.fail("Pump port at " + pos + " does not resolve to the core");
                    return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port pump shell at " + pos + " carries a block entity");
                return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the pump core left a shell block at " + pos);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void compressorShellsBuildAndDismantle(GameTestHelper helper) {
        if (!java.util.Arrays.equals(CompressorLayout.normalDimensions(), new int[]{2, 0, 1, 2, 1, 1})
                || CompressorLayout.NORMAL_OFFSET != 2
                || !java.util.Arrays.equals(CompressorLayout.compactDimensions(), new int[]{2, 0, 1, 1, 3, 3})
                || CompressorLayout.COMPACT_OFFSET != 1) {
            helper.fail("Compressor dimensions/offsets do not match the original tables");
            return;
        }
        List<BlockPos> normal = CompressorLayout.normalOccupiedPositions(CORE, FACING);
        List<BlockPos> compact = CompressorLayout.compactOccupiedPositions(CORE, FACING);
        if (normal.size() != 50 || compact.size() != 63) {
            helper.fail("Compressor shells are not 50/63 cells: " + normal.size() + "/" + compact.size());
            return;
        }
        if (CompressorLayout.normalPorts(CORE, FACING).size() != 3 || CompressorLayout.compactPorts(CORE, FACING).size() != 6) {
            helper.fail("Compressor port counts are not the original 3/6");
            return;
        }
        if (!CompressorLayout.coreFromAnchor(COMPRESSOR_ANCHOR, FACING, false).equals(CORE)
                || !CompressorLayout.coreFromAnchor(COMPACT_ANCHOR, FACING, true).equals(CORE)) {
            helper.fail("A compressor anchor does not resolve back to the core");
            return;
        }

        Player player = helper.makeMockPlayer();
        player.setYRot(0.0F);
        player.setYHeadRot(0.0F);
        if (!((BlockItem) FluidUtilRegistration.MACHINE_COMPRESSOR_ITEM.get())
                .place(placementContext(player, helper.absolutePos(COMPRESSOR_ANCHOR))).consumesAction()) {
            helper.fail("Compressor placement failed");
            return;
        }
        BlockState coreState = helper.getLevel().getBlockState(helper.absolutePos(CORE));
        if (!coreState.is(FluidUtilRegistration.MACHINE_COMPRESSOR.get()) || coreState.getValue(CompressorBlock.FACING) != FACING) {
            helper.fail("The compressor anchor was not moved to the core position");
            return;
        }
        CompressorEntity compressor = helper.getLevel().getBlockEntity(helper.absolutePos(CORE)) instanceof CompressorEntity entity
                ? entity : null;
        if (!(compressor instanceof CompressorNormalEntity)) {
            helper.fail("The normal compressor core block entity was not created");
            return;
        }
        for (BlockPos pos : normal) {
            if (pos.equals(CORE)) continue;
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (!state.is(FluidUtilRegistration.FLUIDUTIL_PART.get())) {
                helper.fail("Compressor shell part missing at " + pos);
                return;
            }
            if (CompressorLayout.isPort(CORE, FACING, pos, false)) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof FluidUtilPartEntity proxy)
                        || proxy.getFluidCore() != compressor || proxy.getEnergyHandler() != compressor) {
                    helper.fail("Compressor port at " + pos + " does not resolve to the core");
                    return;
                }
            }
        }

        // Breaking one shell cell dismantles the whole machine, like the original dummy block.
        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above(3)), false);
        for (BlockPos pos : normal) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a compressor shell left the machine behind at " + pos);
                return;
            }
        }

        if (!((BlockItem) FluidUtilRegistration.MACHINE_COMPRESSOR_COMPACT_ITEM.get())
                .place(placementContext(player, helper.absolutePos(COMPACT_ANCHOR))).consumesAction()) {
            helper.fail("Compact compressor placement failed");
            return;
        }
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(CORE)) instanceof CompressorCompactEntity)) {
            helper.fail("The compact compressor core block entity was not created");
            return;
        }
        int ports = 0;
        for (BlockPos pos : compact) {
            if (pos.equals(CORE)) continue;
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (!state.is(FluidUtilRegistration.FLUIDUTIL_PART.get())) {
                helper.fail("Compact shell part missing at " + pos);
                return;
            }
            if (CompressorLayout.isPort(CORE, FACING, pos, true)) {
                ports++;
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof FluidUtilPartEntity)) {
                    helper.fail("Compact port at " + pos + " has no proxy");
                    return;
                }
            }
        }
        if (ports != 6) {
            helper.fail("The compact shell marks " + ports + " port cells instead of 6");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void pumpGroundCheckUsesTheOriginalScan(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CORE);
        prepareGround(helper, abs, Blocks.DIRT.defaultBlockState());
        ElectricPumpEntity pump = buildElectricPump(helper, abs);
        if (pump == null) {
            helper.fail("The electric pump could not be built");
            return;
        }
        if (!pump.checkGround()) {
            helper.fail("A solid 3x3x4 dirt column was not accepted as valid ground");
            return;
        }

        // The first layer has to be fully solid.
        helper.getLevel().setBlockAndUpdate(abs.below().east(), Blocks.AIR.defaultBlockState());
        if (pump.checkGround()) {
            helper.fail("The ground scan accepted a hole in the first layer");
            return;
        }
        helper.getLevel().setBlockAndUpdate(abs.below().east(), Blocks.DIRT.defaultBlockState());

        // Non-soil blocks are valid space but do not count towards the 50% threshold.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 2; dy <= PUMP_GROUND_DEPTH; dy++) {
                    helper.getLevel().setBlockAndUpdate(abs.offset(dx, -dy, dz), Blocks.STONE.defaultBlockState());
                }
            }
        }
        if (pump.checkGround()) {
            helper.fail("The ground scan accepted a column that is only 25% soil");
            return;
        }

        // isValid = 18 dirt cells vs 18 stone cells keeps the 50% threshold.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                helper.getLevel().setBlockAndUpdate(abs.offset(dx, -2, dz), Blocks.DIRT.defaultBlockState());
            }
        }
        if (!pump.checkGround()) {
            helper.fail("The ground scan rejected an exactly 50% soil column");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void electricPumpProducesTenThousandPerTick(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CORE);
        prepareGround(helper, abs, Blocks.DIRT.defaultBlockState());
        ElectricPumpEntity pump = buildElectricPump(helper, abs);
        if (pump == null) {
            helper.fail("The electric pump could not be built");
            return;
        }
        if (pump.water.getMaxFill() != 1_000_000 || ElectricPumpEntity.MAX_POWER != 10_000L
                || ElectricPumpEntity.POWER_PER_OPERATION != 1_000) {
            helper.fail("Electric pump tank/power values differ from the original 1,000,000/10,000/1,000");
            return;
        }

        pump.power = 1_000L;
        pump.tick();
        if (!pump.isOn || pump.water.getFill() != 10_000 || pump.power != 0L) {
            helper.fail("One tick did not produce 10,000 mB for 1,000 HE: water=" + pump.water.getFill()
                    + " power=" + pump.power + " on=" + pump.isOn);
            return;
        }

        pump.tick();
        if (pump.water.getFill() != 10_000 || pump.power != 0L || pump.isOn) {
            helper.fail("The pump ran without power");
            return;
        }

        // Fill the tank to 5,000 below the cap and check the clamp.
        pump.power = 1_000L;
        pump.water.setFill(995_000);
        pump.tick();
        if (pump.water.getFill() != 1_000_000 || pump.power != 0L) {
            helper.fail("The electric pump did not clamp at its 1,000,000 mB tank");
            return;
        }

        // No valid ground: the machine must not operate even with power and room.
        clearGround(helper, abs);
        pump.power = 1_000L;
        pump.water.setFill(0);
        pump.tick();
        if (pump.isOn || pump.water.getFill() != 0 || pump.power != 1_000L) {
            helper.fail("The pump operated without valid ground");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void steamPumpConsumesHundredSteamPerTick(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CORE);
        prepareGround(helper, abs, Blocks.DIRT.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(abs, FluidUtilRegistration.PUMP_STEAM.get().defaultBlockState()
                .setValue(PumpBlock.FACING, FACING));
        SteamPumpEntity pump = helper.getLevel().getBlockEntity(abs) instanceof SteamPumpEntity entity ? entity : null;
        if (pump == null) {
            helper.fail("The steam pump could not be built");
            return;
        }
        if (pump.water.getMaxFill() != 100_000 || pump.steam.getMaxFill() != 1_000 || pump.lps.getMaxFill() != 10) {
            helper.fail("Steam pump tanks differ from the original 100,000/1,000/10");
            return;
        }

        pump.steam.setFill(100);
        pump.tick();
        if (!pump.isOn || pump.water.getFill() != 1_000 || pump.steam.getFill() != 0 || pump.lps.getFill() != 1) {
            helper.fail("100 mB steam did not become 1,000 mB water and 1 mB spent steam: water="
                    + pump.water.getFill() + " steam=" + pump.steam.getFill() + " lps=" + pump.lps.getFill());
            return;
        }

        // The spent-steam tank is full: the pump must stop even with steam available.
        pump.lps.setFill(10);
        pump.steam.setFill(1_000);
        pump.water.setFill(0);
        pump.tick();
        if (pump.isOn || pump.water.getFill() != 0 || pump.steam.getFill() != 1_000) {
            helper.fail("The steam pump operated with a full spent-steam tank");
            return;
        }

        // 99 mB of steam is below the original 100 mB threshold.
        pump.lps.setFill(0);
        pump.steam.setFill(99);
        pump.tick();
        if (pump.isOn || pump.water.getFill() != 0) {
            helper.fail("The steam pump operated with less than 100 mB of steam");
            return;
        }

        // Tank cap on the water side.
        pump.steam.setFill(100);
        pump.water.setFill(99_500);
        pump.tick();
        if (pump.water.getFill() != 100_000 || pump.steam.getFill() != 0 || pump.lps.getFill() != 1) {
            helper.fail("The steam pump did not clamp at its 100,000 mB tank");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void compressorRecipeTableMatchesOriginal(GameTestHelper helper) {
        if (CompressorRecipes.RECIPES.size() != 5 || CompressorRecipes.SKIPPED.length != 0) {
            helper.fail("Expected all five compressor recipes ported and none skipped, got "
                    + CompressorRecipes.RECIPES.size() + "/" + CompressorRecipes.SKIPPED.length);
            return;
        }
        CompressorRecipes.CompressorRecipe recipe = CompressorRecipes.get(HbmFluids.PETROLEUM, 0);
        if (recipe == null || recipe.inputAmount() != 2_000 || recipe.outputType() != HbmFluids.PETROLEUM
                || recipe.outputAmount() != 2_000 || recipe.outputPressure() != 1 || recipe.duration() != 20) {
            helper.fail("The petroleum recipe does not match 2,000 mB -> 2,000 mB at pressure 1 in 20 ticks");
            return;
        }
        CompressorRecipes.CompressorRecipe lpg = CompressorRecipes.get(HbmFluids.PETROLEUM, 1);
        if (lpg == null || lpg.inputAmount() != 2_000 || lpg.outputType() != HbmFluids.LPG
                || lpg.outputAmount() != 1_000 || lpg.outputPressure() != 0 || lpg.duration() != 20) {
            helper.fail("The petroleum@1 recipe does not match 2,000 mB -> 1,000 mB LPG at pressure 0 in 20 ticks");
            return;
        }
        CompressorRecipes.CompressorRecipe blood = CompressorRecipes.get(HbmFluids.BLOOD, 3);
        if (blood == null || blood.inputAmount() != 1_000 || blood.outputType() != HbmFluids.HEAVYOIL
                || blood.outputAmount() != 250 || blood.outputPressure() != 0 || blood.duration() != 200) {
            helper.fail("The blood@3 recipe does not match 1,000 mB -> 250 mB HEAVYOIL at pressure 0 in 200 ticks");
            return;
        }
        CompressorRecipes.CompressorRecipe pfm = CompressorRecipes.get(HbmFluids.PERFLUOROMETHYL, 0);
        if (pfm == null || pfm.inputAmount() != 1_000 || pfm.outputType() != HbmFluids.PERFLUOROMETHYL
                || pfm.outputAmount() != 1_000 || pfm.outputPressure() != 1 || pfm.duration() != 50) {
            helper.fail("The PERFLUOROMETHYL@0 recipe does not match 1,000 mB -> 1,000 mB at pressure 1 in 50 ticks");
            return;
        }
        CompressorRecipes.CompressorRecipe cold = CompressorRecipes.get(HbmFluids.PERFLUOROMETHYL, 1);
        if (cold == null || cold.inputAmount() != 1_000 || cold.outputType() != HbmFluids.PERFLUOROMETHYL_COLD
                || cold.outputAmount() != 1_000 || cold.outputPressure() != 0 || cold.duration() != 50) {
            helper.fail("The PERFLUOROMETHYL@1 recipe does not match 1,000 mB -> 1,000 mB COLD at pressure 0 in 50 ticks");
            return;
        }
        if (CompressorRecipes.get(HbmFluids.PETROLEUM, 2) != null
                || CompressorRecipes.get(HbmFluids.WATER, 0) != null
                || CompressorRecipes.get(HbmFluids.BLOOD, 2) != null
                || CompressorRecipes.get(HbmFluids.PERFLUOROMETHYL, 2) != null) {
            helper.fail("The recipe lookup returned a recipe for an unported key");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void compressorProcessesPetroleumRecipe(GameTestHelper helper) {
        CompressorNormalEntity compressor = buildCompressor(helper);
        if (compressor == null) {
            helper.fail("The compressor could not be built");
            return;
        }
        if (CompressorEntity.MAX_POWER != 100_000L || CompressorEntity.TANK_CAPACITY != 16_000
                || CompressorEntity.PROCESS_TIME_BASE != 100 || CompressorEntity.POWER_REQUIREMENT_BASE != 2_500) {
            helper.fail("Compressor base values differ from 100,000/16,000/100/2,500");
            return;
        }

        compressor.tanks[0].setTankType(HbmFluids.PETROLEUM);
        compressor.tanks[0].setFill(2_000);
        compressor.power = CompressorEntity.MAX_POWER;

        for (int i = 0; i < 20; i++) compressor.tick();

        if (compressor.tanks[0].getFill() != 0 || compressor.tanks[1].getFill() != 2_000
                || compressor.tanks[1].getTankType() != HbmFluids.PETROLEUM
                || compressor.tanks[1].getPressure() != 1) {
            helper.fail("2,000 mB PETROLEUM@0 did not become 2,000 mB PETROLEUM@1: input="
                    + compressor.tanks[0].getFill() + " output=" + compressor.tanks[1].getFill()
                    + " pressure=" + compressor.tanks[1].getPressure());
            return;
        }
        if (compressor.processTime != 20 || compressor.powerRequirement != 2_500 || compressor.power != 50_000L) {
            helper.fail("The recipe did not take 20 ticks at 2,500 HE/tick: time=" + compressor.processTime
                    + " powerTick=" + compressor.powerRequirement + " power=" + compressor.power);
            return;
        }
        if (compressor.progress != 0 || !compressor.isOn) {
            helper.fail("The compressor progress/running state is wrong after the batch");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void compressorUnknownFluidFallback(GameTestHelper helper) {
        CompressorNormalEntity compressor = buildCompressor(helper);
        if (compressor == null) {
            helper.fail("The compressor could not be built");
            return;
        }
        compressor.tanks[0].withPressure(2);
        compressor.tanks[0].setTankType(HbmFluids.WATER);
        compressor.tanks[0].setFill(1_000);
        compressor.power = 1_000_000L;

        compressor.tick();
        if (compressor.processTime != 100 || compressor.powerRequirement != 2_500
                || compressor.tanks[1].getTankType() != HbmFluids.WATER || compressor.tanks[1].getPressure() != 3) {
            helper.fail("Unknown WATER@2 did not become WATER@3 with the 100 tick/2,500 HE fallback: time="
                    + compressor.processTime + " powerTick=" + compressor.powerRequirement
                    + " outputPressure=" + compressor.tanks[1].getPressure());
            return;
        }

        for (int i = 1; i < 100; i++) compressor.tick();
        if (compressor.tanks[0].getFill() != 0 || compressor.tanks[1].getFill() != 1_000
                || compressor.power != 750_000L) {
            helper.fail("The 1,000 mB fallback did not move 1,000 mB in 100 ticks: input="
                    + compressor.tanks[0].getFill() + " output=" + compressor.tanks[1].getFill()
                    + " power=" + compressor.power);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void compressorRefusesWithoutPowerOrOutputRoom(GameTestHelper helper) {
        CompressorNormalEntity compressor = buildCompressor(helper);
        if (compressor == null) {
            helper.fail("The compressor could not be built");
            return;
        }
        compressor.tanks[0].setTankType(HbmFluids.PETROLEUM);
        compressor.tanks[0].setFill(2_000);

        // power == powerRequirement is not enough: the original uses a strict comparison.
        compressor.power = 2_500L;
        compressor.tick();
        if (compressor.progress != 0 || compressor.isOn || compressor.power != 2_500L || compressor.tanks[0].getFill() != 2_000) {
            helper.fail("The compressor started with power == powerRequirement");
            return;
        }

        compressor.power = 100_000L;
        compressor.tanks[1].setTankType(HbmFluids.PETROLEUM);
        compressor.tanks[1].withPressure(1);
        compressor.tanks[1].setFill(16_000);
        compressor.tick();
        if (compressor.progress != 0 || compressor.isOn || compressor.power != 100_000L || compressor.tanks[0].getFill() != 2_000) {
            helper.fail("The compressor started with a full output tank");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void compressorUpgradeMathMatchesOriginal(GameTestHelper helper) {
        CompressorNormalEntity compressor = buildCompressor(helper);
        if (compressor == null) {
            helper.fail("The compressor could not be built");
            return;
        }
        compressor.tanks[0].setTankType(HbmFluids.PETROLEUM);
        compressor.tanks[0].setFill(2_000);
        compressor.power = 100_000L;
        compressor.setItem(CompressorEntity.SLOT_UPGRADE_A,
                new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        compressor.setItem(CompressorEntity.SLOT_UPGRADE_B,
                new ItemStack(AssemblyRegistration.UPGRADE_POWER_1.get()));

        compressor.tick();
        if (compressor.processTime != 10 || compressor.powerRequirement != 1_250 || compressor.power != 98_750L) {
            helper.fail("Speed 1 / power 1 did not give 10 ticks at 1,250 HE: time=" + compressor.processTime
                    + " powerTick=" + compressor.powerRequirement + " power=" + compressor.power);
            return;
        }

        compressor.setItem(CompressorEntity.SLOT_UPGRADE_A,
                new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()));
        compressor.tick();
        if (compressor.processTime != 5 || compressor.powerRequirement != 8_750) {
            helper.fail("Overdrive 3 / power 1 did not give 5 ticks at 8,750 HE: time=" + compressor.processTime
                    + " powerTick=" + compressor.powerRequirement);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void nbtRoundTripKeepsTanksAndPower(GameTestHelper helper) {
        CompressorNormalEntity compressor = buildCompressor(helper);
        if (compressor == null) {
            helper.fail("The compressor could not be built");
            return;
        }
        compressor.power = 54_321L;
        compressor.progress = 17;
        compressor.tanks[0].withPressure(3);
        compressor.tanks[0].setTankType(HbmFluids.WATER);
        compressor.tanks[0].setFill(1_234);
        compressor.tanks[1].withPressure(4);
        compressor.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        compressor.tanks[1].setFill(4_321);

        CompoundTag tag = new CompoundTag();
        compressor.saveAdditional(tag);
        CompressorNormalEntity loaded = new CompressorNormalEntity(BlockPos.ZERO,
                FluidUtilRegistration.MACHINE_COMPRESSOR.get().defaultBlockState());
        loaded.load(tag);
        if (loaded.power != 54_321L || loaded.progress != 17
                || loaded.tanks[0].getFill() != 1_234 || loaded.tanks[0].getPressure() != 3
                || loaded.tanks[0].getTankType() != HbmFluids.WATER
                || loaded.tanks[1].getFill() != 4_321 || loaded.tanks[1].getPressure() != 4
                || loaded.tanks[1].getTankType() != HbmFluids.SPENTSTEAM) {
            helper.fail("Compressor NBT did not round-trip power/progress/tanks");
            return;
        }

        BlockPos abs = helper.absolutePos(CORE.east(2));
        prepareGround(helper, abs, Blocks.DIRT.defaultBlockState());
        ElectricPumpEntity pump = buildElectricPump(helper, abs);
        if (pump == null) {
            helper.fail("The electric pump could not be built for the NBT test");
            return;
        }
        pump.power = 7_654L;
        pump.water.setFill(654_321);
        CompoundTag pumpTag = new CompoundTag();
        pump.saveAdditional(pumpTag);
        ElectricPumpEntity pumpLoaded = new ElectricPumpEntity(BlockPos.ZERO,
                FluidUtilRegistration.PUMP_ELECTRIC.get().defaultBlockState());
        pumpLoaded.load(pumpTag);
        if (pumpLoaded.power != 7_654L || pumpLoaded.water.getFill() != 654_321) {
            helper.fail("Pump NBT did not round-trip water/power");
            return;
        }

        // The original packet fields are also carried by the update tag.
        CompoundTag update = compressor.getUpdateTag();
        compressor.power = 0L;
        compressor.handleUpdateTag(update);
        if (compressor.power != 54_321L || compressor.tanks[0].getFill() != 1_234) {
            helper.fail("Compressor update tag did not restore the original packet fields");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout")
    public static void compressorMenuKeepsOriginalLayout(GameTestHelper helper) {
        CompressorNormalEntity compressor = buildCompressor(helper);
        if (compressor == null) {
            helper.fail("The compressor could not be built");
            return;
        }
        Player player = helper.makeMockPlayer();
        BlockPos absolute = helper.absolutePos(CORE);
        player.setPos(absolute.getX() + 0.5D, absolute.getY() + 0.5D, absolute.getZ() + 0.5D);
        CompressorMenu menu = new CompressorMenu(0, player.getInventory(), compressor, compressor.data());
        if (menu.slots.size() != 40) {
            helper.fail("The compressor menu has " + menu.slots.size() + " slots instead of 40");
            return;
        }
        int[][] expected = {{17, 72}, {152, 72}, {52, 72}, {70, 72}, {8, 122}, {8, 180}};
        int[] indexes = {0, 1, 2, 3, 4, 31};
        for (int i = 0; i < expected.length; i++) {
            if (menu.getSlot(indexes[i]).x != expected[i][0] || menu.getSlot(indexes[i]).y != expected[i][1]) {
                helper.fail("Menu slot " + indexes[i] + " is at the wrong original position");
                return;
            }
        }
        if (menu.getSlot(0).mayPlace(new ItemStack(Items.DIRT))
                || !menu.getSlot(0).mayPlace(ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.NONE))) {
            helper.fail("The fluid identifier slot does not accept identifiers only");
            return;
        }
        if (menu.getSlot(1).mayPlace(new ItemStack(Items.REDSTONE))
                || !menu.getSlot(2).mayPlace(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()))) {
            helper.fail("The battery/upgrade slots do not follow the original roles");
            return;
        }

        compressor.power = 54_321L;
        if (menu.power() != 54_321L || menu.maxPower() != 100_000L || menu.tankCapacity() != 16_000) {
            helper.fail("The menu data does not reconstruct power/capacity above the short range");
            return;
        }
        if (!menu.clickMenuButton(player, 3) || compressor.tanks[0].getPressure() != 3
                || compressor.tanks[1].getPressure() != 4) {
            helper.fail("The pressure button 3 did not apply the original +1 output pressure");
            return;
        }
        if (menu.clickMenuButton(player, 9)) {
            helper.fail("An unknown pressure button was accepted");
            return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static ElectricPumpEntity buildElectricPump(GameTestHelper helper, BlockPos abs) {
        helper.getLevel().setBlockAndUpdate(abs, FluidUtilRegistration.PUMP_ELECTRIC.get().defaultBlockState()
                .setValue(PumpBlock.FACING, FACING));
        return helper.getLevel().getBlockEntity(abs) instanceof ElectricPumpEntity entity ? entity : null;
    }

    private static CompressorNormalEntity buildCompressor(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(CORE);
        helper.getLevel().setBlockAndUpdate(abs, FluidUtilRegistration.MACHINE_COMPRESSOR.get().defaultBlockState()
                .setValue(CompressorBlock.FACING, FACING));
        return helper.getLevel().getBlockEntity(abs) instanceof CompressorNormalEntity entity ? entity : null;
    }

    private static void prepareGround(GameTestHelper helper, BlockPos abs, BlockState state) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = PUMP_GROUND_TOP; dy <= PUMP_GROUND_DEPTH; dy++) {
                    helper.getLevel().setBlockAndUpdate(abs.offset(dx, -dy, dz), state);
                }
            }
        }
    }

    private static void clearGround(GameTestHelper helper, BlockPos abs) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = PUMP_GROUND_TOP; dy <= PUMP_GROUND_DEPTH; dy++) {
                    helper.getLevel().setBlockAndUpdate(abs.offset(dx, -dy, dz), Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static BlockPlaceContext placementContext(Player player, BlockPos pos) {
        return new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(Blocks.STONE), new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }
}
