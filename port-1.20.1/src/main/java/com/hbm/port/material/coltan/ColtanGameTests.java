package com.hbm.port.material.coltan;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Corrosive;
import com.hbm.port.api.fluid.trait.FT_Poison;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Viscous;
import com.hbm.port.machine.chemical.ChemicalPlantBlock;
import com.hbm.port.machine.chemical.ChemicalPlantEntity;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.machine.chemical.ChemicalPlantRegistration;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the coltan/niobium/tantalum slice: the five items and two blocks with their
 * original properties, the {@code fragment_coltan} ore drops and block/item tags, the block
 * one-to-nine pairing, the original overworld generation (count 2, size 4, height 15..54), the
 * three chemical plant recipes with their exact items, fluids, counts, duration and power, the
 * PEROXIDE/PAIN traits, and the recipes that remain skipped.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ColtanGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 6, 8);
    private static final String CLEANING = "hbm:chemical_plant/chem_coltancleaning";
    private static final String PAIN = "hbm:chemical_plant/chem_coltanpain";
    private static final String CRYSTAL = "hbm:chemical_plant/chem_coltancrystal";

    @GameTest(template = "empty")
    public static void itemsAndBlocksKeepOriginalProperties(GameTestHelper helper) {
        for (String name : ColtanRegistration.ITEM_NAMES) {
            Item item = ColtanRegistration.item(name);
            if (item == null) { helper.fail("Missing item " + name); return; }
            if (!item.getDescriptionId().equals("item.hbm." + name)) {
                helper.fail("Item " + name + " uses the key " + item.getDescriptionId()); return;
            }
            if (new ItemStack(item).getMaxStackSize() != 64) {
                helper.fail("Item " + name + " does not stack to 64"); return;
            }
        }
        for (String name : ColtanRegistration.BLOCK_NAMES) {
            Block block = ColtanRegistration.block(name);
            if (block == null) { helper.fail("Missing block " + name); return; }
            if (!(block.asItem() instanceof BlockItem) || ColtanRegistration.item(name) != block.asItem()) {
                helper.fail("Block " + name + " has no matching block item"); return;
            }
            if (!block.getDescriptionId().equals("block.hbm." + name)) {
                helper.fail("Block " + name + " uses the key " + block.getDescriptionId()); return;
            }
        }

        Block ore = ColtanRegistration.block("ore_coltan");
        Block metal = ColtanRegistration.block("block_coltan");
        if (ore.defaultDestroyTime() != 15.0F || ore.getExplosionResistance() != 10.0F
                || ore.defaultBlockState().getSoundType() != SoundType.STONE) {
            helper.fail("ore_coltan is not hardness 15 / resistance 10 / stone sound"); return;
        }
        if (metal.defaultDestroyTime() != 5.0F || metal.getExplosionResistance() != 50.0F
                || metal.defaultBlockState().getSoundType() != SoundType.METAL) {
            helper.fail("block_coltan is not hardness 5 / resistance 50 / metal sound"); return;
        }
        if (!ore.defaultBlockState().requiresCorrectToolForDrops() || !metal.defaultBlockState().requiresCorrectToolForDrops()) {
            helper.fail("A coltan block does not require the correct tool"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oreDropsFragmentAndBlocksCarryOriginalTags(GameTestHelper helper) {
        Block ore = ColtanRegistration.block("ore_coltan");
        Block metal = ColtanRegistration.block("block_coltan");
        Item fragment = ColtanRegistration.item("fragment_coltan");

        List<ItemStack> drops = Block.getDrops(ore.defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null,
                new ItemStack(Items.IRON_PICKAXE));
        if (drops.size() != 1 || !drops.get(0).is(fragment) || drops.get(0).getCount() != 1) {
            helper.fail("ore_coltan does not drop exactly one fragment_coltan: " + drops); return;
        }
        List<ItemStack> metalDrops = Block.getDrops(metal.defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null,
                new ItemStack(Items.IRON_PICKAXE));
        if (metalDrops.size() != 1 || !metalDrops.get(0).is(ColtanRegistration.item("block_coltan"))) {
            helper.fail("block_coltan does not drop itself: " + metalDrops); return;
        }
        if (!ore.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)
                || !metal.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("A coltan block is missing the pickaxe tag"); return;
        }
        if (!metal.defaultBlockState().is(BlockTags.BEACON_BASE_BLOCKS)) {
            helper.fail("block_coltan is not a beacon base"); return;
        }

        checkItemTag(helper, "ores/coltan", new ItemStack(ore));
        checkItemTag(helper, "ingots/coltan", new ItemStack(fragment));
        checkItemTag(helper, "dusts/coltan", new ItemStack(ColtanRegistration.item("powder_coltan_ore")));
        checkItemTag(helper, "storage_blocks/coltan", new ItemStack(metal));
        checkItemTag(helper, "gems/tantalum", new ItemStack(ColtanRegistration.item("gem_tantalium")));
        helper.succeed();
    }

    private static void checkItemTag(GameTestHelper helper, String path, ItemStack stack) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
        if (!stack.is(tag)) helper.fail("Missing forge tag " + path + " for " + stack);
    }

    @GameTest(template = "empty")
    public static void blockAndFragmentRecipesKeepOriginalCounts(GameTestHelper helper) {
        Item fragment = ColtanRegistration.item("fragment_coltan");
        Item block = ColtanRegistration.item("block_coltan");
        checkCrafting(helper, "block_coltan", new ItemStack(fragment), new ItemStack(block, 1));
        checkCrafting(helper, "fragment_coltan_from_block_coltan", new ItemStack(block), new ItemStack(fragment, 9));
        helper.succeed();
    }

    private static void checkCrafting(GameTestHelper helper, String name, ItemStack ingredient, ItemStack expected) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", name)).orElse(null);
        if (recipe == null) { helper.fail("Missing recipe " + name); return; }
        ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!ItemStack.isSameItemSameTags(result, expected) || result.getCount() != expected.getCount()
                || recipe.getIngredients().stream().anyMatch(input -> !input.test(ingredient))) {
            helper.fail("Incorrect recipe " + name + ": " + result);
        }
    }

    @GameTest(template = "empty")
    public static void worldgenKeepsOriginalParameters(GameTestHelper helper) {
        PlacedFeature placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .getOptional(new ResourceLocation("hbm", "ore_coltan")).orElse(null);
        var configuredFeature = helper.getLevel().registryAccess()
                .registryOrThrow(Registries.CONFIGURED_FEATURE).getOptional(new ResourceLocation("hbm", "ore_coltan"))
                .orElse(null);
        if (placed == null || configuredFeature == null || !(configuredFeature.config() instanceof OreConfiguration configured)) {
            helper.fail("Missing the hbm:ore_coltan worldgen entries"); return;
        }
        if (configured.size != 4) { helper.fail("ore_coltan vein size is " + configured.size + " instead of 4"); return; }
        if (configured.targetStates.isEmpty()
                || !configured.targetStates.get(0).state.is(ColtanRegistration.block("ore_coltan"))) {
            helper.fail("ore_coltan does not generate itself into stone"); return;
        }
        CountPlacement count = (CountPlacement) placed.placement().stream()
                .filter(modifier -> modifier instanceof CountPlacement).findFirst().orElse(null);
        HeightRangePlacement height = (HeightRangePlacement) placed.placement().stream()
                .filter(modifier -> modifier instanceof HeightRangePlacement).findFirst().orElse(null);
        if (count == null || height == null) { helper.fail("ore_coltan is missing its count or height placement"); return; }
        JsonElement countJson = CountPlacement.CODEC.encodeStart(JsonOps.INSTANCE, count).result().orElseThrow();
        JsonElement heightJson = HeightRangePlacement.CODEC.encodeStart(JsonOps.INSTANCE, height).result().orElseThrow();
        if (!countJson.toString().contains("\"count\":2")) {
            helper.fail("ore_coltan does not use the original count of 2: " + countJson); return;
        }
        if (!heightJson.toString().contains("\"absolute\":15") || !heightJson.toString().contains("\"absolute\":54")) {
            helper.fail("ore_coltan does not use the original 15..54 height range: " + heightJson); return;
        }
        var plains = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        if (plains.getGenerationSettings().features().stream().flatMap(set -> set.stream())
                .noneMatch(feature -> feature.value() == placed)) {
            helper.fail("ore_coltan is not generated in the plains biome"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chemicalPlantRecipesKeepOriginalValues(GameTestHelper helper) {
        ChemicalPlantRecipe cleaning = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.coltancleaning");
        ChemicalPlantRecipe pain = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.coltanpain");
        ChemicalPlantRecipe crystal = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.coltancrystal");
        if (cleaning == null || pain == null || crystal == null) { helper.fail("A coltan chemical plant recipe is missing"); return; }
        if (!cleaning.getId().toString().equals(CLEANING) || !pain.getId().toString().equals(PAIN)
                || !crystal.getId().toString().equals(CRYSTAL)) {
            helper.fail("A coltan chemical plant recipe has the wrong id"); return;
        }

        if (cleaning.itemInputCount() != 2 || cleaning.itemInput(0).count() != 2
                || !cleaning.itemInput(0).ingredient().test(new ItemStack(ColtanRegistration.item("powder_coltan_ore")))
                || cleaning.itemInput(1).count() != 1
                || !cleaning.itemInput(1).ingredient().test(new ItemStack(HbmPort.POWDER_COAL.get()))) {
            helper.fail("chem.coltancleaning is not 2 crushed coltan + 1 coal dust"); return;
        }
        if (cleaning.fluidInputCount() != 2 || cleaning.fluidInput(0).fluid() != HbmFluids.PEROXIDE
                || cleaning.fluidInput(0).amount() != 250 || cleaning.fluidInput(1).fluid() != HbmFluids.HYDROGEN
                || cleaning.fluidInput(1).amount() != 500) {
            helper.fail("chem.coltancleaning is not 250 PEROXIDE + 500 HYDROGEN"); return;
        }
        if (cleaning.itemOutputCount() != 3
                || !cleaning.itemOutput(0).stack().is(ColtanRegistration.item("powder_coltan"))
                || !cleaning.itemOutput(1).stack().is(com.hbm.port.material.ExtraMaterialsRegistration.item("powder_niobium"))
                || !cleaning.itemOutput(2).stack().is(ColtanRegistration.item("dust"))) {
            helper.fail("chem.coltancleaning does not output purified tantalite + niobium powder + dust"); return;
        }
        if (cleaning.fluidOutputCount() != 1 || cleaning.fluidOutput(0).fluid() != HbmFluids.WATER
                || cleaning.fluidOutput(0).amount() != 500) {
            helper.fail("chem.coltancleaning is not 500 WATER"); return;
        }
        if (cleaning.duration() != 60 || cleaning.power() != 100L) { helper.fail("chem.coltancleaning is not 60t / 100 HE/t"); return; }

        if (pain.itemInputCount() != 2 || pain.itemInput(0).count() != 1
                || !pain.itemInput(0).ingredient().test(new ItemStack(ColtanRegistration.item("powder_coltan")))
                || pain.itemInput(1).count() != 1
                || !pain.itemInput(1).ingredient().test(new ItemStack(HbmPort.FLUORITE.get()))) {
            helper.fail("chem.coltanpain is not 1 purified tantalite + 1 fluorite"); return;
        }
        if (pain.fluidInputCount() != 2 || pain.fluidInput(0).fluid() != HbmFluids.GAS
                || pain.fluidInput(0).amount() != 1000 || pain.fluidInput(1).fluid() != HbmFluids.OXYGEN
                || pain.fluidInput(1).amount() != 500) {
            helper.fail("chem.coltanpain is not 1000 GAS + 500 OXYGEN"); return;
        }
        if (pain.fluidOutputCount() != 1 || pain.fluidOutput(0).fluid() != HbmFluids.PAIN
                || pain.fluidOutput(0).amount() != 1000 || pain.itemOutputCount() != 0) {
            helper.fail("chem.coltanpain is not 1000 PAIN"); return;
        }
        if (pain.duration() != 120 || pain.power() != 100L) { helper.fail("chem.coltanpain is not 120t / 100 HE/t"); return; }

        if (crystal.itemInputCount() != 0 || crystal.fluidInputCount() != 2
                || crystal.fluidInput(0).fluid() != HbmFluids.PAIN || crystal.fluidInput(0).amount() != 1000
                || crystal.fluidInput(1).fluid() != HbmFluids.PEROXIDE || crystal.fluidInput(1).amount() != 500) {
            helper.fail("chem.coltancrystal is not 1000 PAIN + 500 PEROXIDE"); return;
        }
        if (crystal.itemOutputCount() != 2
                || !crystal.itemOutput(0).stack().is(ColtanRegistration.item("gem_tantalium"))
                || crystal.itemOutput(0).stack().getCount() != 1
                || !crystal.itemOutput(1).stack().is(ColtanRegistration.item("dust"))
                || crystal.itemOutput(1).stack().getCount() != 3) {
            helper.fail("chem.coltancrystal is not 1 tantalum polycrystal + 3 dust"); return;
        }
        if (crystal.fluidOutputCount() != 1 || crystal.fluidOutput(0).fluid() != HbmFluids.WATER
                || crystal.fluidOutput(0).amount() != 250) {
            helper.fail("chem.coltancrystal is not 250 WATER"); return;
        }
        if (crystal.duration() != 80 || crystal.power() != 100L) { helper.fail("chem.coltancrystal is not 80t / 100 HE/t"); return; }

        if (ChemicalPlantRecipes.byName(helper.getLevel(), "chem.peroxide") != null) {
            helper.fail("chem.peroxide was ported although only the three coltan recipes are in this slice"); return;
        }
        for (String skipped : new String[]{"chem.coltancleaning", "chem.coltanpain", "chem.coltancrystal"}) {
            if (ChemicalPlantRecipes.SKIPPED_NAMES.contains(skipped)) {
                helper.fail("Ported recipe " + skipped + " is still on the skip list"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void cleaningCompletesWithExactOutputs(GameTestHelper helper) {
        ChemicalPlantEntity plant = build(helper);
        if (plant == null) { helper.fail("Chemical plant core was not created"); return; }
        plant.setRecipe(CLEANING, false);
        plant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, new ItemStack(ColtanRegistration.item("powder_coltan_ore"), 2));
        plant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT + 1, new ItemStack(HbmPort.POWDER_COAL.get()));
        plant.inputTanks[0].setTankType(HbmFluids.PEROXIDE);
        plant.inputTanks[0].setFill(250);
        plant.inputTanks[1].setTankType(HbmFluids.HYDROGEN);
        plant.inputTanks[1].setFill(500);
        plant.power = ChemicalPlantEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 59; tick++) plant.tick();
        if (plant.progress < 0.983D || plant.progress > 0.984D) {
            helper.fail("59 ticks of the 60-tick cleaning reached progress " + plant.progress); return;
        }
        plant.tick();
        if (!plant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT).isEmpty()
                || !plant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT + 1).isEmpty()) {
            helper.fail("The coltan and coal dust were not consumed"); return;
        }
        if (plant.inputTanks[0].getFill() != 0 || plant.inputTanks[1].getFill() != 0) {
            helper.fail("The peroxide or hydrogen was not consumed"); return;
        }
        if (!plant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT).is(ColtanRegistration.item("powder_coltan"))
                || !plant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT + 1).is(
                        com.hbm.port.material.ExtraMaterialsRegistration.item("powder_niobium"))
                || !plant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT + 2).is(ColtanRegistration.item("dust"))) {
            helper.fail("chem.coltancleaning produced the wrong item outputs"); return;
        }
        if (plant.outputTanks[0].getTankType() != HbmFluids.WATER || plant.outputTanks[0].getFill() != 500) {
            helper.fail("chem.coltancleaning did not produce 500 WATER"); return;
        }
        if (plant.power != ChemicalPlantEntity.BASE_MAX_POWER - 60L * 100L) {
            helper.fail("chem.coltancleaning cost " + (ChemicalPlantEntity.BASE_MAX_POWER - plant.power) + " HE"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void painAndCrystalCompleteWithExactOutputs(GameTestHelper helper) {
        ChemicalPlantEntity plant = build(helper);
        if (plant == null) { helper.fail("Chemical plant core was not created"); return; }
        plant.setRecipe(PAIN, false);
        plant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT, new ItemStack(ColtanRegistration.item("powder_coltan")));
        plant.setItem(ChemicalPlantEntity.SLOT_ITEM_INPUT + 1, new ItemStack(HbmPort.FLUORITE.get()));
        plant.inputTanks[0].setTankType(HbmFluids.GAS);
        plant.inputTanks[0].setFill(1000);
        plant.inputTanks[1].setTankType(HbmFluids.OXYGEN);
        plant.inputTanks[1].setFill(500);
        plant.power = ChemicalPlantEntity.BASE_MAX_POWER;

        for (int tick = 0; tick < 125; tick++) plant.tick();
        if (!plant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT).isEmpty()
                || !plant.getItem(ChemicalPlantEntity.SLOT_ITEM_INPUT + 1).isEmpty()) {
            helper.fail("chem.coltanpain did not consume its items"); return;
        }
        if (plant.outputTanks[0].getTankType() != HbmFluids.PAIN || plant.outputTanks[0].getFill() != 1000) {
            helper.fail("chem.coltanpain did not produce 1000 PAIN: " + plant.outputTanks[0].getTankType()
                    + "/" + plant.outputTanks[0].getFill()); return;
        }

        plant.setRecipe(CRYSTAL, false);
        plant.tick();
        plant.inputTanks[0].setTankType(HbmFluids.PAIN);
        plant.inputTanks[0].setFill(1000);
        plant.inputTanks[1].setTankType(HbmFluids.PEROXIDE);
        plant.inputTanks[1].setFill(500);
        plant.power = ChemicalPlantEntity.BASE_MAX_POWER;
        for (int tick = 0; tick < 85; tick++) plant.tick();

        if (!plant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT).is(ColtanRegistration.item("gem_tantalium"))
                || !plant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT + 1).is(ColtanRegistration.item("dust"))
                || plant.getItem(ChemicalPlantEntity.SLOT_ITEM_OUTPUT + 1).getCount() != 3) {
            helper.fail("chem.coltancrystal produced the wrong item outputs"); return;
        }
        if (plant.inputTanks[0].getFill() != 0 || plant.inputTanks[1].getFill() != 0) {
            helper.fail("chem.coltancrystal did not consume PAIN and PEROXIDE"); return;
        }
        if (plant.outputTanks[0].getTankType() != HbmFluids.WATER || plant.outputTanks[0].getFill() != 250) {
            helper.fail("chem.coltancrystal did not produce 250 WATER: " + plant.outputTanks[0].getTankType()
                    + "/" + plant.outputTanks[0].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void peroxideAndPainKeepOriginalTraits(GameTestHelper helper) {
        HbmFluid peroxide = HbmFluids.PEROXIDE;
        HbmFluid pain = HbmFluids.PAIN;
        if (peroxide.getId() != 24 || !peroxide.getName().equals("PEROXIDE")
                || peroxide.getColor() != 0xFFF7AA || peroxide.getTemperature() != HbmFluid.ROOM_TEMPERATURE
                || peroxide.isAcid() || !peroxide.hasTrait(FT_Liquid.class)) {
            helper.fail("PEROXIDE does not keep the original colour/temperature/liquid state"); return;
        }
        FT_Corrosive peroxideCorrosive = peroxide.getTrait(FT_Corrosive.class);
        if (peroxideCorrosive == null || peroxideCorrosive.getRating() != 40) {
            helper.fail("PEROXIDE does not keep FT_Corrosive(40)"); return;
        }
        if (pain.getId() != 25 || !pain.getName().equals("PAIN")
                || pain.getColor() != 0x938541 || pain.getTemperature() != 300
                || !pain.isAcid() || !pain.hasTrait(FT_Liquid.class) || !pain.hasTrait(FT_Viscous.class)) {
            helper.fail("PAIN does not keep the original colour/temperature/acid/viscous state"); return;
        }
        FT_Corrosive painCorrosive = pain.getTrait(FT_Corrosive.class);
        FT_Poison painPoison = pain.getTrait(FT_Poison.class);
        if (painCorrosive == null || painCorrosive.getRating() != 30
                || painPoison == null || !painPoison.isWithering() || painPoison.getLevel() != 2) {
            helper.fail("PAIN does not keep FT_Corrosive(30) and FT_Poison(true, 2)"); return;
        }
        if (HbmFluids.fromName("PEROXIDE") != peroxide || HbmFluids.fromId(24) != peroxide
                || HbmFluids.fromName("PAIN") != pain || HbmFluids.fromId(25) != pain) {
            helper.fail("The coltan fluids cannot be resolved by name or id"); return;
        }
        helper.succeed();
    }

    private static ChemicalPlantEntity build(GameTestHelper helper) {
        BlockPos anchor = CORE.relative(FACING);
        BlockState state = ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().defaultBlockState()
                .setValue(ChemicalPlantBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((ChemicalPlantBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(CORE)) instanceof ChemicalPlantEntity plant ? plant : null;
    }
}
