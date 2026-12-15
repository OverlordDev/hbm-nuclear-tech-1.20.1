package com.hbm.port.machine.chemfactory;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.machine.chemical.ChemicalPlantRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
 * Contract tests for the chemical factory slice: the original 5 x 3 x 5 multiblock with its thirty
 * port connections, the shared {@code hbm:chemical_plant} recipe set, the doubled speed and power of
 * the factory modules, the water/spent-steam coolant, the original NBT keys, both port networks and
 * the 32-slot 248 x 216 menu.
 *
 * <p>The template is the 17 x 16 x 17 all-air {@code oil_layout}. The core sits at relative y 6 so
 * the three-block height fits. Ticks are driven directly on the block entity so progress is
 * deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChemFactoryGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 6, 8);
    private static final String HYDROGEN = "hbm:chemical_plant/chem_hydrogen";
    private static final String AGGREGATE = "hbm:chemical_plant/chem_aggregate";

    @GameTest(template = "oil_layout")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        BlockState machine = ChemFactoryRegistration.machineChemicalFactory().defaultBlockState();
        BlockState part = ChemFactoryRegistration.machineChemicalFactoryPart().defaultBlockState();

        if (machine.getBlock().defaultDestroyTime() != 5.0F || part.getBlock().defaultDestroyTime() != 5.0F) {
            helper.fail("Chemical factory blocks do not keep the original hardness 5"); return;
        }
        if (machine.getBlock().getExplosionResistance() != 30.0F || part.getBlock().getExplosionResistance() != 30.0F) {
            helper.fail("Chemical factory blocks do not keep the original blast resistance 30"); return;
        }
        if (!machine.is(BlockTags.MINEABLE_WITH_PICKAXE) || !part.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Chemical factory blocks are not in the pickaxe tag"); return;
        }
        if (!machine.getBlock().getLootTable().equals(ChemFactoryRegistration.machineChemicalFactory().getLootTable())) {
            helper.fail("machine_chemical_factory does not use its own loot table"); return;
        }
        if (!part.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible part carries a loot table"); return;
        }
        if (!machine.getBlock().getDescriptionId().equals("block.hbm.machine_chemical_factory")) {
            helper.fail("The factory does not use the block.hbm.machine_chemical_factory key"); return;
        }
        if (!(ChemFactoryRegistration.machineChemicalFactoryItem() instanceof ChemFactoryItem)) {
            helper.fail("machine_chemical_factory is not registered with its block item"); return;
        }
        if (!ChemFactoryRegistration.entityType().isValid(machine) || !ChemFactoryRegistration.partEntityType().isValid(part)) {
            helper.fail("A block entity type is not bound to its block"); return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), ChemFactoryRegistration.machineChemicalFactory());
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        if (drops.size() != 1 || !drops.get(0).is(ChemFactoryRegistration.machineChemicalFactoryItem())) {
            helper.fail("machine_chemical_factory does not drop itself exactly once"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void registersOriginalIdsAndSharedRecipeType(GameTestHelper helper) {
        if (!BuiltInRegistries.BLOCK.getKey(ChemFactoryRegistration.machineChemicalFactory()).equals(ChemFactoryRegistration.MACHINE_ID)) {
            helper.fail("The block id differs from hbm:machine_chemical_factory"); return;
        }
        if (!BuiltInRegistries.BLOCK.getKey(ChemFactoryRegistration.machineChemicalFactoryPart()).equals(ChemFactoryRegistration.MACHINE_PART_ID)) {
            helper.fail("The part block id differs from hbm:machine_chemical_factory_part"); return;
        }
        if (!BuiltInRegistries.ITEM.getKey(ChemFactoryRegistration.machineChemicalFactoryItem()).equals(ChemFactoryRegistration.MACHINE_ID)) {
            helper.fail("The item id differs from hbm:machine_chemical_factory"); return;
        }
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(ChemFactoryRegistration.entityType()).equals(ChemFactoryRegistration.MACHINE_ID)) {
            helper.fail("The block entity id differs from hbm:machine_chemical_factory"); return;
        }
        if (!BuiltInRegistries.MENU.getKey(ChemFactoryRegistration.menu()).equals(ChemFactoryRegistration.MENU_ID)) {
            helper.fail("The menu id differs from hbm:chemical_factory"); return;
        }
        ResourceLocation typeId = BuiltInRegistries.RECIPE_TYPE.getKey(ChemicalPlantRegistration.CHEMICAL_PLANT_TYPE.get());
        if (typeId == null || !typeId.equals(new ResourceLocation(HbmPort.MOD_ID, "chemical_plant"))) {
            helper.fail("The factory recipe type is not the shared hbm:chemical_plant"); return;
        }
        if (ChemicalPlantRecipes.all(helper.getLevel()).size() != 82) {
            helper.fail("The factory does not see the 82 ported chemical plant recipes"); return;
        }
        List<ChemicalPlantRecipe> available = ChemicalPlantRecipes.available(helper.getLevel(), null);
        if (available.stream().anyMatch(recipe -> recipe.pool() != null)) {
            helper.fail("A ported recipe is restricted to a blueprint pool"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(ChemFactoryLayout.DIMENSIONS, new int[]{2, 0, 2, 2, 2, 2}) || ChemFactoryLayout.OFFSET != 2) {
            helper.fail("The factory dimensions or placement offset differ from MachineChemicalFactory"); return;
        }
        List<BlockPos> occupied = ChemFactoryLayout.occupiedPositions(CORE);
        if (occupied.size() != 75) { helper.fail("The factory footprint is " + occupied.size() + " instead of 75"); return; }

        List<ChemFactoryLayout.Port> ports = ChemFactoryLayout.ports(CORE, FACING);
        if (ports.size() != 30) { helper.fail("The factory has " + ports.size() + " port definitions instead of 30"); return; }
        List<BlockPos> portCells = ChemFactoryLayout.portPositions(CORE, FACING);
        if (portCells.size() != 26) { helper.fail("The ports do not share 26 cells: " + portCells.size()); return; }
        for (BlockPos cell : portCells) {
            if (!occupied.contains(cell)) { helper.fail("Port cell " + cell + " is outside the footprint"); return; }
        }
        for (BlockPos cell : portCells) {
            boolean bottomRing = cell.getY() == CORE.getY()
                    && Math.max(Math.abs(cell.getX() - CORE.getX()), Math.abs(cell.getZ() - CORE.getZ())) == 2;
            boolean roof = cell.getY() == CORE.getY() + 2 && Math.abs(cell.getX() - CORE.getX()) == 2;
            if (!bottomRing && !roof) { helper.fail("Unexpected port cell " + cell); return; }
        }

        ChemFactoryEntity factory = build(helper, CORE, FACING);
        if (factory == null) { helper.fail("Chemical factory core was not created at " + CORE); return; }

        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(ChemFactoryRegistration.machineChemicalFactory())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(ChemFactoryRegistration.machineChemicalFactoryPart())) { helper.fail("Part block missing at " + pos); return; }
            if (!ChemFactoryPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = portCells.contains(pos);
            if (state.getValue(ChemFactoryPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ChemFactoryPartEntity)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }

        if (factory.getPorts().size() != 30) { helper.fail("getPorts returned " + factory.getPorts().size() + " entries"); return; }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above()), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        factory = build(helper, CORE, FACING);
        if (factory == null) { helper.fail("Chemical factory core was not rebuilt"); return; }
        for (BlockPos pos : occupied) {
            BlockState rebuilt = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE) ? !rebuilt.is(ChemFactoryRegistration.machineChemicalFactory())
                    : !rebuilt.is(ChemFactoryRegistration.machineChemicalFactoryPart())) {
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

    @GameTest(template = "empty")
    public static void recipesKeepTheirOriginalValues(GameTestHelper helper) {
        ChemicalPlantRecipe hydrogen = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.hydrogen");
        if (hydrogen == null || !hydrogen.getId().toString().equals(HYDROGEN)) { helper.fail("chem.hydrogen is not loaded at " + HYDROGEN); return; }
        if (hydrogen.duration() != 20 || hydrogen.power() != 400L) { helper.fail("chem.hydrogen does not keep 20 ticks / 400 HE/t"); return; }
        if (hydrogen.itemInputCount() != 1 || hydrogen.itemInput(0).count() != 1
                || !hydrogen.itemInput(0).ingredient().test(new ItemStack(Items.COAL))) {
            helper.fail("chem.hydrogen is not one coal gem"); return;
        }
        if (hydrogen.fluidInputCount() != 1 || hydrogen.fluidInput(0).fluid() != HbmFluids.WATER
                || hydrogen.fluidInput(0).amount() != 8_000 || hydrogen.fluidInput(0).pressure() != 0) {
            helper.fail("chem.hydrogen is not 8000 mB WATER at pressure 0"); return;
        }
        if (hydrogen.fluidOutputCount() != 1 || hydrogen.fluidOutput(0).fluid() != HbmFluids.HYDROGEN
                || hydrogen.fluidOutput(0).amount() != 500) {
            helper.fail("chem.hydrogen is not 500 mB HYDROGEN"); return;
        }

        ChemicalPlantRecipe aggregate = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.aggregate");
        if (aggregate == null || !aggregate.getId().toString().equals(AGGREGATE)) { helper.fail("chem.aggregate is not loaded"); return; }
        if (aggregate.itemInputCount() != 1 || aggregate.itemInput(0).count() != 16) { helper.fail("chem.aggregate is not 16 cobblestone"); return; }
        if (aggregate.itemOutputCount() != 2 || !aggregate.itemOutput(0).stack().is(Items.GRAVEL)
                || aggregate.itemOutput(0).stack().getCount() != 8 || !aggregate.itemOutput(1).stack().is(Items.SAND)
                || aggregate.itemOutput(1).stack().getCount() != 8) {
            helper.fail("chem.aggregate is not 8 gravel + 8 sand"); return;
        }
        if (aggregate.duration() != 320 || aggregate.power() != 500L) { helper.fail("chem.aggregate does not keep 320 ticks / 500 HE/t"); return; }

        for (String id : new String[]{"chem_uf6", "chem_puf6", "chem_yellowcake", "chem_peroxide", "chem_co2",
                "chem_perfluoromethyl", "chem_coltancleaning", "chem_coltanpain", "chem_coltancrystal", "chem_asphalt"}) {
            if (ChemicalPlantRecipes.byId(helper.getLevel(), "hbm:chemical_plant/" + id) == null) {
                helper.fail("The shared recipe " + id + " is not loadable by the factory"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void hydrogenRunsTwiceAsFastAtTwiceThePower(GameTestHelper helper) {
        ChemFactoryEntity factory = build(helper, CORE, FACING);
        if (factory == null) { helper.fail("Chemical factory core was not created"); return; }
        factory.setRecipe(0, HYDROGEN, false);
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        factory.inputTanks[0].setTankType(HbmFluids.WATER);
        factory.inputTanks[0].setFill(8_000);
        factory.water.setFill(4_000);
        factory.power = ChemFactoryEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 9; tick++) factory.tick();
        if (factory.progress[0] < 0.899D || factory.progress[0] > 0.901D) {
            helper.fail("9 ticks of the doubled 20-tick recipe reached progress " + factory.progress[0]); return;
        }
        if (!factory.getItem(ChemFactoryEntity.SLOT_ITEM_OUTPUT).isEmpty()) {
            helper.fail("The item output appeared before the recipe completed"); return;
        }
        if (factory.water.getFill() != 4_000 - 900 || factory.lps.getFill() != 900) {
            helper.fail("9 processing ticks did not convert 900 mB of water into spent steam"); return;
        }

        // The original accumulates 0.1 in a double, so ten steps sum to 0.9999999999999999 < 1 and
        // the completion lands on the eleventh tick. This is the original arithmetic, not a port bug.
        factory.tick();
        if (factory.progress[0] >= 1D || factory.progress[0] < 0.999D) {
            helper.fail("The tenth 0.1 step did not keep the original floating point progress: " + factory.progress[0]); return;
        }
        if (!factory.getItem(ChemFactoryEntity.SLOT_ITEM_INPUT).is(Items.COAL)) {
            helper.fail("The original floating point accumulation completed on tick ten"); return;
        }

        factory.tick();
        if (!factory.getItem(ChemFactoryEntity.SLOT_ITEM_INPUT).isEmpty()) { helper.fail("The coal was not consumed"); return; }
        if (factory.inputTanks[0].getFill() != 0) { helper.fail("The water was not consumed: " + factory.inputTanks[0].getFill()); return; }
        if (factory.outputTanks[0].getTankType() != HbmFluids.HYDROGEN || factory.outputTanks[0].getFill() != 500) {
            helper.fail("The output tank is not 500 mB HYDROGEN: " + factory.outputTanks[0].getTankType()
                    + "/" + factory.outputTanks[0].getFill()); return;
        }
        if (factory.power != ChemFactoryEntity.BASE_MAX_POWER - 11L * 800L) {
            helper.fail("The operation cost " + (ChemFactoryEntity.BASE_MAX_POWER - factory.power) + " HE instead of 8800"); return;
        }
        if (factory.maxPower != ChemFactoryEntity.BASE_MAX_POWER) {
            helper.fail("maxPower fell below the original 1,000,000 floor: " + factory.maxPower); return;
        }
        if (factory.progress[0] != 0D || !factory.didProcess[0]) { helper.fail("The recipe did not end in the processed state"); return; }
        if (factory.water.getFill() != 4_000 - 1_100 || factory.lps.getFill() != 1_100) {
            helper.fail("The eleven processing ticks did not consume 1100 mB of coolant"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void modulesProcessIndependently(GameTestHelper helper) {
        ChemFactoryEntity factory = build(helper, CORE, FACING);
        if (factory == null) { helper.fail("Chemical factory core was not created"); return; }
        factory.setRecipe(0, HYDROGEN, false);
        factory.setRecipe(3, AGGREGATE, false);
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT + 3 * ChemFactoryEntity.SLOTS_PER_MODULE, new ItemStack(Items.COBBLESTONE, 16));
        factory.inputTanks[0].setTankType(HbmFluids.WATER);
        factory.inputTanks[0].setFill(8_000);
        factory.power = ChemFactoryEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 160; tick++) {
            factory.water.setFill(ChemFactoryEntity.COOLANT_CAPACITY);
            factory.lps.setFill(0);
            factory.tick();
        }
        if (factory.outputTanks[0].getFill() != 500 || factory.inputTanks[0].getFill() != 0) {
            helper.fail("Module 0 did not finish its hydrogen operation: hydrogen=" + factory.outputTanks[0].getFill()
                    + " water=" + factory.inputTanks[0].getFill()); return;
        }
        int input = ChemFactoryEntity.SLOT_ITEM_INPUT + 3 * ChemFactoryEntity.SLOTS_PER_MODULE;
        if (factory.getItem(input).getCount() != 16) {
            helper.fail("Module 3 consumed its cobblestone before the original floating point completion"); return;
        }

        factory.water.setFill(ChemFactoryEntity.COOLANT_CAPACITY);
        factory.lps.setFill(0);
        factory.tick();
        if (!factory.getItem(input).isEmpty()) { helper.fail("Module 3 did not consume the 16 cobblestone"); return; }
        int output = ChemFactoryEntity.SLOT_ITEM_OUTPUT + 3 * ChemFactoryEntity.SLOTS_PER_MODULE;
        if (!factory.getItem(output).is(Items.GRAVEL) || factory.getItem(output).getCount() != 8
                || !factory.getItem(output + 1).is(Items.SAND) || factory.getItem(output + 1).getCount() != 8) {
            helper.fail("Module 3 did not produce 8 gravel + 8 sand"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void insufficientPowerStopsProcessing(GameTestHelper helper) {
        ChemFactoryEntity factory = build(helper, CORE, FACING);
        if (factory == null) { helper.fail("Chemical factory core was not created"); return; }
        factory.setRecipe(0, HYDROGEN, false);
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        factory.inputTanks[0].setTankType(HbmFluids.WATER);
        factory.inputTanks[0].setFill(8_000);
        factory.water.setFill(4_000);
        factory.power = 799L;

        for (int tick = 0; tick < 20; tick++) factory.tick();
        if (factory.power != 799L || factory.progress[0] != 0D || factory.outputTanks[0].getFill() != 0) {
            helper.fail("A factory under 800 HE processed anyway: power=" + factory.power
                    + " progress=" + factory.progress[0] + " hydrogen=" + factory.outputTanks[0].getFill()); return;
        }

        factory.power = 800L;
        factory.tick();
        if (factory.power != 0L || factory.progress[0] <= 0D) {
            helper.fail("Exactly 800 HE did not start the doubled operation: power=" + factory.power + " progress=" + factory.progress[0]); return;
        }
        factory.tick();
        if (factory.progress[0] != 0D) { helper.fail("Running out of power did not reset progress"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void missingInputStopsProcessing(GameTestHelper helper) {
        ChemFactoryEntity factory = build(helper, CORE, FACING);
        if (factory == null) { helper.fail("Chemical factory core was not created"); return; }
        factory.setRecipe(0, HYDROGEN, false);
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        factory.inputTanks[0].setTankType(HbmFluids.WATER);
        factory.inputTanks[0].setFill(7_999);
        factory.water.setFill(4_000);
        factory.power = ChemFactoryEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 20; tick++) factory.tick();
        if (factory.progress[0] != 0D || factory.outputTanks[0].getFill() != 0) {
            helper.fail("7999 mB of water was enough for an operation"); return;
        }

        factory.inputTanks[0].setFill(8_000);
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, ItemStack.EMPTY);
        for (int tick = 0; tick < 20; tick++) factory.tick();
        if (factory.progress[0] != 0D || factory.outputTanks[0].getFill() != 0 || factory.inputTanks[0].getFill() != 8_000) {
            helper.fail("A missing coal item did not stop the operation"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void coolantIsRequiredAndProduced(GameTestHelper helper) {
        ChemFactoryEntity factory = build(helper, CORE, FACING);
        if (factory == null) { helper.fail("Chemical factory core was not created"); return; }
        factory.setRecipe(0, HYDROGEN, false);
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        factory.inputTanks[0].setTankType(HbmFluids.WATER);
        factory.inputTanks[0].setFill(8_000);
        factory.power = ChemFactoryEntity.BASE_MAX_POWER;

        factory.water.setFill(99);
        for (int tick = 0; tick < 20; tick++) factory.tick();
        if (factory.progress[0] != 0D || factory.lps.getFill() != 0) {
            helper.fail("99 mB of coolant was enough to run"); return;
        }

        factory.water.setFill(100);
        factory.tick();
        if (factory.progress[0] <= 0D || factory.water.getFill() != 0 || factory.lps.getFill() != 100) {
            helper.fail("One tick with 100 mB of coolant did not run: water=" + factory.water.getFill()
                    + " lps=" + factory.lps.getFill()); return;
        }
        factory.tick();
        if (factory.progress[0] != 0D) { helper.fail("The module kept running without coolant"); return; }

        factory.water.setFill(4_000);
        factory.lps.setFill(ChemFactoryEntity.COOLANT_CAPACITY - 50);
        factory.tick();
        if (factory.progress[0] != 0D) { helper.fail("A nearly full steam tank did not stop the module"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void fullOutputStopsProcessing(GameTestHelper helper) {
        ChemFactoryEntity factory = build(helper, CORE, FACING);
        if (factory == null) { helper.fail("Chemical factory core was not created"); return; }
        factory.setRecipe(0, HYDROGEN, false);
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        factory.inputTanks[0].setTankType(HbmFluids.WATER);
        factory.inputTanks[0].setFill(8_000);
        factory.water.setFill(4_000);
        factory.power = ChemFactoryEntity.BASE_MAX_POWER;
        factory.outputTanks[0].setTankType(HbmFluids.HYDROGEN);
        factory.outputTanks[0].setFill(23_999);

        factory.tick();
        if (factory.progress[0] != 0D || factory.outputTanks[0].getFill() != 23_999 || factory.power != ChemFactoryEntity.BASE_MAX_POWER) {
            helper.fail("A full hydrogen tank did not stop the operation"); return;
        }

        factory.setRecipe(0, AGGREGATE, false);
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COBBLESTONE, 16));
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_OUTPUT, new ItemStack(Items.GRAVEL, 64));
        factory.tick();
        if (factory.progress[0] != 0D || factory.getItem(ChemFactoryEntity.SLOT_ITEM_OUTPUT).getCount() != 64) {
            helper.fail("A full gravel output slot did not stop the operation"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void upgradesUseTheOriginalFormulas(GameTestHelper helper) {
        ChemFactoryEntity factory = build(helper, CORE, FACING);
        if (factory == null) { helper.fail("Chemical factory core was not created"); return; }
        factory.setRecipe(0, HYDROGEN, false);
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        factory.inputTanks[0].setTankType(HbmFluids.WATER);
        factory.inputTanks[0].setFill(8_000);
        factory.water.setFill(4_000);
        factory.setItem(ChemFactoryEntity.SLOT_UPGRADE_SPEED, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        factory.power = ChemFactoryEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 5; tick++) factory.tick();
        if (!factory.getItem(ChemFactoryEntity.SLOT_ITEM_INPUT).isEmpty() || factory.outputTanks[0].getFill() != 500) {
            helper.fail("Three speed upgrades did not finish the operation in five ticks: coal="
                    + factory.getItem(ChemFactoryEntity.SLOT_ITEM_INPUT).getCount() + " hydrogen=" + factory.outputTanks[0].getFill()); return;
        }
        if (factory.power != ChemFactoryEntity.BASE_MAX_POWER - 5L * 3_200L) {
            helper.fail("Three speed upgrades cost " + (ChemFactoryEntity.BASE_MAX_POWER - factory.power) + " HE instead of 16000"); return;
        }

        ChemFactoryEntity efficient = build(helper, new BlockPos(2, 6, 2), FACING);
        if (efficient == null) { helper.fail("Second chemical factory core was not created"); return; }
        efficient.setRecipe(0, HYDROGEN, false);
        efficient.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        efficient.inputTanks[0].setTankType(HbmFluids.WATER);
        efficient.inputTanks[0].setFill(8_000);
        efficient.water.setFill(4_000);
        efficient.setItem(ChemFactoryEntity.SLOT_UPGRADE_POWER, new ItemStack(AssemblyRegistration.UPGRADE_POWER_3.get()));
        efficient.power = ChemFactoryEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 11; tick++) efficient.tick();
        if (efficient.power != ChemFactoryEntity.BASE_MAX_POWER - 11L * 200L || !efficient.getItem(ChemFactoryEntity.SLOT_ITEM_INPUT).isEmpty()) {
            helper.fail("Three power upgrades cost " + (ChemFactoryEntity.BASE_MAX_POWER - efficient.power) + " HE instead of 2200"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nbtKeepsOriginalKeys(GameTestHelper helper) {
        ChemFactoryEntity factory = new ChemFactoryEntity(BlockPos.ZERO, ChemFactoryRegistration.machineChemicalFactory().defaultBlockState());
        factory.power = 123_456L;
        factory.maxPower = 654_321L;
        factory.progress[0] = 0.5D;
        factory.progress[3] = 0.25D;
        factory.setRecipe(0, HYDROGEN, true);
        factory.inputTanks[0].setTankType(HbmFluids.WATER);
        factory.inputTanks[0].setFill(12_345);
        factory.inputTanks[11].setTankType(HbmFluids.OIL);
        factory.inputTanks[11].setFill(2_222);
        factory.outputTanks[0].setTankType(HbmFluids.HYDROGEN);
        factory.outputTanks[0].setFill(3_333);
        factory.outputTanks[11].setTankType(HbmFluids.DIESEL);
        factory.outputTanks[11].setFill(4_444);
        factory.water.setFill(1_234);
        factory.lps.setFill(2_345);
        factory.setItem(ChemFactoryEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 7));

        CompoundTag saved = factory.saveWithFullMetadata();
        if (saved.getLong("power") != 123_456L || saved.getLong("maxPower") != 654_321L) {
            helper.fail("The factory NBT does not use the original power/maxPower keys"); return;
        }
        if (Double.compare(saved.getDouble("progress0"), 0.5D) != 0 || Double.compare(saved.getDouble("progress3"), 0.25D) != 0
                || !saved.getString("recipe0").equals(HYDROGEN) || !saved.getString("recipe1").equals("null")
                || !saved.getBoolean("restrictedMode")) {
            helper.fail("The module NBT does not use progress0..3/recipe0..3/restrictedMode"); return;
        }
        for (int i = 0; i < ChemFactoryEntity.TANK_COUNT; i++) {
            if (!saved.contains("i" + i) || !saved.contains("i" + i + "_max") || !saved.contains("i" + i + "_type") || !saved.contains("i" + i + "_p")
                    || !saved.contains("o" + i) || !saved.contains("o" + i + "_max") || !saved.contains("o" + i + "_type") || !saved.contains("o" + i + "_p")) {
                helper.fail("Tank " + i + " does not use the original i/o NBT keys"); return;
            }
        }
        if (saved.getInt("i0") != 12_345 || saved.getInt("i11") != 2_222 || saved.getInt("o0") != 3_333 || saved.getInt("o11") != 4_444
                || saved.getInt("w") != 1_234 || saved.getInt("s") != 2_345) {
            helper.fail("The factory tanks do not save their fills under i/o/w/s"); return;
        }
        if (saved.getInt("w_max") != 4_000 || saved.getInt("s_max") != 4_000) {
            helper.fail("The coolant tanks lost their 4000 mB capacity in NBT"); return;
        }

        ChemFactoryEntity loaded = new ChemFactoryEntity(BlockPos.ZERO, ChemFactoryRegistration.machineChemicalFactory().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 123_456L || loaded.maxPower != 654_321L || Double.compare(loaded.progress[0], 0.5D) != 0
                || Double.compare(loaded.progress[3], 0.25D) != 0 || !loaded.getRecipeId(0).equals(HYDROGEN) || !loaded.restrictedMode) {
            helper.fail("Power, progress, recipe or restricted mode did not survive save and reload"); return;
        }
        if (loaded.getItem(ChemFactoryEntity.SLOT_ITEM_INPUT).getCount() != 7) { helper.fail("Items did not survive save and reload"); return; }
        if (loaded.inputTanks[0].getTankType() != HbmFluids.WATER || loaded.inputTanks[0].getFill() != 12_345
                || loaded.inputTanks[11].getTankType() != HbmFluids.OIL || loaded.inputTanks[11].getFill() != 2_222
                || loaded.outputTanks[0].getTankType() != HbmFluids.HYDROGEN || loaded.outputTanks[0].getFill() != 3_333
                || loaded.outputTanks[11].getTankType() != HbmFluids.DIESEL || loaded.outputTanks[11].getFill() != 4_444
                || loaded.water.getFill() != 1_234 || loaded.lps.getFill() != 2_345) {
            helper.fail("The twenty six tanks did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ChemFactoryEntity factory = new ChemFactoryEntity(BlockPos.ZERO, ChemFactoryRegistration.machineChemicalFactory().defaultBlockState());
        factory.power = 54_321L;
        factory.maxPower = 1_000_000L;
        factory.progress[1] = 0.75D;
        factory.didProcess[2] = true;
        factory.inputTanks[0].setTankType(HbmFluids.WATER);
        factory.inputTanks[0].setFill(1_000);
        factory.outputTanks[11].setTankType(HbmFluids.DIESEL);
        factory.outputTanks[11].setFill(23_000);
        factory.water.setFill(4_000);
        factory.lps.setFill(500);
        ChemFactoryMenu menu = (ChemFactoryMenu) factory.createMenu(0, player.getInventory(), player);

        if (!factory.getDisplayName().equals(Component.translatable("container.hbm.machineChemicalFactory"))) {
            helper.fail("The menu title is not container.hbm.machineChemicalFactory"); return;
        }
        if (menu.slots.size() != 68) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 68"); return; }
        int[][] expected = new int[32][];
        expected[0] = new int[]{224, 88};
        expected[1] = new int[]{206, 125};
        expected[2] = new int[]{206, 143};
        expected[3] = new int[]{206, 161};
        for (int module = 0; module < 4; module++) {
            int base = 4 + module * 7;
            expected[base] = new int[]{93, 20 + module * 22};
            for (int i = 0; i < 3; i++) expected[base + 1 + i] = new int[]{10 + i * 16, 20 + module * 22};
            for (int i = 0; i < 3; i++) expected[base + 4 + i] = new int[]{139 + i * 16, 20 + module * 22};
        }
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        int[] takeOnly = {8, 9, 10, 15, 16, 17, 22, 23, 24, 29, 30, 31};
        for (int slot : takeOnly) {
            if (menu.slots.get(slot).mayPlace(new ItemStack(Items.BUCKET))) {
                helper.fail("Output slot " + slot + " accepts items"); return;
            }
        }
        if (menu.slots.get(32).x != 26 || menu.slots.get(32).y != 134 || menu.slots.get(50).x != 26
                || menu.slots.get(50).y != 170 || menu.slots.get(59).x != 26 || menu.slots.get(59).y != 192
                || menu.slots.get(67).x != 170 || menu.slots.get(67).y != 192) {
            helper.fail("Player inventory is not at the original 248 x 216 coordinates"); return;
        }
        if (menu.power() != 54_321L || menu.maxPower() != 1_000_000L) { helper.fail("Menu power values are wrong"); return; }
        if (menu.tankFill(0) != 1_000 || menu.tankFill(23) != 23_000 || menu.tankFill(24) != 4_000 || menu.tankFill(25) != 500) {
            helper.fail("Menu tank fills are wrong"); return;
        }
        if (menu.tankTypeId(0) != HbmFluids.WATER.getId() || menu.tankTypeId(23) != HbmFluids.DIESEL.getId()
                || menu.tankTypeId(24) != HbmFluids.WATER.getId() || menu.tankTypeId(25) != HbmFluids.SPENTSTEAM.getId()) {
            helper.fail("Menu tank types are wrong"); return;
        }
        if (menu.tankCapacity(0) != 24_000 || menu.tankCapacity(24) != 4_000) { helper.fail("Menu tank capacities are wrong"); return; }
        if (menu.progressPermille(1) != 750 || !menu.didProcess(2) || menu.progressPermille(0) != 0) {
            helper.fail("Menu progress/processed values are wrong"); return;
        }

        factory.setRecipe(0, AGGREGATE, false);
        menu.slots.get(32).set(new ItemStack(Items.COBBLESTONE, 5));
        menu.quickMoveStack(player, 32);
        if (!menu.slots.get(5).getItem().is(Items.COBBLESTONE) || menu.slots.get(5).getItem().getCount() != 5) {
            helper.fail("Shift-clicking cobblestone did not reach input slot 5"); return;
        }
        menu.slots.get(33).set(new ItemStack(AssemblyRegistration.BLUEPRINTS.get()));
        menu.quickMoveStack(player, 33);
        if (!menu.slots.get(4).getItem().is(AssemblyRegistration.BLUEPRINTS.get())) {
            helper.fail("Shift-clicking a blueprint did not reach the first template slot"); return;
        }
        menu.slots.get(34).set(new ItemStack(AssemblyRegistration.UPGRADE_POWER_1.get()));
        menu.quickMoveStack(player, 34);
        if (!menu.slots.get(1).getItem().is(AssemblyRegistration.UPGRADE_POWER_1.get())) {
            helper.fail("Shift-clicking an upgrade did not reach upgrade slot 1"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portsConnectThroughBothNodespaces(GameTestHelper helper) {
        FluidNodespace.clearAll();
        UniNodespace.clearAll();
        ChemFactoryEntity factory = build(helper, CORE, FACING);
        if (factory == null) { helper.fail("Chemical factory core was not created"); return; }
        factory.lps.setFill(2_000);

        ChemFactoryLayout.Port relativePort = ChemFactoryLayout.ports(CORE, FACING).get(0);
        if (!factory.getPorts().get(0).pos().equals(helper.absolutePos(relativePort.pos())) || factory.getPorts().get(0).side() != relativePort.side()) {
            helper.fail("getPorts does not return the original absolute port of the placed facing"); return;
        }
        // Spent steam leaves only through the coolant delegate's four cells (original
        // getCoolantPort), not through every ring port as the old proxy fallback allowed.
        ChemFactoryLayout.Port port = null;
        for (ChemFactoryLayout.Port candidate : ChemFactoryLayout.ports(CORE, FACING)) {
            BlockPos ductCell = helper.absolutePos(candidate.pos().relative(candidate.side()));
            for (com.hbm.port.api.tile.DirPos con : factory.getCoolantPort().portConnections) {
                if (con.target().equals(ductCell) && con.dir() == candidate.side()) port = candidate;
            }
        }
        if (port == null) { helper.fail("No layout port matches the coolant line"); return; }
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos barrelPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing fluid duct or barrel"); return; }
        duct.setFluidType(HbmFluids.SPENTSTEAM);
        barrel.setTankType(HbmFluids.SPENTSTEAM);
        barrel.tank.setFill(0);

        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(port.pos())) instanceof ChemFactoryPartEntity part)
                || part.getFluidCore() != factory) {
            helper.fail("The port part does not resolve to the factory core"); return;
        }

        // Original order: the machine tick creates its TilePorts and subscribes after the
        // nodespace pass assigns the net (timeSinceNetworkChange < 2), so tick both sides twice.
        factory.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        factory.tick();
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 2_000 || factory.lps.getFill() != 0) {
            helper.fail("SPENTSTEAM did not flow through the port: barrel=" + barrel.tank.getFill()
                    + " factory=" + factory.lps.getFill()); return;
        }

        ChemFactoryLayout.Port powerPort = ChemFactoryLayout.ports(CORE, FACING).get(9);
        BlockPos cablePos = powerPort.pos().relative(powerPort.side());
        BlockPos sourcePos = cablePos.relative(powerPort.side());
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("Missing power cable or source"); return; }
        source.power = 150_000L;
        factory.power = 0L;

        for (int tick = 0; tick < 200; tick++) {
            cable.tick(helper.getLevel());
            factory.tick();
            UniNodespace.tick(helper.getLevel());
        }
        if (factory.power != 150_000L || source.power != 0L) {
            helper.fail("Power did not flow through the port: factory=" + factory.power + " source=" + source.power); return;
        }
        FluidNodespace.clearAll();
        UniNodespace.clearAll();
        helper.succeed();
    }

    private static ChemFactoryEntity build(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, ChemFactoryLayout.OFFSET);
        BlockState state = ChemFactoryRegistration.machineChemicalFactory().defaultBlockState().setValue(ChemFactoryBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((ChemFactoryBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof ChemFactoryEntity factory ? factory : null;
    }
}
