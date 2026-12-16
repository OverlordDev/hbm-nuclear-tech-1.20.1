package com.hbm.port.machine.electrolyser;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FT_Combustible.FuelGrade;
import com.hbm.port.api.fluid.trait.FT_Corrosive;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FT_Polluting;
import com.hbm.port.api.fluid.trait.FluidTrait;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous_ART;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the electrolyser slice: the exact {@code {0, 0, 5, 5, 1, 3}} multiblock and
 * its 157 cells, the sixteen original port definitions, the 2,000 mB water to 200 mB hydrogen +
 * 200 mB oxygen operation at 10,000 HE per tick, every stop condition, the upgrade formulas, the
 * original NBT keys, both port networks, the fourteen-slot fluid menu and the data-only metal
 * recipe type.
 *
 * <p>The template is the 21 x 16 x 21 all-air {@code electrolyser_layout}. The core sits at
 * relative (10, 8, 10) with the front anchor five blocks south at (10, 8, 15); the body then
 * occupies y 8..11 and z 5..15, so the front ducts and the whole structure stay inside the
 * template. Ticks are driven directly on the block entity so the per-tick operation cost is
 * deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ElectrolyserGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos CORE = new BlockPos(10, 8, 10);

    @GameTest(template = "electrolyser_layout")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        BlockState machine = ElectrolyserRegistration.MACHINE_ELECTROLYSER.get().defaultBlockState();
        BlockState part = ElectrolyserRegistration.MACHINE_ELECTROLYSER_PART.get().defaultBlockState();

        if (machine.getBlock().defaultDestroyTime() != 10.0F || part.getBlock().defaultDestroyTime() != 10.0F) {
            helper.fail("Electrolyser blocks do not keep the original hardness 10"); return;
        }
        if (machine.getBlock().getExplosionResistance() != 20.0F || part.getBlock().getExplosionResistance() != 20.0F) {
            helper.fail("Electrolyser blocks do not keep the original blast resistance 20"); return;
        }
        if (!machine.is(BlockTags.MINEABLE_WITH_PICKAXE) || !part.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Electrolyser blocks are not in the pickaxe tag"); return;
        }
        if (!part.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible part carries a loot table"); return;
        }
        if (!machine.getBlock().getDescriptionId().equals("block.hbm.machine_electrolyser")) {
            helper.fail("The electrolyser does not use the block.hbm.machine_electrolyser key"); return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), ElectrolyserRegistration.MACHINE_ELECTROLYSER.get());
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        if (drops.size() != 1 || !drops.get(0).is(ElectrolyserRegistration.MACHINE_ELECTROLYSER_ITEM.get())) {
            helper.fail("machine_electrolyser does not drop itself exactly once"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fluidsKeepOriginalValues(GameTestHelper helper) {
        if (HbmFluids.HYDROGEN.getId() != 14 || HbmFluids.OXYGEN.getId() != 15 || HbmFluids.NITRIC_ACID.getId() != 16) {
            helper.fail("The electrolyser fluids were not appended as ids 14/15/16"); return;
        }
        if (HbmFluids.HYDROGEN.getColor() != 0x4286F4 || HbmFluids.OXYGEN.getColor() != 0x98BDF9
                || HbmFluids.NITRIC_ACID.getColor() != 0xBB7A1E) {
            helper.fail("Electrolyser fluid colours differ from the original table"); return;
        }
        if (HbmFluids.HYDROGEN.getTemperature() != -260 || HbmFluids.OXYGEN.getTemperature() != -100
                || HbmFluids.NITRIC_ACID.getTemperature() != HbmFluid.ROOM_TEMPERATURE) {
            helper.fail("Electrolyser fluid temperatures differ from the original table"); return;
        }
        if (!HbmFluids.HYDROGEN.getUnlocalizedName().equals("hbmfluid.hydrogen")
                || !HbmFluids.OXYGEN.getUnlocalizedName().equals("hbmfluid.oxygen")
                || !HbmFluids.NITRIC_ACID.getUnlocalizedName().equals("hbmfluid.nitric_acid")) {
            helper.fail("Electrolyser fluids do not use the original hbmfluid.* keys"); return;
        }

        expectTraitSet(helper, HbmFluids.HYDROGEN, FT_Flammable.class, FT_Combustible.class, FT_Liquid.class, FT_Gaseous_ART.class);
        expectTraitSet(helper, HbmFluids.OXYGEN, FT_Liquid.class, FT_Gaseous_ART.class);
        expectTraitSet(helper, HbmFluids.NITRIC_ACID, FT_Liquid.class, FT_Corrosive.class, FT_Polluting.class);

        FT_Flammable hydrogen = HbmFluids.HYDROGEN.getTrait(FT_Flammable.class);
        if (hydrogen == null || hydrogen.getHeatEnergy() != 5_000L) {
            helper.fail("HYDROGEN does not keep the original 5,000 flammable energy"); return;
        }
        FT_Combustible combustible = HbmFluids.HYDROGEN.getTrait(FT_Combustible.class);
        if (combustible == null || combustible.getGrade() != FuelGrade.HIGH || combustible.getCombustionEnergy() != 10_000L) {
            helper.fail("HYDROGEN does not keep the original HIGH/10,000 combustion value"); return;
        }
        FT_Corrosive corrosive = HbmFluids.NITRIC_ACID.getTrait(FT_Corrosive.class);
        if (corrosive == null || corrosive.getRating() != 60) {
            helper.fail("NITRIC_ACID does not keep the original corrosive rating 60"); return;
        }
        FT_Polluting polluting = HbmFluids.NITRIC_ACID.getTrait(FT_Polluting.class);
        Float poison = polluting == null ? null : polluting.releaseMap.get(PollutionType.POISON);
        if (poison == null || Float.compare(poison, 0.0005F) != 0 || !polluting.burnMap.isEmpty()) {
            helper.fail("NITRIC_ACID does not keep the original extreme poison release"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(ElectrolyserLayout.DIMENSIONS, new int[]{0, 0, 5, 5, 1, 3}) || ElectrolyserLayout.OFFSET != 5) {
            helper.fail("The electrolyser dimensions or placement offset differ from MachineElectrolyser"); return;
        }
        if (!Arrays.equals(ElectrolyserLayout.rotate(ElectrolyserLayout.DIMENSIONS, Direction.EAST), new int[]{0, 0, 3, 1, 5, 5})
                || !Arrays.equals(ElectrolyserLayout.rotate(ElectrolyserLayout.DIMENSIONS, Direction.NORTH), new int[]{0, 0, 5, 5, 3, 1})
                || !Arrays.equals(ElectrolyserLayout.rotate(ElectrolyserLayout.DIMENSIONS, Direction.WEST), new int[]{0, 0, 1, 3, 5, 5})) {
            helper.fail("The dimension rotation differs from MultiblockHandlerXR.rotate"); return;
        }

        List<BlockPos> occupied = ElectrolyserLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != ElectrolyserLayout.VOLUME) {
            helper.fail("The electrolyser footprint is " + occupied.size() + " instead of " + ElectrolyserLayout.VOLUME); return;
        }
        List<BlockPos> east = ElectrolyserLayout.occupiedPositions(CORE, Direction.EAST);
        if (east.size() != ElectrolyserLayout.VOLUME || !east.contains(CORE.offset(-5, 0, 0))
                || !east.contains(CORE.offset(5, 0, 0)) || !east.contains(CORE.offset(0, 0, -3))) {
            helper.fail("The east-facing footprint is not the rotated 11 x 5 body"); return;
        }
        if (!ElectrolyserLayout.ports(CORE, Direction.EAST).get(0).pos().equals(CORE.offset(-5, 0, 0))
                || ElectrolyserLayout.ports(CORE, Direction.EAST).get(0).side() != Direction.WEST) {
            helper.fail("The east-facing port rotation differs from BlockDummyable.rotatePorts"); return;
        }
        List<ElectrolyserLayout.Port> portList = ElectrolyserLayout.ports(CORE, FACING);
        if (portList.size() != 16) { helper.fail("The port table has " + portList.size() + " entries instead of 16"); return; }
        if (!portList.get(0).pos().equals(CORE.offset(0, 0, -5)) || portList.get(0).side() != Direction.NORTH
                || !portList.get(3).pos().equals(CORE.offset(0, 0, 5)) || portList.get(3).side() != Direction.SOUTH
                || !portList.get(6).pos().equals(CORE.offset(1, 0, -4)) || portList.get(6).side() != Direction.EAST
                || !portList.get(11).pos().equals(CORE.offset(-3, 0, -4)) || portList.get(11).side() != Direction.WEST) {
            helper.fail("The port table differs from MachineElectrolyser.getAllPorts"); return;
        }
        List<BlockPos> portCells = ElectrolyserLayout.portCells(CORE, FACING);
        if (portCells.size() != ElectrolyserLayout.BODY_PORT_COUNT) {
            helper.fail("The body carries " + portCells.size() + " port cells instead of " + ElectrolyserLayout.BODY_PORT_COUNT); return;
        }

        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created at " + CORE); return; }

        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(ElectrolyserRegistration.MACHINE_ELECTROLYSER.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(ElectrolyserRegistration.MACHINE_ELECTROLYSER_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!ElectrolyserPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = portCells.contains(pos);
            if (state.getValue(ElectrolyserPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort && !(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ElectrolyserPartEntity)) {
                helper.fail("Port part at " + pos + " has no proxy entity"); return;
            }
            if (!shouldBePort && helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }

        List<ElectrolyserLayout.Port> actual = electrolyser.getPorts();
        if (actual.size() != 16) { helper.fail("getPorts returned " + actual.size() + " entries"); return; }
        for (int i = 0; i < 16; i++) {
            ElectrolyserLayout.Port expected = portList.get(i);
            ElectrolyserLayout.Port found = actual.get(i);
            if (!found.pos().equals(helper.absolutePos(expected.pos())) || found.side() != expected.side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above()), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not rebuilt"); return; }
        for (BlockPos pos : occupied) {
            BlockState rebuilt = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE) ? !rebuilt.is(ElectrolyserRegistration.MACHINE_ELECTROLYSER.get())
                    : !rebuilt.is(ElectrolyserRegistration.MACHINE_ELECTROLYSER_PART.get())) {
                helper.fail("The rebuild did not restore " + pos + ": " + rebuilt); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void waterRecipeKeepsOriginalAmountsAndSkipsMissingFluids(GameTestHelper helper) {
        ElectrolyserFluidRecipe water = ElectrolyserFluidRecipe.find(helper.getLevel(), HbmFluids.WATER);
        if (water == null) { helper.fail("No hbm:electrolyser_fluid recipe for WATER was loaded"); return; }
        if (water.inputAmount() != 2_000 || water.duration() != 10) {
            helper.fail("The water recipe is not 2,000 mB over 10 ticks"); return;
        }
        if (water.output1().fluid() != HbmFluids.HYDROGEN || water.output1().amount() != 200
                || water.output2().fluid() != HbmFluids.OXYGEN || water.output2().amount() != 200) {
            helper.fail("The water recipe is not 200 mB hydrogen + 200 mB oxygen"); return;
        }
        if (!water.byproducts().isEmpty()) { helper.fail("The water recipe invented item by-products"); return; }

        // The seven fluids are registered types since the fluid-table slice; none of them has an
        // electrolyser fluid recipe, only the single WATER recipe is loaded.
        for (String skipped : new String[]{"HEAVYWATER", "VITRIOL", "SLOP", "REDMUD", "ALUMINA", "POTASSIUM_CHLORIDE", "CALCIUM_CHLORIDE"}) {
            if (ElectrolyserFluidRecipe.find(helper.getLevel(), HbmFluids.fromName(skipped)) != null) {
                helper.fail("A fluid electrolysis recipe was invented for " + skipped); return;
            }
        }
        if (ElectrolyserFluidRecipe.find(helper.getLevel(), HbmFluids.OIL) != null) {
            helper.fail("A fluid electrolysis recipe was invented for OIL"); return;
        }
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(ElectrolyserRegistration.ELECTROLYSER_FLUID_TYPE.get()).size() != 1) {
            helper.fail("More than the single water fluid recipe is loaded"); return;
        }
        // bedrock1 slice: the 18 bedrock-ore metal entries; bedrock2 slice adds the 18 crystal
        // entries and enables the metal branch (see metalBranchProcessesCrystals).
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(ElectrolyserRegistration.ELECTROLYSER_METAL_TYPE.get()).size() != 36) {
            helper.fail("The metal table is not 36 entries (18 bedrock + 18 crystal)"); return;
        }
        if (ElectrolyserMetalRecipe.find(helper.getLevel(), new ItemStack(HbmPort.INGOT_STEEL.get())) != null) {
            helper.fail("A crystal metal recipe was invented for steel"); return;
        }

        ResourceLocation fluidType = net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.getKey(ElectrolyserRegistration.ELECTROLYSER_FLUID_TYPE.get());
        ResourceLocation metalType = net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.getKey(ElectrolyserRegistration.ELECTROLYSER_METAL_TYPE.get());
        if (fluidType == null || !fluidType.equals(new ResourceLocation(HbmPort.MOD_ID, "electrolyser_fluid"))
                || metalType == null || !metalType.equals(new ResourceLocation(HbmPort.MOD_ID, "electrolyser_metal"))) {
            helper.fail("The recipe types are not registered as hbm:electrolyser_fluid/hbm:electrolyser_metal"); return;
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, "electrolyser_fluid/water")).isEmpty()) {
            helper.fail("The ported water recipe is not in the recipe manager"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void waterElectrolysisProducesExactHydrogenAndOxygen(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.tanks[0].setFill(2_000);
        electrolyser.power = 100_000L;

        for (int tick = 0; tick < 9; tick++) electrolyser.tick();
        if (electrolyser.progressFluid != 9 || electrolyser.power != 10_000L || electrolyser.tanks[0].getFill() != 2_000
                || electrolyser.tanks[1].getFill() != 0 || electrolyser.tanks[2].getFill() != 0) {
            helper.fail("Nine ticks did not cost 90,000 HE with no output: progress=" + electrolyser.progressFluid
                    + " power=" + electrolyser.power + " water=" + electrolyser.tanks[0].getFill()); return;
        }
        electrolyser.tick();
        if (electrolyser.progressFluid != 0 || electrolyser.power != 0L || electrolyser.tanks[0].getFill() != 0
                || electrolyser.tanks[1].getFill() != 200 || electrolyser.tanks[2].getFill() != 200) {
            helper.fail("2,000 mB water did not become 200 mB hydrogen + 200 mB oxygen for 100,000 HE: water="
                    + electrolyser.tanks[0].getFill() + " hydrogen=" + electrolyser.tanks[1].getFill()
                    + " oxygen=" + electrolyser.tanks[2].getFill() + " power=" + electrolyser.power); return;
        }
        if (electrolyser.usageFluid != 10_000 || electrolyser.getDurationFluid() != 10 || electrolyser.getCycleCount() != 1) {
            helper.fail("The base usage/duration/cycles are not 10,000/10/1"); return;
        }
        if (electrolyser.tanks[1].getTankType() != HbmFluids.HYDROGEN || electrolyser.tanks[2].getTankType() != HbmFluids.OXYGEN) {
            helper.fail("The output tanks are not typed hydrogen/oxygen"); return;
        }

        electrolyser.tick();
        if (electrolyser.power != 0L || electrolyser.tanks[1].getFill() != 200) {
            helper.fail("An empty water tank still consumed power or produced gas"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void insufficientPowerStopsFluidElectrolysis(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.tanks[0].setFill(2_000);
        electrolyser.power = 9_999L;

        for (int tick = 0; tick < 10; tick++) electrolyser.tick();
        if (electrolyser.progressFluid != 0 || electrolyser.power != 9_999L || electrolyser.tanks[0].getFill() != 2_000
                || electrolyser.tanks[1].getFill() != 0 || electrolyser.tanks[2].getFill() != 0) {
            helper.fail("The electrolyser ran on 9,999 HE: progress=" + electrolyser.progressFluid
                    + " power=" + electrolyser.power); return;
        }

        electrolyser.power = 10_000L;
        electrolyser.tick();
        if (electrolyser.progressFluid != 1 || electrolyser.power != 0L) {
            helper.fail("Exactly 10,000 HE did not buy one tick: progress=" + electrolyser.progressFluid
                    + " power=" + electrolyser.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void insufficientWaterStopsFluidElectrolysis(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.tanks[0].setFill(1_999);
        electrolyser.power = 1_000_000L;

        for (int tick = 0; tick < 10; tick++) electrolyser.tick();
        if (electrolyser.progressFluid != 0 || electrolyser.power != 1_000_000L || electrolyser.tanks[0].getFill() != 1_999) {
            helper.fail("1,999 mB of water was enough for an operation"); return;
        }

        electrolyser.tanks[0].setFill(2_000);
        electrolyser.tick();
        if (electrolyser.progressFluid != 1 || electrolyser.power != 990_000L) {
            helper.fail("2,000 mB of water did not start an operation: progress=" + electrolyser.progressFluid); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void fullOutputStopsFluidElectrolysis(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.tanks[0].setFill(2_000);
        electrolyser.power = 100_000L;
        electrolyser.tanks[1].setFill(15_900);

        electrolyser.tick();
        if (electrolyser.progressFluid != 0 || electrolyser.power != 100_000L || electrolyser.tanks[1].getFill() != 15_900) {
            helper.fail("A hydrogen tank without room for 200 mB did not stop the operation"); return;
        }

        electrolyser.tanks[1].setFill(15_800);
        electrolyser.tick();
        if (electrolyser.progressFluid != 1 || electrolyser.power != 90_000L) {
            helper.fail("The operation did not run once the output had exactly 200 mB of room: progress="
                    + electrolyser.progressFluid); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void upgradeSlotsKeepOriginalFormulas(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.tanks[0].setFill(2_000);
        electrolyser.power = 1_000_000L;

        electrolyser.setItem(ElectrolyserEntity.SLOT_UPGRADE_SPEED, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        electrolyser.tick();
        if (electrolyser.usageFluid != 20_000 || electrolyser.getDurationFluid() != 8 || electrolyser.getCycleCount() != 1
                || electrolyser.progressFluid != 1 || electrolyser.power != 980_000L) {
            helper.fail("Speed 1 did not give 20,000 HE/t and an 8-tick duration: usage=" + electrolyser.usageFluid
                    + " duration=" + electrolyser.getDurationFluid() + " power=" + electrolyser.power); return;
        }

        electrolyser.setItem(ElectrolyserEntity.SLOT_UPGRADE_SPEED, ItemStack.EMPTY);
        electrolyser.setItem(ElectrolyserEntity.SLOT_UPGRADE_POWER, new ItemStack(AssemblyRegistration.UPGRADE_POWER_1.get()));
        electrolyser.tick();
        if (electrolyser.usageFluid != 7_500 || electrolyser.getDurationFluid() != 13) {
            helper.fail("Power 1 did not give 7,500 HE/t and a 13-tick duration: usage=" + electrolyser.usageFluid
                    + " duration=" + electrolyser.getDurationFluid()); return;
        }

        electrolyser.setItem(ElectrolyserEntity.SLOT_UPGRADE_POWER, ItemStack.EMPTY);
        electrolyser.setItem(ElectrolyserEntity.SLOT_UPGRADE_SPEED, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()));
        if (electrolyser.getCycleCount() != 3) {
            helper.fail("Overdrive 1 does not run three cycles per tick: " + electrolyser.getCycleCount()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void fluidIdentifierRetypesAndMovesOut(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.setItem(ElectrolyserEntity.SLOT_FLUID_ID_IN, ItemFluidIdentifier.create(HbmFluids.HYDROGEN, HbmFluids.WATER));

        electrolyser.tick();
        if (electrolyser.tanks[0].getTankType() != HbmFluids.HYDROGEN || electrolyser.tanks[0].getFill() != 0) {
            helper.fail("The fluid identifier did not retype the input tank to hydrogen"); return;
        }
        if (!electrolyser.getItem(ElectrolyserEntity.SLOT_FLUID_ID_IN).isEmpty()
                || !(electrolyser.getItem(ElectrolyserEntity.SLOT_FLUID_ID_OUT).getItem() instanceof ItemFluidIdentifier)
                || ItemFluidIdentifier.getPrimary(electrolyser.getItem(ElectrolyserEntity.SLOT_FLUID_ID_OUT)) != HbmFluids.HYDROGEN) {
            helper.fail("The fluid identifier was not moved from slot 3 to slot 4"); return;
        }

        electrolyser.tanks[0].setFill(500);
        electrolyser.power = 1_000_000L;
        electrolyser.tick();
        if (electrolyser.progressFluid != 0 || electrolyser.power != 1_000_000L) {
            helper.fail("Hydrogen in the input tank was electrolysed despite having no recipe"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void fluidContainerSlotsMoveWaterAndHydrogen(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }

        electrolyser.setItem(ElectrolyserEntity.SLOT_WATER_IN, new ItemStack(Items.WATER_BUCKET));
        electrolyser.tick();
        if (electrolyser.tanks[0].getFill() != 1_000 || !electrolyser.getItem(ElectrolyserEntity.SLOT_WATER_IN).isEmpty()
                || !electrolyser.getItem(ElectrolyserEntity.SLOT_WATER_OUT).is(Items.BUCKET)) {
            helper.fail("The water bucket did not drain into tank 0 and leave an empty bucket: "
                    + electrolyser.tanks[0].getFill() + " / " + electrolyser.getItem(ElectrolyserEntity.SLOT_WATER_OUT)); return;
        }

        electrolyser.tanks[1].setFill(1_000);
        electrolyser.setItem(ElectrolyserEntity.SLOT_HYDROGEN_IN, new ItemStack(ContainerRegistration.FLUID_TANK_EMPTY));
        electrolyser.tick();
        ItemStack filled = electrolyser.getItem(ElectrolyserEntity.SLOT_HYDROGEN_OUT);
        if (electrolyser.tanks[1].getFill() != 0 || !electrolyser.getItem(ElectrolyserEntity.SLOT_HYDROGEN_IN).isEmpty()
                || !(filled.getItem() instanceof FluidContainerItem)
                || FluidContainerItem.getFluid(filled) != HbmFluids.HYDROGEN
                || FluidContainerRegistry.getAmount(filled) != 1_000) {
            helper.fail("The empty tank did not receive 1,000 mB of hydrogen into slot 8: " + filled); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.power = 12_345_678L;
        electrolyser.progressFluid = 7;
        electrolyser.progressOre = 3;
        electrolyser.lastSelectedGUI = 1;
        electrolyser.tanks[0].setFill(2_000);
        electrolyser.tanks[1].setFill(1_111);
        electrolyser.tanks[2].setFill(2_222);
        electrolyser.tanks[3].setFill(3_333);
        electrolyser.setItem(ElectrolyserEntity.SLOT_WATER_IN, new ItemStack(Items.BUCKET, 3));

        CompoundTag saved = electrolyser.saveWithFullMetadata();
        if (saved.getLong("power") != 12_345_678L || saved.getInt("progressFluid") != 7 || saved.getInt("progressOre") != 3
                || saved.getInt("lastSelectedGUI") != 1) {
            helper.fail("The electrolyser NBT does not use the original power/progress keys"); return;
        }
        if (saved.getInt("processFluidTime") != 10 || saved.getInt("processOreTime") != 600) {
            helper.fail("The electrolyser NBT duration is not the original 10/600: "
                    + saved.getInt("processFluidTime") + "/" + saved.getInt("processOreTime")); return;
        }
        int[] fills = {2_000, 1_111, 2_222, 3_333};
        int[] types = {HbmFluids.WATER.getId(), HbmFluids.HYDROGEN.getId(), HbmFluids.OXYGEN.getId(), HbmFluids.NITRIC_ACID.getId()};
        for (int i = 0; i < 4; i++) {
            if (saved.getInt("t" + i) != fills[i] || saved.getInt("t" + i + "_max") != 16_000
                    || saved.getInt("t" + i + "_type") != types[i]) {
                helper.fail("Tank " + i + " does not use the original t" + i + " NBT keys"); return;
            }
        }
        if (saved.contains("leftType") || saved.contains("rightType")) {
            helper.fail("The electrolyser wrote metal-buffer keys although the metal branch is not ported"); return;
        }

        ElectrolyserEntity loaded = new ElectrolyserEntity(BlockPos.ZERO, ElectrolyserRegistration.MACHINE_ELECTROLYSER.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 12_345_678L || loaded.progressFluid != 7 || loaded.progressOre != 3
                || loaded.lastSelectedGUI != 1 || loaded.getItem(ElectrolyserEntity.SLOT_WATER_IN).getCount() != 3) {
            helper.fail("Power, progress or items did not survive save and reload"); return;
        }
        for (int i = 0; i < 4; i++) {
            if (loaded.tanks[i].getTankType().getId() != types[i] || loaded.tanks[i].getFill() != fills[i]
                    || loaded.tanks[i].getMaxFill() != 16_000) {
                helper.fail("Tank " + i + " did not survive save and reload"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void portsConnectThroughFluidNodespace(GameTestHelper helper) {
        FluidNodespace.clearAll();
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.tanks[1].setFill(5_000);

        ElectrolyserLayout.Port port = ElectrolyserLayout.ports(CORE, FACING).get(3);
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos barrelPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing fluid duct or barrel"); return; }
        duct.setFluidType(HbmFluids.HYDROGEN);
        barrel.setTankType(HbmFluids.HYDROGEN);
        barrel.tank.setFill(0);

        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(port.pos())) instanceof ElectrolyserPartEntity part)
                || part.getFluidCore() != electrolyser) {
            helper.fail("The front port part does not resolve to the electrolyser core"); return;
        }

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 5_000 || electrolyser.tanks[1].getFill() != 0) {
            helper.fail("Hydrogen did not flow through the front port: barrel=" + barrel.tank.getFill()
                    + " electrolyser=" + electrolyser.tanks[1].getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void portsAcceptPowerFromCables(GameTestHelper helper) {
        UniNodespace.clearAll();
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }

        ElectrolyserLayout.Port port = ElectrolyserLayout.ports(CORE, FACING).get(5);
        BlockPos cablePos = port.pos().relative(port.side());
        BlockPos sourcePos = cablePos.relative(port.side());
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("Missing power cable or source"); return; }
        source.power = 1_000L;
        electrolyser.power = 0L;

        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        if (electrolyser.power != 1_000L || source.power != 0L) {
            helper.fail("Power did not flow through the front port: electrolyser=" + electrolyser.power
                    + " source=" + source.power); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ElectrolyserEntity electrolyser = new ElectrolyserEntity(BlockPos.ZERO, ElectrolyserRegistration.MACHINE_ELECTROLYSER.get().defaultBlockState());
        electrolyser.power = 12_345_678L;
        electrolyser.tanks[0].setFill(16_000);
        electrolyser.tanks[1].setFill(1);
        electrolyser.tanks[2].setFill(2);
        electrolyser.tanks[3].setFill(3);
        ElectrolyserMenu menu = (ElectrolyserMenu) electrolyser.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 50) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 50"); return; }
        int[][] expected = {{186, 109}, {186, 140}, {186, 158}, {6, 18}, {6, 54}, {24, 18}, {24, 54},
                {78, 18}, {78, 54}, {134, 18}, {134, 54}, {154, 18}, {154, 36}, {154, 54}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        int[] takeOnly = {4, 6, 8, 10, 11, 12, 13};
        for (int slot : takeOnly) {
            if (menu.slots.get(slot).mayPlace(new ItemStack(Items.BUCKET))) {
                helper.fail("Take-only slot " + slot + " accepts items"); return;
            }
        }
        int[] plain = {0, 1, 2, 3, 5, 7, 9};
        for (int slot : plain) {
            if (!menu.slots.get(slot).mayPlace(new ItemStack(Items.BUCKET))) {
                helper.fail("Plain slot " + slot + " rejects items"); return;
            }
        }
        if (menu.slots.get(14).x != 8 || menu.slots.get(14).y != 122 || menu.slots.get(41).x != 8 || menu.slots.get(41).y != 180) {
            helper.fail("The player inventory is not at the original 210 x 204 coordinates"); return;
        }
        if (menu.power() != 12_345_678L || menu.tankFill(0) != 16_000 || menu.tankFill(1) != 1
                || menu.tankFill(2) != 2 || menu.tankFill(3) != 3) {
            helper.fail("Menu split values do not recombine to the original amounts"); return;
        }
        for (int i = 0; i < 4; i++) {
            if (menu.tankTypeId(i) != electrolyser.tanks[i].getTankType().getId() || menu.tankCapacity(i) != 16_000) {
                helper.fail("Menu tank " + i + " does not match the 16,000 mB tank"); return;
            }
        }

        menu.slots.get(14).set(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        menu.quickMoveStack(player, 14);
        if (!menu.slots.get(1).getItem().is(AssemblyRegistration.UPGRADE_SPEED_1.get())) {
            helper.fail("Shift-clicking an upgrade did not reach slot 1"); return;
        }
        menu.slots.get(15).set(ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.OXYGEN));
        menu.quickMoveStack(player, 15);
        if (!(menu.slots.get(3).getItem().getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Shift-clicking a fluid identifier did not reach slot 3"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void metalBranchProcessesCrystals(GameTestHelper helper) {
        if (!ElectrolyserEntity.METAL_BRANCH_PORTED) { helper.fail("The ported metal branch reports itself disabled"); return; }
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.power = ElectrolyserEntity.MAX_POWER;
        electrolyser.tanks[3].setFill(16_000);
        electrolyser.setItem(ElectrolyserEntity.SLOT_METAL_INPUT, new ItemStack(HbmPort.INGOT_STEEL.get()));

        if (electrolyser.canProcessMetal()) { helper.fail("The metal branch processed an item it cannot represent"); return; }
        if (electrolyser.canPlaceItem(ElectrolyserEntity.SLOT_METAL_INPUT, new ItemStack(HbmPort.INGOT_STEEL.get()))) {
            helper.fail("Slot 14 accepts items without a metal recipe"); return;
        }
        if (ElectrolyserMetalRecipe.find(helper.getLevel(), new ItemStack(HbmPort.INGOT_STEEL.get())) != null) {
            helper.fail("A metal recipe was invented for a ported item"); return;
        }
        // A crystal input is accepted and one full operation lands in the buffers.
        net.minecraft.world.item.Item crystalIron = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, "crystal_iron"));
        if (crystalIron == null) { helper.fail("crystal_iron is not registered"); return; }
        electrolyser.setItem(ElectrolyserEntity.SLOT_METAL_INPUT, new ItemStack(crystalIron, 2));
        if (!electrolyser.canPlaceItem(ElectrolyserEntity.SLOT_METAL_INPUT, new ItemStack(crystalIron))
                || !electrolyser.canProcessMetal()) {
            helper.fail("Slot 14 does not accept crystal_iron"); return;
        }
        electrolyser.processMetal();
        if (electrolyser.leftStack == null || electrolyser.leftStack.material.id() != 2600 || electrolyser.leftStack.amount != 432
                || electrolyser.rightStack == null || electrolyser.rightStack.material.id() != 2200 || electrolyser.rightStack.amount != 144
                || electrolyser.tanks[3].getFill() != 15_900
                || electrolyser.getItem(ElectrolyserEntity.SLOT_METAL_INPUT).getCount() != 1
                || !electrolyser.getItem(ElectrolyserEntity.SLOT_METAL_OUTPUT_1).is(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, "powder_lithium_tiny")))
                || electrolyser.getItem(ElectrolyserEntity.SLOT_METAL_OUTPUT_1).getCount() != 3) {
            helper.fail("crystal_iron operation did not keep the original buffer/byproduct values"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout")
    public static void loadedFlagFollowsChunkAndRemoval(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = build(helper, CORE, FACING);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        if (!electrolyser.isLoaded()) { helper.fail("A live electrolyser reports itself unloaded"); return; }
        electrolyser.onChunkUnloaded();
        if (electrolyser.isLoaded()) { helper.fail("onChunkUnloaded did not clear the loaded flag"); return; }
        electrolyser.tick();
        if (!electrolyser.isLoaded()) { helper.fail("A tick did not restore the loaded flag"); return; }
        electrolyser.setRemoved();
        if (electrolyser.isLoaded()) { helper.fail("setRemoved did not clear the loaded flag"); return; }
        helper.succeed();
    }

    @SafeVarargs
    private static void expectTraitSet(GameTestHelper helper, HbmFluid fluid, Class<? extends FluidTrait>... classes) {
        List<Class<? extends FluidTrait>> expected = Arrays.asList(classes);
        if (fluid.getTraits().size() != expected.size()) {
            helper.fail(fluid.getName() + " has " + fluid.getTraits().size() + " traits, expected " + expected); return;
        }
        for (Class<? extends FluidTrait> clazz : classes) {
            if (!fluid.hasTrait(clazz)) {
                helper.fail(fluid.getName() + " is missing " + clazz.getSimpleName()); return;
            }
        }
    }

    private static ElectrolyserEntity build(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, ElectrolyserLayout.OFFSET);
        BlockState state = ElectrolyserRegistration.MACHINE_ELECTROLYSER.get().defaultBlockState().setValue(ElectrolyserBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((ElectrolyserBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof ElectrolyserEntity electrolyser ? electrolyser : null;
    }
}
