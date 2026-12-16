package com.hbm.port.machine.fusion;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.material.parts2.Parts2Registration;
import com.hbm.port.material.welded.WeldedPlateRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the fusion stage 2 slice: block properties and registration, the collapsed
 * node positions, the breeder flux arithmetic and its outgasser output, the boiler water/steam
 * conversion, the MHDT plasma efficiency and coolant use, the coupler into a klystron net, the
 * plasma forge recipe table and one exact recipe run, the collector bonus and the NBT round trips.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FusionStage2GameTests {
    private static final String TEMPLATE = "fusion_layout";
    private static final BlockPos CORE = new BlockPos(10, 1, 10);
    private static final BlockPos MACHINE = new BlockPos(3, 1, 3);
    private static final Direction SIDE = Direction.EAST;

    @GameTest(template = TEMPLATE)
    public static void blocksMatchTheOriginal(GameTestHelper helper) {
        Block[] blocks = {
                FusionStage2Registration.FUSION_BREEDER.get(), FusionStage2Registration.FUSION_COLLECTOR.get(),
                FusionStage2Registration.FUSION_BOILER.get(), FusionStage2Registration.FUSION_MHDT.get(),
                FusionStage2Registration.FUSION_COUPLER.get(), FusionStage2Registration.FUSION_PLASMA_FORGE.get()
        };
        for (Block block : blocks) {
            if (block.defaultDestroyTime() != 5F) {
                helper.fail("Fusion stage 2 block hardness is not the original 5: " + block); return;
            }
            if (block.getExplosionResistance() != 60F) {
                helper.fail("Fusion stage 2 block resistance is not the original 60: " + block); return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("Fusion stage 2 block is missing the pickaxe tag: " + block); return;
            }
            if (block.asItem() == Items.AIR) {
                helper.fail("Fusion stage 2 block has no item: " + block); return;
            }
            if (FusionMachineBlock.facing(block.defaultBlockState()) != Direction.NORTH) {
                helper.fail("Fusion stage 2 block has no horizontal facing: " + block); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void blockEntitiesAndMenusAreRegistered(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FusionNodes.clearAll();
        BlockPos pos = helper.absolutePos(MACHINE);
        Block[] blocks = {
                FusionStage2Registration.FUSION_BREEDER.get(), FusionStage2Registration.FUSION_COLLECTOR.get(),
                FusionStage2Registration.FUSION_BOILER.get(), FusionStage2Registration.FUSION_MHDT.get(),
                FusionStage2Registration.FUSION_COUPLER.get(), FusionStage2Registration.FUSION_PLASMA_FORGE.get()
        };
        Class<?>[] expected = {
                FusionBreederEntity.class, FusionCollectorEntity.class, FusionBoilerEntity.class,
                FusionMhdtEntity.class, FusionCouplerEntity.class, FusionPlasmaForgeEntity.class
        };
        for (int i = 0; i < blocks.length; i++) {
            level.setBlock(pos, blocks[i].defaultBlockState().setValue(FusionMachineBlock.FACING, SIDE), Block.UPDATE_ALL);
            if (!expected[i].isInstance(level.getBlockEntity(pos))) {
                helper.fail("Wrong block entity for " + blocks[i] + ": " + level.getBlockEntity(pos)); return;
            }
        }
        if (FusionStage2Registration.FUSION_BREEDER_MENU.get() == null
                || FusionStage2Registration.FUSION_PLASMA_FORGE_MENU.get() == null) {
            helper.fail("The breeder and plasma forge menus are not registered"); return;
        }
        if (!FusionMachineBlock.Machine.BREEDER.hasMenu() || !FusionMachineBlock.Machine.PLASMA_FORGE.hasMenu()
                || FusionMachineBlock.Machine.BOILER.hasMenu() || FusionMachineBlock.Machine.MHDT.hasMenu()) {
            helper.fail("Only the breeder and the plasma forge had a GUI in the original"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nodesKeepTheOriginalHeight(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(MACHINE);
        BlockState state = FusionStage2Registration.FUSION_BOILER.get().defaultBlockState()
                .setValue(FusionMachineBlock.FACING, SIDE);
        BlockPos rear = FusionMachineBlock.rearNode(pos, state);
        if (!rear.equals(pos.relative(SIDE.getOpposite()).above(2))) {
            helper.fail("The rear node is not one cell behind the block at y + 2: " + rear); return;
        }
        if (FusionMachineBlock.lateral(state) != SIDE.getClockWise()) {
            helper.fail("The lateral axis is not the clockwise rotation of the facing"); return;
        }
        BlockPos klystronNode = FusionMachineBlock.lateralNode(pos, state, true);
        BlockPos plasmaNode = FusionMachineBlock.lateralNode(pos, state, false);
        if (!klystronNode.equals(pos.relative(SIDE.getClockWise()).above(2))
                || !plasmaNode.equals(pos.relative(SIDE.getClockWise().getOpposite()).above(2))) {
            helper.fail("The coupler/forge nodes are not one cell to each side at y + 2"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void breederConsumesFluxAndOutputsTheOriginalItem(GameTestHelper helper) {
        FusionBreederEntity breeder = placeBreeder(helper);
        if (breeder == null) return;
        breeder.setItem(FusionBreederEntity.SLOT_INPUT, new ItemStack(Items.POTATO));

        if (breeder.receivesFusionPower()) {
            helper.fail("The breeder claims to use the shared plasma output"); return;
        }
        if (FusionBreederEntity.CAPACITY != 10_000D
                || breeder.tanks[0].getMaxFill() != 16_000 || breeder.tanks[1].getMaxFill() != 16_000) {
            helper.fail("The breeder capacity is not the original 10,000 flux / 2 x 16,000 mB"); return;
        }

        // Exactly the capacity is not enough: the original compares progress > capacity.
        breeder.receiveFusionPower(0L, 10_000D, 0F, 0F, 0F);
        if (breeder.progress != 10_000D || !breeder.getItem(FusionBreederEntity.SLOT_OUTPUT).isEmpty()) {
            helper.fail("The breeder processed at exactly the capacity: " + breeder.progress); return;
        }
        if (!breeder.getItem(FusionBreederEntity.SLOT_INPUT).is(Items.POTATO)) {
            helper.fail("The breeder consumed the input before the capacity was exceeded"); return;
        }

        breeder.receiveFusionPower(0L, 10_000D, 0F, 0F, 0F);
        if (!breeder.getItem(FusionBreederEntity.SLOT_OUTPUT).is(Items.POISONOUS_POTATO)) {
            helper.fail("The breeder did not output the original outgasser result"); return;
        }
        if (!breeder.getItem(FusionBreederEntity.SLOT_INPUT).isEmpty() || breeder.progress != 0D) {
            helper.fail("The breeder did not consume one input and reset the progress"); return;
        }

        // Without flux nothing happens, even with a valid input.
        breeder.setItem(FusionBreederEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        breeder.setItem(FusionBreederEntity.SLOT_INPUT, new ItemStack(Items.POTATO, 2));
        breeder.tick();
        if (breeder.progress != 0D || breeder.getItem(FusionBreederEntity.SLOT_INPUT).getCount() != 2) {
            helper.fail("The breeder processed without neutron flux"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void breederFluidTableKeepsTheOriginalValues(GameTestHelper helper) {
        if (FusionBreederRecipes.DECLARED.size() != 3) {
            helper.fail("The fluid breeder table does not have the original three entries"); return;
        }
        FusionBreederRecipes.Entry gas = FusionBreederRecipes.DECLARED.get(0);
        FusionBreederRecipes.Entry lightOil = FusionBreederRecipes.DECLARED.get(1);
        FusionBreederRecipes.Entry cracked = FusionBreederRecipes.DECLARED.get(2);
        if (!"GAS".equals(gas.inputName()) || gas.inputAmount() != 1_000
                || !"SYNGAS".equals(gas.outputName()) || gas.outputAmount() != 1_000) {
            helper.fail("The GAS -> SYNGAS entry is not the original one"); return;
        }
        if (!"LIGHTOIL".equals(lightOil.inputName()) || !"REFORMGAS".equals(lightOil.outputName())
                || lightOil.inputAmount() != 1_000 || lightOil.outputAmount() != 1_000) {
            helper.fail("The LIGHTOIL -> REFORMGAS entry is not the original one"); return;
        }
        if (!"LIGHTOIL_CRACK".equals(cracked.inputName()) || !"REFORMGAS".equals(cracked.outputName())) {
            helper.fail("The LIGHTOIL_CRACK -> REFORMGAS entry is not the original one"); return;
        }
        // SYNGAS and REFORMGAS are registered fluid types since the fluid-table slice, so all
        // three declared entries resolve with their original 1,000 mB amounts.
        List<FusionBreederRecipes.Recipe> resolved = FusionBreederRecipes.all();
        if (resolved.size() != 3) {
            helper.fail("The fluid breeder resolved " + resolved.size() + " of the three entries"); return;
        }
        for (FusionBreederRecipes.Recipe recipe : resolved) {
            if (recipe.inputAmount() != 1_000 || recipe.outputAmount() != 1_000) {
                helper.fail("A resolved breeder entry changed the original 1,000 mB amounts"); return;
            }
        }
        if (FusionBreederRecipes.getOutput(HbmFluids.GAS) == null
                || FusionBreederRecipes.getOutput(HbmFluids.GAS).output() != HbmFluids.SYNGAS
                || FusionBreederRecipes.getOutput(HbmFluids.LIGHTOIL).output() != HbmFluids.REFORMGAS
                || FusionBreederRecipes.getOutput(HbmFluids.LIGHTOIL_CRACK).output() != HbmFluids.REFORMGAS) {
            helper.fail("The resolved breeder table does not map the three original inputs"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void boilerTurnsWaterIntoSuperhotSteam(GameTestHelper helper) {
        FusionBoilerEntity boiler = placeBoiler(helper);
        if (boiler == null) return;
        if (boiler.tanks[0].getMaxFill() != 32_000 || boiler.tanks[1].getMaxFill() != 32_000
                || boiler.tanks[0].getTankType() != HbmFluids.WATER
                || boiler.tanks[1].getTankType() != HbmFluids.SUPERHOTSTEAM) {
            helper.fail("The boiler tanks are not the original 32,000 mB water/superhot steam pair"); return;
        }
        boiler.tanks[0].setFill(32_000);

        // 200 TU per 1 mB of water, exactly the first FT_Heatable step of water.
        boiler.receiveFusionPower(10_000L, 0D, 0F, 0F, 0F);
        if (boiler.tanks[0].getFill() != 31_950 || boiler.tanks[1].getFill() != 50) {
            helper.fail("10,000 TU did not boil the original 50 mB: "
                    + boiler.tanks[0].getFill() + " / " + boiler.tanks[1].getFill()); return;
        }
        if (boiler.plasmaEnergy != 10_000L) {
            helper.fail("The boiler did not remember the received plasma"); return;
        }
        boiler.tick();
        if (boiler.plasmaEnergySync != 10_000L || boiler.plasmaEnergy != 0L) {
            helper.fail("The boiler plasma sync is not the stage 1 scheme: "
                    + boiler.plasmaEnergySync + " / " + boiler.plasmaEnergy); return;
        }

        // No plasma, no conversion.
        boiler.receiveFusionPower(0L, 0D, 0F, 0F, 0F);
        if (boiler.tanks[0].getFill() != 31_950 || boiler.tanks[1].getFill() != 50) {
            helper.fail("The boiler converted without plasma"); return;
        }

        // The output tank limits the conversion.
        boiler.tanks[1].setFill(31_990);
        boiler.receiveFusionPower(1_000_000L, 0D, 0F, 0F, 0F);
        if (boiler.tanks[1].getFill() != 32_000 || boiler.tanks[0].getFill() != 31_940) {
            helper.fail("The boiler did not clamp the conversion to the steam tank space: "
                    + boiler.tanks[0].getFill() + " / " + boiler.tanks[1].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void mhdtConvertsPlasmaToPower(GameTestHelper helper) {
        FusionMhdtEntity mhdt = placeMhdt(helper);
        if (mhdt == null) return;
        if (FusionMhdtEntity.PLASMA_EFFICIENCY != 1.35D || FusionMhdtEntity.COOLANT_USE != 50
                || FusionMhdtEntity.MINIMUM_PLASMA != 5_000_000L) {
            helper.fail("The MHDT constants are not the original 1.35 / 50 / 5,000,000"); return;
        }
        mhdt.tanks[0].setFill(4_000);

        mhdt.receiveFusionPower(10_000_000L, 0D, 0F, 0F, 0F);
        mhdt.tick();
        if (mhdt.power != 13_500_000L) {
            helper.fail("The MHDT power is not floor(10,000,000 * 1.35) = 13,500,000: " + mhdt.power); return;
        }
        if (mhdt.tanks[0].getFill() != 3_950 || mhdt.tanks[1].getFill() != 50) {
            helper.fail("The MHDT coolant use is not the original 50 mB/tick: "
                    + mhdt.tanks[0].getFill() + " / " + mhdt.tanks[1].getFill()); return;
        }
        if (mhdt.plasmaEnergySync != 10_000_000L || mhdt.plasmaEnergy != 0L) {
            helper.fail("The MHDT did not sync and clear the plasma of the tick"); return;
        }

        // Below the minimum plasma the output is halved.
        mhdt.receiveFusionPower(4_000_000L, 0D, 0F, 0F, 0F);
        mhdt.tick();
        if (mhdt.power != 2_700_000L) {
            helper.fail("The MHDT did not halve the sub-minimum output to 2,700,000: " + mhdt.power); return;
        }

        // Without coolant the plasma is not converted and nothing moves.
        mhdt.power = 123L;
        int hotCoolant = mhdt.tanks[1].getFill();
        mhdt.tanks[0].setFill(0);
        mhdt.receiveFusionPower(10_000_000L, 0D, 0F, 0F, 0F);
        mhdt.tick();
        if (mhdt.power != 123L || mhdt.tanks[1].getFill() != hotCoolant) {
            helper.fail("The MHDT converted plasma without coolant"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void collectorAddsTheOriginalBonusSpeed(GameTestHelper helper) {
        FusionTorusEntity torus = placeTorus(helper);
        if (torus == null) return;
        BlockPos collectorPos = helper.absolutePos(CORE).offset(8, 0, 0);
        helper.getLevel().setBlock(collectorPos, FusionStage2Registration.FUSION_COLLECTOR.get().defaultBlockState()
                .setValue(FusionMachineBlock.FACING, SIDE), Block.UPDATE_ALL);
        if (!(helper.getLevel().getBlockEntity(collectorPos) instanceof FusionCollectorEntity collector)) {
            helper.fail("The collector block entity was not created"); return;
        }
        collector.tick();
        if (!(collector instanceof FusionTorusEntity.IFusionCollectorBonus)) {
            helper.fail("The collector is not registered as a bonus collector"); return;
        }

        preparedTorus(torus);
        torus.klystronEnergy = 750_000L;
        torus.tick();
        if (!torus.didProcess) { helper.fail("The torus did not process with a collector attached"); return; }
        if (Math.abs(torus.bonus - 0.005D) > 1e-9D) {
            helper.fail("One collector did not add the original 0.5 bonus speed: " + torus.bonus); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void couplerFeedsTheKlystronNet(GameTestHelper helper) {
        FusionTorusEntity torus = placeTorus(helper);
        if (torus == null) return;
        torus.tick();

        BlockPos couplerPos = helper.absolutePos(CORE).offset(8, 0, 0);
        // Facing south puts the lateral axis on west, so the klystron node is the torus east node.
        helper.getLevel().setBlock(couplerPos, FusionStage2Registration.FUSION_COUPLER.get().defaultBlockState()
                .setValue(FusionMachineBlock.FACING, Direction.SOUTH), Block.UPDATE_ALL);
        if (!(helper.getLevel().getBlockEntity(couplerPos) instanceof FusionCouplerEntity coupler)) {
            helper.fail("The coupler block entity was not created"); return;
        }
        BlockPos torusNode = FusionLayout.nodePos(torus.getBlockPos(), SIDE);
        coupler.tick();
        if (!coupler.klystronNode().equals(torusNode)) {
            helper.fail("The coupler klystron node is not the torus node: " + coupler.klystronNode()); return;
        }

        coupler.receiveFusionPower(1_000_000L, 0D, 0F, 0F, 0F);
        if (torus.klystronEnergy != 1_000_000L) {
            helper.fail("The coupler did not feed the torus klystron energy: " + torus.klystronEnergy); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void plasmaForgeTableMatchesTheOriginal(GameTestHelper helper) {
        if (FusionForgeRecipes.all().size() != 51) {
            helper.fail("The plasma forge table does not have the fifty-one ported entries (exp1 added 13, recipes2b added 19, oreproc2 added 3): " + FusionForgeRecipes.all().size()); return;
        }
        FusionForgeRecipes.Recipe iron = FusionForgeRecipes.byName("plsm.weldiron");
        if (iron == null || iron.ignitionTemp() != 500_000L || iron.duration() != 50 || iron.power() != 100L
                || iron.inputs().size() != 1 || iron.inputs().get(0).count() != 2 || iron.hasFluidInput()) {
            helper.fail("plsm.weldiron does not match the original 2 cast plates / 50 ticks / 100 HE"); return;
        }
        Item weldedIron = WeldedPlateRegistration.item("plate_welded_iron");
        Item castIron = Parts2Registration.item("plate_cast_iron");
        if (weldedIron == null || castIron == null || !iron.output().is(weldedIron)
                || !iron.inputs().get(0).stack().is(castIron)) {
            helper.fail("plsm.weldiron does not use the ported cast/welded iron plates"); return;
        }
        if (FusionForgeRecipes.byName("plsm.weldtitanium").duration() != 300
                || FusionForgeRecipes.byName("plsm.weldtitanium").power() != 50_000L
                || FusionForgeRecipes.byName("plsm.weldaluminium").duration() != 150
                || FusionForgeRecipes.byName("plsm.weldaluminium").power() != 10_000L
                || FusionForgeRecipes.byName("plsm.weldsteel").power() != 500L
                || FusionForgeRecipes.byName("plsm.weldcopper").power() != 1_000L) {
            helper.fail("The welded plate durations or power values are not the original ones"); return;
        }
        FusionForgeRecipes.Recipe tungsten = FusionForgeRecipes.byName("plsm.weldtungsten");
        if (tungsten.duration() != 600 || tungsten.power() != 250_000L
                || tungsten.inputFluid() != HbmFluids.OXYGEN || tungsten.inputFluidAmount() != 1_000) {
            helper.fail("plsm.weldtungsten does not use the original 600 ticks / 250,000 HE / 1,000 mB oxygen"); return;
        }
        FusionForgeRecipes.Recipe vessel = FusionForgeRecipes.byName("plsm.fusionvessel");
        if (vessel == null || vessel.ignitionTemp() != 3_000_000L || vessel.duration() != 1_200
                || vessel.power() != 2_000_000L || vessel.inputs().size() != 12
                || !vessel.output().is(FusionRegistration.FUSION_TORUS_ITEM.get())) {
            helper.fail("plsm.fusionvessel does not match the original"); return;
        }
        if (FusionForgeRecipes.inGroup(FusionForgeRecipes.GROUP_PLATES).size() != 11) {
            helper.fail("The welded plate autoswitch group is not the eleven ported materials"); return;
        }
        if (FusionForgeRecipes.boosters().size() != 14 || FusionForgeRecipes.maxBooster() != 1_200) {
            helper.fail("The booster table is not the fourteen ported original entries"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void plasmaForgeRunsAnExactRecipe(GameTestHelper helper) {
        FusionPlasmaForgeEntity forge = placeForge(helper);
        if (forge == null) return;
        Item castIron = Parts2Registration.item("plate_cast_iron");
        Item weldedIron = WeldedPlateRegistration.item("plate_welded_iron");
        if (castIron == null || weldedIron == null) { helper.fail("Missing plate items"); return; }

        forge.setItem(FusionPlasmaForgeEntity.SLOT_INPUT_FIRST, new ItemStack(castIron, 2));
        forge.setRecipe("plsm.weldiron");
        forge.power = 10_000L;

        for (int i = 0; i < 50; i++) {
            forge.receiveFusionPower(500_000L, 0D, 0F, 0F, 0F);
            forge.tick();
        }
        if (!forge.getItem(FusionPlasmaForgeEntity.SLOT_OUTPUT).is(weldedIron)) {
            helper.fail("The plasma forge did not produce the welded iron plate"); return;
        }
        if (forge.getItem(FusionPlasmaForgeEntity.SLOT_OUTPUT).getCount() != 1) {
            helper.fail("The plasma forge produced the wrong amount: " + forge.getItem(FusionPlasmaForgeEntity.SLOT_OUTPUT).getCount()); return;
        }
        if (!forge.getItem(FusionPlasmaForgeEntity.SLOT_INPUT_FIRST).isEmpty()) {
            helper.fail("The plasma forge did not consume the two cast plates"); return;
        }
        if (forge.power != 10_000L - 50L * 100L) {
            helper.fail("The plasma forge used the wrong power: " + forge.power); return;
        }
        if (forge.maxPower != 100_000L) {
            helper.fail("The plasma forge buffer floor is not the original 100,000: " + forge.maxPower); return;
        }
        if (forge.plasmaEnergySync != 500_000L) {
            helper.fail("The plasma forge did not sync the ignition plasma"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void plasmaForgeNeedsPlasmaAndBoostsSpeed(GameTestHelper helper) {
        FusionPlasmaForgeEntity forge = placeForge(helper);
        if (forge == null) return;
        Item castIron = Parts2Registration.item("plate_cast_iron");
        forge.setItem(FusionPlasmaForgeEntity.SLOT_INPUT_FIRST, new ItemStack(castIron, 2));
        forge.setRecipe("plsm.weldiron");
        forge.power = 100_000L;

        for (int i = 0; i < 10; i++) forge.tick();
        if (forge.didProcess || forge.progress != 0D) {
            helper.fail("The plasma forge ran without plasma"); return;
        }
        if (forge.getItem(FusionPlasmaForgeEntity.SLOT_INPUT_FIRST).getCount() != 2) {
            helper.fail("The plasma forge consumed input without plasma"); return;
        }

        // Below the recipe ignition temperature nothing runs either.
        for (int i = 0; i < 10; i++) {
            forge.receiveFusionPower(499_999L, 0D, 0F, 0F, 0F);
            forge.tick();
        }
        if (forge.didProcess || forge.progress != 0D) {
            helper.fail("The plasma forge ignited below the 500,000 TU threshold"); return;
        }

        // A booster quadruples the speed: 50 ticks become 13 ticks at 4x.
        forge.setItem(FusionPlasmaForgeEntity.SLOT_BOOSTER, new ItemStack(
                com.hbm.port.material.missing.MissingItemsRegistration.item("powder_at209")));
        int ticks = 0;
        while (forge.getItem(FusionPlasmaForgeEntity.SLOT_OUTPUT).isEmpty() && ticks < 100) {
            forge.receiveFusionPower(500_000L, 0D, 0F, 0F, 0F);
            forge.tick();
            ticks++;
        }
        if (ticks != 13) {
            helper.fail("The 1,200 tick booster did not finish the 50 tick recipe in 13 ticks: " + ticks); return;
        }
        if (forge.maxBooster != 1_200 || forge.booster != 1_200 - 13) {
            helper.fail("The booster lifetime is not the original 1,200 ticks: "
                    + forge.maxBooster + " / " + forge.booster); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nbtRoundTrips(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(MACHINE);

        FusionBreederEntity breeder = new FusionBreederEntity(pos, FusionStage2Registration.FUSION_BREEDER.get().defaultBlockState());
        breeder.setLevel(level);
        breeder.progress = 4_321D;
        breeder.tanks[0].setTankType(HbmFluids.TRITIUM);
        breeder.tanks[0].setFill(1_234);
        breeder.tanks[1].setTankType(HbmFluids.TRITIUM);
        breeder.tanks[1].setFill(4_321);
        breeder.setItem(FusionBreederEntity.SLOT_INPUT, new ItemStack(Items.POTATO, 3));
        CompoundTag tag = breeder.saveWithoutMetadata();

        FusionBreederEntity loaded = new FusionBreederEntity(pos, FusionStage2Registration.FUSION_BREEDER.get().defaultBlockState());
        loaded.setLevel(level);
        loaded.load(tag);
        if (loaded.progress != 4_321D || loaded.tanks[0].getTankType() != HbmFluids.TRITIUM
                || loaded.tanks[0].getFill() != 1_234 || loaded.tanks[1].getFill() != 4_321
                || !loaded.getItem(FusionBreederEntity.SLOT_INPUT).is(Items.POTATO)
                || loaded.getItem(FusionBreederEntity.SLOT_INPUT).getCount() != 3) {
            helper.fail("The breeder NBT did not round trip"); return;
        }

        FusionBoilerEntity boiler = new FusionBoilerEntity(pos, FusionStage2Registration.FUSION_BOILER.get().defaultBlockState());
        boiler.setLevel(level);
        boiler.tanks[0].setFill(12_345);
        boiler.tanks[1].setFill(6_789);
        CompoundTag boilerTag = boiler.saveWithoutMetadata();
        FusionBoilerEntity loadedBoiler = new FusionBoilerEntity(pos, FusionStage2Registration.FUSION_BOILER.get().defaultBlockState());
        loadedBoiler.setLevel(level);
        loadedBoiler.load(boilerTag);
        if (loadedBoiler.tanks[0].getFill() != 12_345 || loadedBoiler.tanks[1].getFill() != 6_789
                || loadedBoiler.tanks[1].getTankType() != HbmFluids.SUPERHOTSTEAM) {
            helper.fail("The boiler NBT did not round trip"); return;
        }

        FusionMhdtEntity mhdt = new FusionMhdtEntity(pos, FusionStage2Registration.FUSION_MHDT.get().defaultBlockState());
        mhdt.setLevel(level);
        mhdt.tanks[0].setFill(1_111);
        mhdt.tanks[1].setFill(2_222);
        CompoundTag mhdtTag = mhdt.saveWithoutMetadata();
        FusionMhdtEntity loadedMhdt = new FusionMhdtEntity(pos, FusionStage2Registration.FUSION_MHDT.get().defaultBlockState());
        loadedMhdt.setLevel(level);
        loadedMhdt.load(mhdtTag);
        if (loadedMhdt.tanks[0].getFill() != 1_111 || loadedMhdt.tanks[1].getFill() != 2_222) {
            helper.fail("The MHDT NBT did not round trip"); return;
        }

        FusionPlasmaForgeEntity forge = new FusionPlasmaForgeEntity(pos, FusionStage2Registration.FUSION_PLASMA_FORGE.get().defaultBlockState());
        forge.setLevel(level);
        forge.power = 1_234_567L;
        forge.maxPower = 8_765_432L;
        forge.booster = 400;
        forge.maxBooster = 600;
        forge.setRecipe("plsm.weldcopper");
        forge.progress = 0.25D;
        forge.inputTank.setTankType(HbmFluids.OXYGEN);
        forge.inputTank.setFill(3_000);
        forge.setItem(FusionPlasmaForgeEntity.SLOT_OUTPUT, new ItemStack(Items.POTATO, 2));
        CompoundTag forgeTag = forge.saveWithoutMetadata();

        FusionPlasmaForgeEntity loadedForge = new FusionPlasmaForgeEntity(pos, FusionStage2Registration.FUSION_PLASMA_FORGE.get().defaultBlockState());
        loadedForge.setLevel(level);
        loadedForge.load(forgeTag);
        if (loadedForge.power != 1_234_567L || loadedForge.maxPower != 8_765_432L
                || loadedForge.booster != 400 || loadedForge.maxBooster != 600
                || !"plsm.weldcopper".equals(loadedForge.recipe) || loadedForge.progress != 0.25D
                || loadedForge.inputTank.getTankType() != HbmFluids.OXYGEN || loadedForge.inputTank.getFill() != 3_000
                || !loadedForge.getItem(FusionPlasmaForgeEntity.SLOT_OUTPUT).is(Items.POTATO)) {
            helper.fail("The plasma forge NBT did not round trip"); return;
        }
        if (loadedForge.getUpdateTag().getLong("power") != 1_234_567L) {
            helper.fail("The plasma forge update tag does not carry the saved state"); return;
        }

        FusionCollectorEntity collector = new FusionCollectorEntity(pos, FusionStage2Registration.FUSION_COLLECTOR.get().defaultBlockState());
        collector.setLevel(level);
        if (collector.saveWithoutMetadata() == null) {
            helper.fail("The collector does not save"); return;
        }
        FusionCouplerEntity coupler = new FusionCouplerEntity(pos, FusionStage2Registration.FUSION_COUPLER.get().defaultBlockState());
        coupler.setLevel(level);
        if (coupler.saveWithoutMetadata() == null) {
            helper.fail("The coupler does not save"); return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static FusionBreederEntity placeBreeder(GameTestHelper helper) {
        return place(helper, FusionStage2Registration.FUSION_BREEDER.get(), FusionBreederEntity.class);
    }

    private static FusionBoilerEntity placeBoiler(GameTestHelper helper) {
        return place(helper, FusionStage2Registration.FUSION_BOILER.get(), FusionBoilerEntity.class);
    }

    private static FusionMhdtEntity placeMhdt(GameTestHelper helper) {
        return place(helper, FusionStage2Registration.FUSION_MHDT.get(), FusionMhdtEntity.class);
    }

    private static FusionPlasmaForgeEntity placeForge(GameTestHelper helper) {
        return place(helper, FusionStage2Registration.FUSION_PLASMA_FORGE.get(), FusionPlasmaForgeEntity.class);
    }

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity> T place(
            GameTestHelper helper, Block block, Class<T> type) {
        FusionNodes.clearAll();
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(MACHINE);
        level.setBlock(pos, block.defaultBlockState().setValue(FusionMachineBlock.FACING, SIDE), Block.UPDATE_ALL);
        if (type.isInstance(level.getBlockEntity(pos))) return type.cast(level.getBlockEntity(pos));
        helper.fail("The block entity was not created for " + block);
        return null;
    }

    /** The stage 1 torus fixture: cooled, half-full power, one full deuterium tank. */
    private static void preparedTorus(FusionTorusEntity torus) {
        torus.temperature = FusionTorusEntity.TEMPERATURE_TARGET;
        torus.coolantTanks[0].setFill(FusionTorusEntity.COOLANT_CAPACITY);
        torus.power = 5_000_000L;
        torus.setRecipe("fus.dd");
        torus.tanks[0].setTankType(HbmFluids.DEUTERIUM);
        torus.tanks[0].setFill(FusionTorusEntity.TANK_CAPACITY);
    }

    private static FusionTorusEntity placeTorus(GameTestHelper helper) {
        FusionNodes.clearAll();
        ServerLevel level = helper.getLevel();
        BlockPos core = helper.absolutePos(CORE);
        level.setBlock(core, FusionRegistration.FUSION_TORUS.get().defaultBlockState(), Block.UPDATE_ALL);
        FusionTorusBlock.buildShell(level, core);
        if (level.getBlockEntity(core) instanceof FusionTorusEntity torus) return torus;
        helper.fail("The fusion torus block entity was not created");
        return null;
    }
}
