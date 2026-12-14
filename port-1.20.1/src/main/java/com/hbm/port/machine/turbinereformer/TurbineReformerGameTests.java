package com.hbm.port.machine.turbinereformer;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the large steam turbine and the catalytic reformer: registration and original
 * block values, multiblock build/dismantle, the exact STEAM conversion, the 5% buffer decay, empty
 * and invalid inputs, the reformer's original recipes and operation gates, the port tables, and the
 * original NBT keys.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class TurbineReformerGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos CORE = new BlockPos(8, 1, 5);

    @GameTest(template = "empty")
    public static void registrationsKeepOriginalValues(GameTestHelper helper) {
        Block turbine = TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get();
        Block reformer = TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER.get();
        if (id(turbine) == null || !id(turbine).equals(new ResourceLocation("hbm", "machine_large_turbine"))) {
            helper.fail("machine_large_turbine is not registered under its original id"); return;
        }
        if (id(reformer) == null || !id(reformer).equals(new ResourceLocation("hbm", "machine_catalytic_reformer"))) {
            helper.fail("machine_catalytic_reformer is not registered under its original id"); return;
        }
        if (turbine.defaultDestroyTime() != 5.0F || turbine.getExplosionResistance() != 10.0F
                || reformer.defaultDestroyTime() != 5.0F || reformer.getExplosionResistance() != 10.0F) {
            helper.fail("Hardness/resistance are not the original 5/10"); return;
        }
        if (TurbineReformerRegistration.catalyticConverter().getMaxStackSize() != 1) {
            helper.fail("catalytic_converter is not limited to one item per stack"); return;
        }
        if (LargeTurbineEntity.MAX_POWER != 100_000_000L || LargeTurbineEntity.INPUT_CAPACITY != 512_000
                || LargeTurbineEntity.OUTPUT_CAPACITY != 10_240_000 || LargeTurbineEntity.EFFICIENCY != 1.0D
                || LargeTurbineEntity.INVENTORY_SIZE != 7) {
            helper.fail("Large turbine constants do not match the original"); return;
        }
        if (ReformerEntity.MAX_POWER != 1_000_000L || ReformerEntity.INPUT_CAPACITY != 64_000
                || ReformerEntity.OUTPUT_CAPACITY != 24_000 || ReformerEntity.POWER_PER_OPERATION != 20_000
                || ReformerEntity.INPUT_PER_OPERATION != 100 || ReformerEntity.INVENTORY_SIZE != 11) {
            helper.fail("Reformer constants do not match the original"); return;
        }
        if (!ForgeRegistries.BLOCK_ENTITY_TYPES.containsKey(new ResourceLocation("hbm", "machine_large_turbine"))
                || !ForgeRegistries.BLOCK_ENTITY_TYPES.containsKey(new ResourceLocation("hbm", "machine_catalytic_reformer"))
                || !ForgeRegistries.MENU_TYPES.containsKey(new ResourceLocation("hbm", "machine_large_turbine"))
                || !ForgeRegistries.MENU_TYPES.containsKey(new ResourceLocation("hbm", "machine_catalytic_reformer"))
                || !ForgeRegistries.RECIPE_TYPES.containsKey(new ResourceLocation("hbm", "reforming"))) {
            helper.fail("Block entity, menu or recipe type registration is missing"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "turbinereformer_layout")
    public static void turbineBuildsAndDismantlesThirtyCells(GameTestHelper helper) {
        LargeTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        if (!java.util.Arrays.equals(LargeTurbineLayout.dimensions(), new int[]{1, 0, 3, 1, 1, 1})
                || LargeTurbineLayout.offset() != 1 || LargeTurbineLayout.VOLUME != 30) {
            helper.fail("Turbine dimensions/offset/volume do not match the original"); return;
        }

        List<BlockPos> occupied = LargeTurbineLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != 30) { helper.fail("Turbine volume is not the original 30 cells: " + occupied.size()); return; }
        int ports = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get())) { helper.fail("Core block missing"); return; }
                continue;
            }
            if (!state.is(TurbineReformerRegistration.MACHINE_LARGE_TURBINE_PART.get())) { helper.fail("Part missing at " + pos); return; }
            if (!LargeTurbinePartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = LargeTurbineLayout.isPort(CORE, FACING, pos);
            if (state.getValue(LargeTurbinePartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getBlockEntity(pos) instanceof LargeTurbinePartEntity port) || port.getFluidCore() != turbine
                        || port.getEnergyHandler() != turbine) {
                    helper.fail("Port part at " + pos + " does not resolve to the turbine core"); return;
                }
                ports++;
            } else if (helper.getBlockEntity(pos) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity"); return;
            }
        }
        if (ports != 3) { helper.fail("Expected three port entities, found " + ports); return; }
        if (turbine.getPorts().size() != 3 || LargeTurbineLayout.blockConnectors(CORE, FACING).size() != 4) {
            helper.fail("Turbine port tables do not match the original tile/block tables"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.relative(FACING)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        if (turbine.isLoaded()) { helper.fail("The removed turbine still reports itself as loaded"); return; }

        turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "turbinereformer_layout")
    public static void turbineConvertsSteamExactly(GameTestHelper helper) {
        LargeTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        setTurbine(turbine, 500, 0, 0L);

        turbine.tick();
        if (turbine.tanks[0].getFill() != 400 || turbine.tanks[1].getFill() != 1 || turbine.tanks[1].getTankType() != HbmFluids.SPENTSTEAM) {
            helper.fail("100 mB steam did not become 1 mB spent steam: steam=" + turbine.tanks[0].getFill()
                    + " spent=" + turbine.tanks[1].getFill()); return;
        }
        if (!turbine.operational || turbine.info[0] != 100 || turbine.info[1] != 1 || turbine.info[2] != 200) {
            helper.fail("The operation info does not report 100 mB in, 1 mB out and 200 HE"); return;
        }
        if (turbine.power != 200L) { helper.fail("The turbine did not buffer exactly 200 HE: " + turbine.power); return; }

        // A full 512,000 mB tank runs ceil(5120 / 5) = 1024 operations: 102,400 mB in, 1,024 mB out, 204,800 HE.
        setTurbine(turbine, LargeTurbineEntity.INPUT_CAPACITY, 0, 0L);
        turbine.tick();
        if (turbine.tanks[0].getFill() != 409_600 || turbine.tanks[1].getFill() != 1_024 || turbine.power != 204_800L) {
            helper.fail("The 20% operation cap is not the original one: steam=" + turbine.tanks[0].getFill()
                    + " spent=" + turbine.tanks[1].getFill() + " power=" + turbine.power); return;
        }

        // The buffer loses 5% per tick before the new power is added.
        setTurbine(turbine, 500, 0, 1_000L);
        turbine.tick();
        if (turbine.power != 1_150L) { helper.fail("The 5% buffer decay did not run before generation: " + turbine.power); return; }

        // A full spent steam tank allows no operation.
        setTurbine(turbine, 500, LargeTurbineEntity.OUTPUT_CAPACITY, 0L);
        turbine.tick();
        if (turbine.tanks[0].getFill() != 500 || turbine.power != 0L || turbine.operational) {
            helper.fail("A full spent steam tank still consumed steam"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "turbinereformer_layout")
    public static void turbineEmptyOrInvalidInputProducesNothing(GameTestHelper helper) {
        LargeTurbineEntity turbine = buildTurbine(helper, CORE, FACING);
        if (turbine == null) { helper.fail("Turbine core was not created"); return; }
        setTurbine(turbine, 0, 0, 0L);

        for (int tick = 0; tick < 5; tick++) turbine.tick();
        if (turbine.tanks[1].getFill() != 0 || turbine.power != 0L) {
            helper.fail("An empty steam tank produced power or spent steam"); return;
        }

        turbine.tanks[0].setTankType(HbmFluids.WATER);
        turbine.tanks[0].setFill(1_000);
        turbine.tanks[1].setFill(5);
        turbine.tick();
        if (turbine.tanks[1].getTankType() != HbmFluids.NONE || turbine.tanks[1].getFill() != 0
                || turbine.tanks[0].getFill() != 1_000 || turbine.power != 0L) {
            helper.fail("A non-coolable input produced spent steam or power"); return;
        }

        // HOTSTEAM cools into STEAM with 1 mB -> 10 mB and 2 HE, so it is a valid turbine input.
        setTurbine(turbine, 0, 0, 0L);
        turbine.tanks[0].setTankType(HbmFluids.HOTSTEAM);
        turbine.tanks[0].setFill(5);
        turbine.tick();
        if (turbine.tanks[0].getFill() != 4 || turbine.tanks[1].getFill() != 10 || turbine.tanks[1].getTankType() != HbmFluids.STEAM
                || turbine.power != 2L) {
            helper.fail("HOTSTEAM did not use its original 1 -> 10 / 2 HE step"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void turbineRotorUsesOriginalAcceleration(GameTestHelper helper) {
        LargeTurbineEntity turbine = new LargeTurbineEntity(BlockPos.ZERO,
                TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get().defaultBlockState());
        turbine.shouldTurn = true;
        float desync = turbine.audioDesync;

        turbine.tickClientAnimation();
        float first = 0.075F + desync;
        if (turbine.lastRotor != 0F || turbine.rotor != 0F || Math.abs(turbine.fanAcceleration - first) > 1.0E-6F) {
            helper.fail("The first rotor tick did not advance by the previous zero acceleration and set 0.075 + desync: "
                    + turbine.rotor + "/" + turbine.fanAcceleration); return;
        }
        turbine.tickClientAnimation();
        float second = first + 0.075F + desync;
        if (turbine.lastRotor != 0F || Math.abs(turbine.rotor - first) > 1.0E-6F
                || Math.abs(turbine.fanAcceleration - second) > 1.0E-6F) {
            helper.fail("The second rotor tick did not advance by the first acceleration: " + turbine.rotor); return;
        }
        for (int tick = 2; tick < 400; tick++) turbine.tickClientAnimation();
        if (turbine.fanAcceleration != 15F || turbine.getTurbineSpeed() != 1F) {
            helper.fail("The rotor did not accelerate to the original cap of 15"); return;
        }

        turbine.shouldTurn = false;
        for (int tick = 0; tick < 10; tick++) turbine.tickClientAnimation();
        if (Math.abs(turbine.fanAcceleration - 14F) > 1.0E-4F) {
            helper.fail("The rotor did not decelerate by 0.1 per tick: " + turbine.fanAcceleration); return;
        }
        for (int tick = 0; tick < 200; tick++) turbine.tickClientAnimation();
        if (turbine.fanAcceleration != 0F) { helper.fail("The rotor did not stop at zero"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void turbineSavesOriginalKeys(GameTestHelper helper) {
        LargeTurbineEntity turbine = new LargeTurbineEntity(BlockPos.ZERO,
                TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get().defaultBlockState());
        turbine.tanks[0].setFill(123_456);
        turbine.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        turbine.tanks[1].setFill(654_321);
        turbine.power = 777L;

        CompoundTag saved = turbine.saveWithFullMetadata();
        if (saved.getInt("water") != 123_456 || saved.getInt("water_max") != LargeTurbineEntity.INPUT_CAPACITY
                || saved.getInt("water_type") != HbmFluids.STEAM.getId()
                || saved.getInt("steam") != 654_321 || saved.getInt("steam_max") != LargeTurbineEntity.OUTPUT_CAPACITY
                || saved.getInt("steam_type") != HbmFluids.SPENTSTEAM.getId() || saved.getLong("power") != 777L) {
            helper.fail("Turbine NBT does not use the original water/steam/power keys"); return;
        }

        LargeTurbineEntity loaded = new LargeTurbineEntity(BlockPos.ZERO,
                TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.tanks[0].getTankType() != HbmFluids.STEAM || loaded.tanks[0].getFill() != 123_456
                || loaded.tanks[0].getMaxFill() != LargeTurbineEntity.INPUT_CAPACITY
                || loaded.tanks[1].getTankType() != HbmFluids.SPENTSTEAM || loaded.tanks[1].getFill() != 654_321
                || loaded.tanks[1].getMaxFill() != LargeTurbineEntity.OUTPUT_CAPACITY || loaded.power != 777L) {
            helper.fail("Turbine data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void portsMatchOriginalTables(GameTestHelper helper) {
        BlockPos core = BlockPos.ZERO;
        Direction facing = Direction.SOUTH;
        List<LargeTurbineLayout.Port> turbinePorts = LargeTurbineLayout.ports(core, facing);
        if (!turbinePorts.equals(List.of(
                new LargeTurbineLayout.Port(core.relative(Direction.WEST), Direction.WEST),
                new LargeTurbineLayout.Port(core.relative(Direction.EAST), Direction.EAST),
                new LargeTurbineLayout.Port(core.relative(facing), facing)))) {
            helper.fail("Large turbine ports are not the original front/lateral trio"); return;
        }

        List<ReformerLayout.Port> reformerPorts = ReformerLayout.ports(core, facing);
        if (!reformerPorts.equals(List.of(
                new ReformerLayout.Port(core.offset(-1, 0, 1), facing),
                new ReformerLayout.Port(core.offset(1, 0, 1), facing),
                new ReformerLayout.Port(core.offset(-1, 0, -1), facing.getOpposite()),
                new ReformerLayout.Port(core.offset(1, 0, -1), facing.getOpposite()),
                new ReformerLayout.Port(core.offset(-2, 0, 0), Direction.WEST),
                new ReformerLayout.Port(core.offset(2, 0, 0), Direction.EAST)))) {
            helper.fail("Reformer ports are not the original six tile cells"); return;
        }
        if (ReformerLayout.blockConnectors(core, facing).size() != 6) {
            helper.fail("The reformer block connector table is not the original six cells"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "turbinereformer_layout")
    public static void reformerBuildsAndDismantlesEightyFiveCells(GameTestHelper helper) {
        ReformerEntity reformer = buildReformer(helper, CORE, FACING);
        if (reformer == null) { helper.fail("Reformer core was not created"); return; }
        if (!java.util.Arrays.equals(ReformerLayout.dimensions(), new int[]{2, 0, 1, 1, 2, 2})
                || ReformerLayout.offset() != 1 || ReformerLayout.VOLUME != 85) {
            helper.fail("Reformer dimensions/offset/volume do not match the original"); return;
        }

        BlockPos anchor = CORE.relative(FACING);
        List<BlockPos> occupied = ReformerLayout.occupiedPositions(CORE, anchor, FACING);
        if (occupied.size() != 85) { helper.fail("Reformer volume is not the original 85 cells: " + occupied.size()); return; }
        int ports = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER.get())) { helper.fail("Core block missing"); return; }
                continue;
            }
            if (!state.is(TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER_PART.get())) { helper.fail("Part missing at " + pos); return; }
            if (!ReformerPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = ReformerLayout.isPort(CORE, FACING, pos);
            if (state.getValue(ReformerPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getBlockEntity(pos) instanceof ReformerPartEntity port) || port.getFluidCore() != reformer
                        || port.getEnergyHandler() != reformer) {
                    helper.fail("Port part at " + pos + " does not resolve to the reformer core"); return;
                }
                ports++;
            }
        }
        if (ports != 6) { helper.fail("Expected six port entities, found " + ports); return; }

        helper.getLevel().destroyBlock(helper.absolutePos(anchor.above(4)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        reformer = buildReformer(helper, CORE, FACING);
        if (reformer == null) { helper.fail("Reformer core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "turbinereformer_layout")
    public static void reformerRunsOneExactNaphthaOperation(GameTestHelper helper) {
        ReformerEntity reformer = buildReformer(helper, CORE, FACING);
        if (reformer == null) { helper.fail("Reformer core was not created"); return; }
        reformer.tanks[0].setTankType(HbmFluids.NAPHTHA);
        reformer.tanks[0].setFill(1_000);
        reformer.power = 100_000L;
        reformer.setItem(ReformerEntity.SLOT_CATALYST,
                new ItemStack(TurbineReformerRegistration.catalyticConverter()));

        reformer.tick();
        if (reformer.tanks[0].getFill() != 900) { helper.fail("The reformer did not consume 100 mB: " + reformer.tanks[0].getFill()); return; }
        if (reformer.tanks[1].getTankType() != HbmFluids.REFORMATE || reformer.tanks[1].getFill() != 50
                || reformer.tanks[2].getTankType() != HbmFluids.PETROLEUM || reformer.tanks[2].getFill() != 15
                || reformer.tanks[3].getTankType() != HbmFluids.HYDROGEN || reformer.tanks[3].getFill() != 10) {
            helper.fail("NAPHTHA did not reform into the original 50/15/10: " + reformer.tanks[1].getFill()
                    + "/" + reformer.tanks[2].getFill() + "/" + reformer.tanks[3].getFill()); return;
        }
        if (reformer.power != 80_000L || !reformer.active) {
            helper.fail("The operation did not cost exactly 20,000 HE: " + reformer.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reformerLoadsAllNineOriginalRecipes(GameTestHelper helper) {
        List<ReformingRecipe> loaded = ReformingRecipes.all(helper.getLevel());
        if (loaded.size() != 9) { helper.fail(loaded.size() + " hbm:reforming recipes are loaded instead of 9"); return; }
        checkRecipe(helper, HbmFluids.HEATINGOIL, HbmFluids.NAPHTHA, 50, HbmFluids.PETROLEUM, 15, HbmFluids.HYDROGEN, 10);
        checkRecipe(helper, HbmFluids.NAPHTHA, HbmFluids.REFORMATE, 50, HbmFluids.PETROLEUM, 15, HbmFluids.HYDROGEN, 10);
        checkRecipe(helper, HbmFluids.NAPHTHA_CRACK, HbmFluids.REFORMATE, 50, HbmFluids.AROMATICS, 10, HbmFluids.HYDROGEN, 5);
        checkRecipe(helper, HbmFluids.NAPHTHA_COKER, HbmFluids.REFORMATE, 50, HbmFluids.REFORMGAS, 10, HbmFluids.HYDROGEN, 5);
        checkRecipe(helper, HbmFluids.LIGHTOIL, HbmFluids.AROMATICS, 50, HbmFluids.REFORMGAS, 10, HbmFluids.HYDROGEN, 15);
        checkRecipe(helper, HbmFluids.LIGHTOIL_CRACK, HbmFluids.AROMATICS, 50, HbmFluids.REFORMGAS, 5, HbmFluids.HYDROGEN, 20);
        checkRecipe(helper, HbmFluids.PETROLEUM, HbmFluids.UNSATURATEDS, 85, HbmFluids.REFORMGAS, 10, HbmFluids.HYDROGEN, 5);
        checkRecipe(helper, HbmFluids.SOURGAS, HbmFluids.SULFURIC_ACID, 75, HbmFluids.PETROLEUM, 10, HbmFluids.HYDROGEN, 15);
        checkRecipe(helper, HbmFluids.CHOLESTEROL, HbmFluids.ESTRADIOL, 50, HbmFluids.REFORMGAS, 35, HbmFluids.HYDROGEN, 15);
        helper.succeed();
    }

    private static void checkRecipe(GameTestHelper helper, HbmFluid input, HbmFluid out1, int amount1,
                                    HbmFluid out2, int amount2, HbmFluid out3, int amount3) {
        ReformingRecipe recipe = ReformingRecipes.find(helper.getLevel(), input);
        if (recipe == null) { helper.fail("No reforming recipe for " + input.getName()); return; }
        if (recipe.output1().fluid() != out1 || recipe.output1().amount() != amount1
                || recipe.output2().fluid() != out2 || recipe.output2().amount() != amount2
                || recipe.output3().fluid() != out3 || recipe.output3().amount() != amount3) {
            helper.fail("Reforming recipe " + input.getName() + " does not keep the original outputs");
        }
    }

    @GameTest(template = "turbinereformer_layout")
    public static void reformerGatesNeedPowerCatalystAndSpace(GameTestHelper helper) {
        ReformerEntity reformer = buildReformer(helper, CORE, FACING);
        if (reformer == null) { helper.fail("Reformer core was not created"); return; }
        reformer.tanks[0].setTankType(HbmFluids.NAPHTHA);
        reformer.tanks[0].setFill(1_000);
        reformer.power = 100_000L;

        reformer.tick();
        if (reformer.tanks[0].getFill() != 1_000 || reformer.tanks[1].getFill() != 0) {
            helper.fail("The reformer ran without a catalytic converter"); return;
        }
        if (reformer.tanks[1].getTankType() != HbmFluids.REFORMATE || reformer.tanks[2].getTankType() != HbmFluids.PETROLEUM
                || reformer.tanks[3].getTankType() != HbmFluids.HYDROGEN) {
            helper.fail("The output tanks are not retyped without a catalyst"); return;
        }

        reformer.setItem(ReformerEntity.SLOT_CATALYST,
                new ItemStack(TurbineReformerRegistration.catalyticConverter()));
        reformer.power = 19_999L;
        reformer.tick();
        if (reformer.tanks[0].getFill() != 1_000 || reformer.power != 19_999L) {
            helper.fail("The reformer ran below 20,000 HE"); return;
        }

        reformer.power = 100_000L;
        reformer.tanks[1].setFill(ReformerEntity.OUTPUT_CAPACITY);
        reformer.tick();
        if (reformer.tanks[0].getFill() != 1_000 || reformer.power != 100_000L) {
            helper.fail("The reformer ran with a full reformate tank"); return;
        }

        reformer.tanks[1].setFill(ReformerEntity.OUTPUT_CAPACITY - 50);
        reformer.tick();
        if (reformer.tanks[0].getFill() != 900 || reformer.tanks[1].getFill() != ReformerEntity.OUTPUT_CAPACITY) {
            helper.fail("The reformer did not run with exactly 50 mB of room"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "turbinereformer_layout")
    public static void reformerNoFluidVoidsOutputs(GameTestHelper helper) {
        ReformerEntity reformer = buildReformer(helper, CORE, FACING);
        if (reformer == null) { helper.fail("Reformer core was not created"); return; }
        reformer.tanks[0].setTankType(HbmFluids.NONE);
        reformer.tanks[1].setFill(1_000);
        reformer.tanks[1].setTankType(HbmFluids.REFORMATE);
        reformer.power = 100_000L;
        reformer.setItem(ReformerEntity.SLOT_CATALYST,
                new ItemStack(TurbineReformerRegistration.catalyticConverter()));

        reformer.tick();
        if (reformer.tanks[1].getTankType() != HbmFluids.NONE || reformer.tanks[1].getFill() != 0
                || reformer.tanks[2].getTankType() != HbmFluids.NONE || reformer.tanks[3].getTankType() != HbmFluids.NONE
                || reformer.power != 100_000L || reformer.active) {
            helper.fail("An empty input tank still produced output"); return;
        }

        // WATER has no reforming recipe, so the outputs stay voided even with input present.
        reformer.tanks[0].setTankType(HbmFluids.WATER);
        reformer.tanks[0].setFill(1_000);
        reformer.tick();
        if (reformer.tanks[0].getFill() != 1_000 || reformer.power != 100_000L || reformer.active) {
            helper.fail("A fluid without a reforming recipe was consumed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void reformerSavesOriginalKeys(GameTestHelper helper) {
        ReformerEntity reformer = new ReformerEntity(BlockPos.ZERO,
                TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER.get().defaultBlockState());
        reformer.power = 654_321L;
        reformer.tanks[0].setTankType(HbmFluids.NAPHTHA);
        reformer.tanks[0].setFill(12_345);
        reformer.tanks[1].setFill(1_111);
        reformer.tanks[2].setFill(2_222);
        reformer.tanks[3].setFill(3_333);
        reformer.setItem(ReformerEntity.SLOT_CATALYST,
                new ItemStack(TurbineReformerRegistration.catalyticConverter()));

        CompoundTag saved = reformer.saveWithFullMetadata();
        if (saved.getLong("power") != 654_321L || saved.getInt("input") != 12_345
                || saved.getInt("input_max") != ReformerEntity.INPUT_CAPACITY || saved.getInt("o1") != 1_111
                || saved.getInt("o2") != 2_222 || saved.getInt("o3") != 3_333
                || saved.getInt("o1_max") != ReformerEntity.OUTPUT_CAPACITY) {
            helper.fail("Reformer NBT does not use the original power/input/o1/o2/o3 keys"); return;
        }

        ReformerEntity loaded = new ReformerEntity(BlockPos.ZERO,
                TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 654_321L || loaded.tanks[0].getTankType() != HbmFluids.NAPHTHA
                || loaded.tanks[0].getFill() != 12_345 || loaded.tanks[1].getFill() != 1_111
                || loaded.tanks[2].getFill() != 2_222 || loaded.tanks[3].getFill() != 3_333
                || loaded.getItem(ReformerEntity.SLOT_CATALYST).getItem() != TurbineReformerRegistration.catalyticConverter()) {
            helper.fail("Reformer data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    private static ResourceLocation id(Block block) {
        return ForgeRegistries.BLOCKS.getKey(block);
    }

    private static LargeTurbineEntity buildTurbine(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, LargeTurbineLayout.OFFSET);
        BlockState state = TurbineReformerRegistration.MACHINE_LARGE_TURBINE.get().defaultBlockState()
                .setValue(LargeTurbineBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((LargeTurbineBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof LargeTurbineEntity turbine ? turbine : null;
    }

    private static ReformerEntity buildReformer(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, ReformerLayout.OFFSET);
        BlockState state = TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER.get().defaultBlockState()
                .setValue(ReformerBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((ReformerBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof ReformerEntity reformer ? reformer : null;
    }

    private static void setTurbine(LargeTurbineEntity turbine, int steam, int spent, long power) {
        turbine.tanks[0].setTankType(HbmFluids.STEAM);
        turbine.tanks[0].setFill(steam);
        turbine.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        turbine.tanks[1].setFill(spent);
        turbine.power = power;
        turbine.operational = false;
    }
}
