package com.hbm.port.machine.chemical;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Contract tests for the chemical plant slice: the original 3 x 3 x 3 multiblock with its twelve
 * port connections, the ten ported {@code hbm:chemical_plant} recipes (the two base ones, the
 * three coltan ones, peroxide, asphalt and the three uranium fuel chain ones), the 72-recipe skip
 * list, the 20-tick water/coal-to-hydrogen operation and its stops, the original NBT keys, both
 * port networks and the 22-slot menu.
 *
 * <p>The template is the 17 x 16 x 17 all-air {@code oil_layout}. The core sits at relative y 6 so
 * the three-block height fits. Ticks are driven directly on the block entity so progress is
 * deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChemicalPlantGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 6, 8);
    private static final String HYDROGEN = "hbm:chemical_plant/chem_hydrogen";
    private static final String AGGREGATE = "hbm:chemical_plant/chem_aggregate";

    @GameTest(template = "oil_layout")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        BlockState machine = ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().defaultBlockState();
        BlockState part = ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_PART.get().defaultBlockState();

        if (machine.getBlock().defaultDestroyTime() != 5.0F || part.getBlock().defaultDestroyTime() != 5.0F) {
            helper.fail("Chemical plant blocks do not keep the original hardness 5"); return;
        }
        if (machine.getBlock().getExplosionResistance() != 30.0F || part.getBlock().getExplosionResistance() != 30.0F) {
            helper.fail("Chemical plant blocks do not keep the original blast resistance 30"); return;
        }
        if (!machine.is(BlockTags.MINEABLE_WITH_PICKAXE) || !part.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Chemical plant blocks are not in the pickaxe tag"); return;
        }
        if (!machine.getBlock().getLootTable().equals(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().getLootTable())) {
            helper.fail("machine_chemical_plant does not use its own loot table"); return;
        }
        if (!part.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible part carries a loot table"); return;
        }
        if (!machine.getBlock().getDescriptionId().equals("block.hbm.machine_chemical_plant")) {
            helper.fail("The chemical plant does not use the block.hbm.machine_chemical_plant key"); return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get());
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        if (drops.size() != 1 || !drops.get(0).is(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_ITEM.get())) {
            helper.fail("machine_chemical_plant does not drop itself exactly once"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(ChemicalPlantLayout.DIMENSIONS, new int[]{2, 0, 1, 1, 1, 1}) || ChemicalPlantLayout.OFFSET != 1) {
            helper.fail("The chemical plant dimensions or placement offset differ from MachineChemicalPlant"); return;
        }
        List<BlockPos> occupied = ChemicalPlantLayout.occupiedPositions(CORE);
        if (occupied.size() != 27) { helper.fail("The chemical plant footprint is " + occupied.size() + " instead of 27"); return; }

        List<ChemicalPlantLayout.Port> literalPorts = List.of(
                new ChemicalPlantLayout.Port(CORE.offset(-1, 0, -1), Direction.WEST),
                new ChemicalPlantLayout.Port(CORE.offset(-1, 0, -1), Direction.NORTH),
                new ChemicalPlantLayout.Port(CORE.offset(0, 0, -1), Direction.NORTH),
                new ChemicalPlantLayout.Port(CORE.offset(1, 0, -1), Direction.EAST),
                new ChemicalPlantLayout.Port(CORE.offset(1, 0, -1), Direction.NORTH),
                new ChemicalPlantLayout.Port(CORE.offset(1, 0, 0), Direction.EAST),
                new ChemicalPlantLayout.Port(CORE.offset(1, 0, 1), Direction.EAST),
                new ChemicalPlantLayout.Port(CORE.offset(1, 0, 1), Direction.SOUTH),
                new ChemicalPlantLayout.Port(CORE.offset(0, 0, 1), Direction.SOUTH),
                new ChemicalPlantLayout.Port(CORE.offset(-1, 0, 1), Direction.WEST),
                new ChemicalPlantLayout.Port(CORE.offset(-1, 0, 1), Direction.SOUTH),
                new ChemicalPlantLayout.Port(CORE.offset(-1, 0, 0), Direction.WEST));
        if (!ChemicalPlantLayout.ports(CORE).equals(literalPorts)) {
            helper.fail("The twelve port definitions differ from TilePortShapes.assembler"); return;
        }
        if (ChemicalPlantLayout.portPositions(CORE).size() != 8) { helper.fail("The ports do not share eight cells"); return; }

        ChemicalPlantEntity chemicalPlant = build(helper, CORE, FACING);
        if (chemicalPlant == null) { helper.fail("Chemical plant core was not created at " + CORE); return; }

        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!ChemicalPlantPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = ChemicalPlantLayout.isPortOffset(pos.getX() - CORE.getX() + 1, pos.getY() - CORE.getY(), pos.getZ() - CORE.getZ() + 1);
            if (state.getValue(ChemicalPlantPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ChemicalPlantPartEntity)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }

        List<ChemicalPlantLayout.Port> actual = chemicalPlant.getPorts();
        if (actual.size() != 12) { helper.fail("getPorts returned " + actual.size() + " entries"); return; }
        for (int i = 0; i < 12; i++) {
            ChemicalPlantLayout.Port expected = literalPorts.get(i);
            ChemicalPlantLayout.Port found = actual.get(i);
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

        chemicalPlant = build(helper, CORE, FACING);
        if (chemicalPlant == null) { helper.fail("Chemical plant core was not rebuilt"); return; }
        for (BlockPos pos : occupied) {
            BlockState rebuilt = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE) ? !rebuilt.is(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get())
                    : !rebuilt.is(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_PART.get())) {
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

    @GameTest(template = "oil_layout")
    public static void portedRecipesKeepOriginalValues(GameTestHelper helper) {
        ChemicalPlantRecipe hydrogen = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.hydrogen");
        if (hydrogen == null) { helper.fail("chem.hydrogen is not loaded"); return; }
        if (!hydrogen.getId().toString().equals(HYDROGEN)) { helper.fail("chem.hydrogen has id " + hydrogen.getId()); return; }
        if (hydrogen.itemInputCount() != 1 || hydrogen.itemInput(0).count() != 1) { helper.fail("chem.hydrogen is not one coal"); return; }
        if (!hydrogen.itemInput(0).ingredient().test(new ItemStack(Items.COAL))) { helper.fail("chem.hydrogen does not accept coal"); return; }
        if (hydrogen.itemInput(0).ingredient().test(new ItemStack(Items.DIRT))) { helper.fail("chem.hydrogen accepts dirt"); return; }
        if (hydrogen.fluidInputCount() != 1 || hydrogen.fluidInput(0).fluid() != HbmFluids.WATER
                || hydrogen.fluidInput(0).amount() != 8_000 || hydrogen.fluidInput(0).pressure() != 0) {
            helper.fail("chem.hydrogen is not 8000 mB WATER at pressure 0"); return;
        }
        if (hydrogen.fluidOutputCount() != 1 || hydrogen.fluidOutput(0).fluid() != HbmFluids.HYDROGEN
                || hydrogen.fluidOutput(0).amount() != 500) {
            helper.fail("chem.hydrogen is not 500 mB HYDROGEN"); return;
        }
        if (hydrogen.duration() != 20 || hydrogen.power() != 400L) { helper.fail("chem.hydrogen does not keep 20 ticks / 400 HE/t"); return; }
        if (hydrogen.itemOutputCount() != 0) { helper.fail("chem.hydrogen invented an item output"); return; }

        ChemicalPlantRecipe aggregate = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.aggregate");
        if (aggregate == null) { helper.fail("chem.aggregate is not loaded"); return; }
        if (!aggregate.getId().toString().equals(AGGREGATE)) { helper.fail("chem.aggregate has id " + aggregate.getId()); return; }
        if (aggregate.itemInputCount() != 1 || aggregate.itemInput(0).count() != 16
                || !aggregate.itemInput(0).ingredient().test(new ItemStack(Items.COBBLESTONE, 16))) {
            helper.fail("chem.aggregate is not 16 cobblestone"); return;
        }
        if (aggregate.fluidInputCount() != 0 || aggregate.fluidOutputCount() != 0) { helper.fail("chem.aggregate invented fluid ports"); return; }
        if (aggregate.itemOutputCount() != 2) { helper.fail("chem.aggregate does not have two item outputs"); return; }
        if (!aggregate.itemOutput(0).stack().is(Items.GRAVEL) || aggregate.itemOutput(0).stack().getCount() != 8
                || !aggregate.itemOutput(1).stack().is(Items.SAND) || aggregate.itemOutput(1).stack().getCount() != 8) {
            helper.fail("chem.aggregate is not 8 gravel + 8 sand"); return;
        }
        if (aggregate.duration() != 320 || aggregate.power() != 500L) { helper.fail("chem.aggregate does not keep 320 ticks / 500 HE/t"); return; }
        if (aggregate.pool() != null || hydrogen.pool() != null) { helper.fail("A ported recipe was given a blueprint pool"); return; }

        ResourceLocation typeId = net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.getKey(ChemicalPlantRegistration.CHEMICAL_PLANT_TYPE.get());
        if (typeId == null || !typeId.equals(new ResourceLocation(HbmPort.MOD_ID, "chemical_plant"))) {
            helper.fail("The recipe type is not registered as hbm:chemical_plant"); return;
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HYDROGEN)).isEmpty()
                || helper.getLevel().getRecipeManager().byKey(new ResourceLocation(AGGREGATE)).isEmpty()) {
            helper.fail("The ported chemical plant recipes are not in the recipe manager"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void hydrogenRecipeCompletesWithOriginalEnergy(GameTestHelper helper) {
        ChemicalPlantEntity chemicalPlant = build(helper, CORE, FACING);
        if (chemicalPlant == null) { helper.fail("Chemical plant core was not created"); return; }
        chemicalPlant.setRecipe(HYDROGEN, false);
        chemicalPlant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        chemicalPlant.inputTanks[0].setTankType(HbmFluids.WATER);
        chemicalPlant.inputTanks[0].setFill(8_000);
        chemicalPlant.power = ChemicalPlantEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 19; tick++) chemicalPlant.tick();
        if (chemicalPlant.progress < 0.949D || chemicalPlant.progress > 0.951D) {
            helper.fail("19 ticks of a 20-tick recipe reached progress " + chemicalPlant.progress); return;
        }
        if (!chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT).isEmpty()) {
            helper.fail("The item output appeared before the recipe completed"); return;
        }

        chemicalPlant.tick();
        if (!chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT).isEmpty()) { helper.fail("The coal was not consumed"); return; }
        if (chemicalPlant.inputTanks[0].getFill() != 0) { helper.fail("The water was not consumed: " + chemicalPlant.inputTanks[0].getFill()); return; }
        if (chemicalPlant.outputTanks[0].getTankType() != HbmFluids.HYDROGEN || chemicalPlant.outputTanks[0].getFill() != 500) {
            helper.fail("The output tank is not 500 mB HYDROGEN: " + chemicalPlant.outputTanks[0].getTankType()
                    + "/" + chemicalPlant.outputTanks[0].getFill()); return;
        }
        if (chemicalPlant.power != ChemicalPlantEntity.BASE_MAX_POWER - 20L * 400L) {
            helper.fail("The operation cost " + (ChemicalPlantEntity.BASE_MAX_POWER - chemicalPlant.power) + " HE instead of 8000"); return;
        }
        if (chemicalPlant.maxPower != ChemicalPlantEntity.BASE_MAX_POWER) {
            helper.fail("maxPower fell below the original 100,000 floor: " + chemicalPlant.maxPower); return;
        }
        if (chemicalPlant.progress != 0D || !chemicalPlant.didProcess) { helper.fail("The recipe did not end in the processed state"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void aggregateRecipeConsumesSixteenAndProducesEightPlusEight(GameTestHelper helper) {
        ChemicalPlantEntity chemicalPlant = build(helper, CORE, FACING);
        if (chemicalPlant == null) { helper.fail("Chemical plant core was not created"); return; }
        chemicalPlant.setRecipe(AGGREGATE, false);
        chemicalPlant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COBBLESTONE, 16));
        chemicalPlant.power = ChemicalPlantEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 319; tick++) {
            if (tick % 50 == 0) chemicalPlant.power = ChemicalPlantEntity.BASE_MAX_POWER;
            chemicalPlant.tick();
        }
        if (chemicalPlant.progress >= 1D) {
            helper.fail("319 ticks of a 320-tick recipe reached progress " + chemicalPlant.progress
                    + " (power " + chemicalPlant.power + ", recipe " + chemicalPlant.getRecipeId() + ")"); return;
        }
        if (chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT).getCount() != 16) {
            helper.fail("319 ticks consumed the 16 cobblestone early (progress " + chemicalPlant.progress
                    + ", power " + chemicalPlant.power + ", recipe " + chemicalPlant.getRecipeId() + ")"); return;
        }
        chemicalPlant.power = ChemicalPlantEntity.BASE_MAX_POWER;
        chemicalPlant.tick();

        if (!chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT).isEmpty()) { helper.fail("The 16 cobblestone were not consumed"); return; }
        if (!chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT).is(Items.GRAVEL)
                || chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT).getCount() != 8) {
            helper.fail("The gravel output is " + chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT)); return;
        }
        if (!chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT + 1).is(Items.SAND)
                || chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT + 1).getCount() != 8) {
            helper.fail("The sand output is " + chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT + 1)); return;
        }
        if (chemicalPlant.outputTanks[0].getTankType() != HbmFluids.NONE || chemicalPlant.outputTanks[0].getFill() != 0) {
            helper.fail("The aggregate recipe did not reset the unused fluid tanks"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void insufficientPowerStopsProcessing(GameTestHelper helper) {
        ChemicalPlantEntity chemicalPlant = build(helper, CORE, FACING);
        if (chemicalPlant == null) { helper.fail("Chemical plant core was not created"); return; }
        chemicalPlant.setRecipe(HYDROGEN, false);
        chemicalPlant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        chemicalPlant.inputTanks[0].setTankType(HbmFluids.WATER);
        chemicalPlant.inputTanks[0].setFill(8_000);
        chemicalPlant.power = 399L;

        for (int tick = 0; tick < 20; tick++) chemicalPlant.tick();
        if (chemicalPlant.power != 399L || chemicalPlant.progress != 0D || chemicalPlant.outputTanks[0].getFill() != 0) {
            helper.fail("A chemical plant under 400 HE processed anyway: power=" + chemicalPlant.power
                    + " progress=" + chemicalPlant.progress + " hydrogen=" + chemicalPlant.outputTanks[0].getFill()); return;
        }
        if (chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT).getCount() != 1) { helper.fail("The idle plant consumed its coal"); return; }

        chemicalPlant.power = 400L;
        chemicalPlant.tick();
        if (chemicalPlant.power != 0L || chemicalPlant.progress <= 0D) {
            helper.fail("Exactly 400 HE did not start the operation: power=" + chemicalPlant.power + " progress=" + chemicalPlant.progress); return;
        }
        chemicalPlant.tick();
        if (chemicalPlant.progress != 0D) { helper.fail("Running out of power did not reset progress"); return; }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void insufficientInputStopsProcessing(GameTestHelper helper) {
        ChemicalPlantEntity chemicalPlant = build(helper, CORE, FACING);
        if (chemicalPlant == null) { helper.fail("Chemical plant core was not created"); return; }
        chemicalPlant.setRecipe(HYDROGEN, false);
        chemicalPlant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        chemicalPlant.inputTanks[0].setTankType(HbmFluids.WATER);
        chemicalPlant.inputTanks[0].setFill(7_999);
        chemicalPlant.power = ChemicalPlantEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 20; tick++) chemicalPlant.tick();
        if (chemicalPlant.progress != 0D || chemicalPlant.outputTanks[0].getFill() != 0
                || chemicalPlant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT).getCount() != 1) {
            helper.fail("7999 mB of water was enough for an operation"); return;
        }

        chemicalPlant.inputTanks[0].setFill(8_000);
        chemicalPlant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, ItemStack.EMPTY);
        for (int tick = 0; tick < 20; tick++) chemicalPlant.tick();
        if (chemicalPlant.progress != 0D || chemicalPlant.outputTanks[0].getFill() != 0 || chemicalPlant.inputTanks[0].getFill() != 8_000) {
            helper.fail("A missing coal item did not stop the operation"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void fullOutputStopsProcessing(GameTestHelper helper) {
        ChemicalPlantEntity chemicalPlant = build(helper, CORE, FACING);
        if (chemicalPlant == null) { helper.fail("Chemical plant core was not created"); return; }
        chemicalPlant.setRecipe(HYDROGEN, false);
        chemicalPlant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 1));
        chemicalPlant.inputTanks[0].setTankType(HbmFluids.WATER);
        chemicalPlant.inputTanks[0].setFill(8_000);
        chemicalPlant.power = ChemicalPlantEntity.BASE_MAX_POWER;
        chemicalPlant.outputTanks[0].setTankType(HbmFluids.HYDROGEN);
        chemicalPlant.outputTanks[0].setFill(23_999);

        chemicalPlant.tick();
        if (chemicalPlant.progress != 0D || chemicalPlant.outputTanks[0].getFill() != 23_999 || chemicalPlant.power != ChemicalPlantEntity.BASE_MAX_POWER) {
            helper.fail("A full hydrogen tank did not stop the operation"); return;
        }

        chemicalPlant.outputTanks[0].setFill(23_500);
        for (int tick = 0; tick < 20; tick++) chemicalPlant.tick();
        if (chemicalPlant.outputTanks[0].getFill() != 24_000) {
            helper.fail("The operation did not fill the output to 24000: " + chemicalPlant.outputTanks[0].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        ChemicalPlantEntity chemicalPlant = new ChemicalPlantEntity(BlockPos.ZERO, ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().defaultBlockState());
        chemicalPlant.power = 123_456L;
        chemicalPlant.maxPower = 654_321L;
        chemicalPlant.progress = 0.5D;
        chemicalPlant.restrictedMode = true;
        chemicalPlant.setRecipe(HYDROGEN, true);
        chemicalPlant.inputTanks[0].setTankType(HbmFluids.WATER);
        chemicalPlant.inputTanks[0].setFill(12_345);
        chemicalPlant.inputTanks[1].setTankType(HbmFluids.OIL);
        chemicalPlant.inputTanks[1].setFill(2_222);
        chemicalPlant.outputTanks[0].setTankType(HbmFluids.HYDROGEN);
        chemicalPlant.outputTanks[0].setFill(3_333);
        chemicalPlant.outputTanks[2].setTankType(HbmFluids.DIESEL);
        chemicalPlant.outputTanks[2].setFill(4_444);
        chemicalPlant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, new ItemStack(Items.COAL, 7));

        CompoundTag saved = chemicalPlant.saveWithFullMetadata();
        if (saved.getLong("power") != 123_456L || saved.getLong("maxPower") != 654_321L) {
            helper.fail("The chemical plant NBT does not use the original power/maxPower keys"); return;
        }
        if (Double.compare(saved.getDouble("progress0"), 0.5D) != 0 || !saved.getString("recipe0").equals(HYDROGEN)
                || !saved.getBoolean("restrictedMode")) {
            helper.fail("The module NBT does not use progress0/recipe0/restrictedMode"); return;
        }
        String[] prefixes = {"i0", "i1", "i2", "o0", "o1", "o2"};
        int[] fills = {12_345, 2_222, 0, 3_333, 0, 4_444};
        for (int i = 0; i < prefixes.length; i++) {
            if (saved.getInt(prefixes[i]) != fills[i] || saved.getInt(prefixes[i] + "_max") != 24_000
                    || !saved.contains(prefixes[i] + "_type") || !saved.contains(prefixes[i] + "_p")) {
                helper.fail("Tank " + i + " does not use the original " + prefixes[i] + " NBT keys"); return;
            }
        }

        ChemicalPlantEntity loaded = new ChemicalPlantEntity(BlockPos.ZERO, ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 123_456L || loaded.maxPower != 654_321L || Double.compare(loaded.progress, 0.5D) != 0
                || !loaded.getRecipeId().equals(HYDROGEN) || !loaded.restrictedMode) {
            helper.fail("Power, progress, recipe or restricted mode did not survive save and reload"); return;
        }
        if (loaded.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT).getCount() != 7) { helper.fail("Items did not survive save and reload"); return; }
        if (loaded.inputTanks[0].getTankType() != HbmFluids.WATER || loaded.inputTanks[0].getFill() != 12_345
                || loaded.inputTanks[1].getTankType() != HbmFluids.OIL || loaded.inputTanks[1].getFill() != 2_222
                || loaded.outputTanks[0].getTankType() != HbmFluids.HYDROGEN || loaded.outputTanks[0].getFill() != 3_333
                || loaded.outputTanks[2].getTankType() != HbmFluids.DIESEL || loaded.outputTanks[2].getFill() != 4_444) {
            helper.fail("The six tanks did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portsConnectThroughFluidNodespace(GameTestHelper helper) {
        FluidNodespace.clearAll();
        ChemicalPlantEntity chemicalPlant = build(helper, CORE, FACING);
        if (chemicalPlant == null) { helper.fail("Chemical plant core was not created"); return; }
        chemicalPlant.outputTanks[1].setTankType(HbmFluids.HEAVYOIL);
        chemicalPlant.outputTanks[1].setFill(5_000);

        ChemicalPlantLayout.Port port = ChemicalPlantLayout.ports(CORE).get(2);
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos barrelPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing oil duct or barrel"); return; }
        duct.setFluidType(HbmFluids.HEAVYOIL);
        barrel.setTankType(HbmFluids.HEAVYOIL);
        barrel.tank.setFill(0);

        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(port.pos())) instanceof ChemicalPlantPartEntity part)
                || part.getFluidCore() != chemicalPlant) {
            helper.fail("The port part does not resolve to the chemical plant core"); return;
        }

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 5_000 || chemicalPlant.outputTanks[1].getFill() != 0) {
            helper.fail("HEAVYOIL did not flow through the port: barrel=" + barrel.tank.getFill()
                    + " chemicalPlant=" + chemicalPlant.outputTanks[1].getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portsAcceptPowerFromCables(GameTestHelper helper) {
        UniNodespace.clearAll();
        ChemicalPlantEntity chemicalPlant = build(helper, CORE, FACING);
        if (chemicalPlant == null) { helper.fail("Chemical plant core was not created"); return; }

        ChemicalPlantLayout.Port port = ChemicalPlantLayout.ports(CORE).get(0);
        BlockPos cablePos = port.pos().relative(port.side());
        BlockPos sourcePos = cablePos.relative(port.side());
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("Missing power cable or source"); return; }
        source.power = 150_000L;
        chemicalPlant.power = 0L;

        for (int tick = 0; tick < 150; tick++) {
            cable.tick(helper.getLevel());
            UniNodespace.tick(helper.getLevel());
        }
        if (chemicalPlant.power != ChemicalPlantEntity.BASE_MAX_POWER
                || source.power != 150_000L - ChemicalPlantEntity.BASE_MAX_POWER) {
            helper.fail("Power did not flow through the port up to the 100000 HE ceiling: chemicalPlant="
                    + chemicalPlant.power + " source=" + source.power); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skippedRecipesAreAbsent(GameTestHelper helper) {
        List<ChemicalPlantRecipe> loaded = ChemicalPlantRecipes.all(helper.getLevel());
        if (loaded.size() != 12) { helper.fail("The port loaded " + loaded.size() + " chemical plant recipes instead of 12"); return; }
        if (ChemicalPlantRecipes.SKIPPED_NAMES.size() != 70) {
            helper.fail("The skip list has " + ChemicalPlantRecipes.SKIPPED_NAMES.size() + " entries instead of 70"); return;
        }
        if (ChemicalPlantRecipes.byId(helper.getLevel(), "hbm:chemical_plant/chem_peroxide") == null) {
            helper.fail("chem.peroxide is not loaded"); return;
        }
        for (String name : ChemicalPlantRecipes.SKIPPED_NAMES) {
            if (ChemicalPlantRecipes.byName(helper.getLevel(), name) != null) {
                helper.fail("Skipped recipe " + name + " was loaded anyway"); return;
            }
        }
        if (ChemicalPlantRecipes.byId(helper.getLevel(), "hbm:chemical_plant/chem_nitricacid") != null) {
            helper.fail("A skipped recipe id exists in the recipe manager"); return;
        }
        // COALCREOSOTE and ETHANOL are ported by the utility-machine slice since this test was
        // written; the chemical plant recipes that need them stay skipped (checked above).
        for (String fluid : new String[]{"SULFURIC_ACID", "LAVA"}) {
            if (!HbmFluids.fromName(fluid).isNone()) {
                helper.fail("Unported fluid " + fluid + " suddenly exists; the skip list is stale"); return;
            }
        }
        if (ChemicalPlantRecipes.available(helper.getLevel(), null).size() != 12) {
            helper.fail("A ported chemical plant recipe was given a blueprint pool"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ChemicalPlantEntity chemicalPlant = new ChemicalPlantEntity(BlockPos.ZERO, ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().defaultBlockState());
        chemicalPlant.power = 54_321L;
        chemicalPlant.maxPower = 100_000L;
        chemicalPlant.progress = 0.75D;
        chemicalPlant.didProcess = true;
        chemicalPlant.inputTanks[0].setTankType(HbmFluids.WATER);
        chemicalPlant.inputTanks[0].setFill(1_000);
        chemicalPlant.inputTanks[1].setTankType(HbmFluids.OIL);
        chemicalPlant.inputTanks[1].setFill(24_000);
        chemicalPlant.outputTanks[0].setTankType(HbmFluids.HYDROGEN);
        chemicalPlant.outputTanks[0].setFill(500);
        chemicalPlant.outputTanks[2].setTankType(HbmFluids.DIESEL);
        chemicalPlant.outputTanks[2].setFill(23_000);
        ChemicalPlantMenu menu = (ChemicalPlantMenu) chemicalPlant.createMenu(0, player.getInventory(), player);

        if (!chemicalPlant.getDisplayName().equals(Component.translatable("container.hbm.machineChemicalPlant"))) {
            helper.fail("The menu title is not container.hbm.machineChemicalPlant"); return;
        }
        if (menu.slots.size() != 58) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 58"); return; }
        int[][] expected = {{152, 81}, {35, 126}, {152, 108}, {152, 126},
                {8, 99}, {26, 99}, {44, 99}, {80, 99}, {98, 99}, {116, 99},
                {8, 54}, {26, 54}, {44, 54}, {8, 72}, {26, 72}, {44, 72},
                {80, 54}, {98, 54}, {116, 54}, {80, 72}, {98, 72}, {116, 72}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        int[] takeOnly = {7, 8, 9, 13, 14, 15, 19, 20, 21};
        for (int slot : takeOnly) {
            if (menu.slots.get(slot).mayPlace(new ItemStack(Items.BUCKET))) {
                helper.fail("Take-only slot " + slot + " accepts items"); return;
            }
        }
        int[] plain = {0, 1, 2, 3, 4, 5, 6, 10, 11, 12, 16, 17, 18};
        for (int slot : plain) {
            if (!menu.slots.get(slot).mayPlace(new ItemStack(Items.BUCKET))) {
                helper.fail("Plain slot " + slot + " rejects items"); return;
            }
        }
        if (menu.slots.get(22).x != 8 || menu.slots.get(22).y != 174 || menu.slots.get(40).x != 8
                || menu.slots.get(40).y != 210 || menu.slots.get(49).x != 8 || menu.slots.get(49).y != 232) {
            helper.fail("Player inventory is not at the original 176 x 256 coordinates"); return;
        }
        if (menu.power() != 54_321L || menu.maxPower() != 100_000L) { helper.fail("Menu power values are wrong"); return; }
        int[] fills = {1_000, 24_000, 0, 500, 0, 23_000};
        HbmFluid[] types = {HbmFluids.WATER, HbmFluids.OIL, HbmFluids.NONE, HbmFluids.HYDROGEN, HbmFluids.NONE, HbmFluids.DIESEL};
        for (int i = 0; i < 6; i++) {
            if (menu.tankFill(i) != fills[i] || menu.tankTypeId(i) != types[i].getId() || menu.tankCapacity(i) != 24_000) {
                helper.fail("Menu tank " + i + " does not mirror the block entity"); return;
            }
        }
        if (menu.progressPermille() != 750 || !menu.didProcess() || menu.recipeIndex() != -1) {
            helper.fail("Menu progress/processed/recipe index values are wrong"); return;
        }

        menu.slots.get(22).set(new ItemStack(Items.COBBLESTONE, 5));
        menu.quickMoveStack(player, 22);
        if (!menu.slots.get(4).getItem().is(Items.COBBLESTONE) || menu.slots.get(4).getItem().getCount() != 5) {
            helper.fail("Shift-clicking cobblestone did not reach input slot 4"); return;
        }
        menu.slots.get(23).set(new ItemStack(AssemblyRegistration.BLUEPRINTS.get()));
        menu.quickMoveStack(player, 23);
        if (!menu.slots.get(1).getItem().is(AssemblyRegistration.BLUEPRINTS.get())) {
            helper.fail("Shift-clicking a blueprint did not reach the schematic slot"); return;
        }
        menu.slots.get(24).set(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        menu.quickMoveStack(player, 24);
        if (!menu.slots.get(2).getItem().is(AssemblyRegistration.UPGRADE_SPEED_1.get())) {
            helper.fail("Shift-clicking an upgrade did not reach upgrade slot 2"); return;
        }
        helper.succeed();
    }

    private static ChemicalPlantEntity build(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing);
        BlockState state = ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().defaultBlockState().setValue(ChemicalPlantBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((ChemicalPlantBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof ChemicalPlantEntity chemicalPlant ? chemicalPlant : null;
    }
}

