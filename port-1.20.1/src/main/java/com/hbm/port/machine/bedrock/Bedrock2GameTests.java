package com.hbm.port.machine.bedrock;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.depth.DepthRegistration;
import com.hbm.port.machine.electrolyser.ElectrolyserBlock;
import com.hbm.port.machine.electrolyser.ElectrolyserEntity;
import com.hbm.port.machine.electrolyser.ElectrolyserMetalRecipe;
import com.hbm.port.machine.electrolyser.ElectrolyserRegistration;
import com.hbm.port.machine.excavator.DrillType;
import com.hbm.port.machine.excavator.ExcavatorBlock;
import com.hbm.port.machine.excavator.ExcavatorEntity;
import com.hbm.port.machine.excavator.ExcavatorRegistration;
import com.hbm.port.machine.foundry.FoundryBasinEntity;
import com.hbm.port.machine.foundry.FoundryRegistration;
import com.hbm.port.machine.foundry.ItemMold;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenStack;
import com.hbm.port.machine.oreproc.ArcFurnaceRecipes;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import com.hbm.port.machine.slopperradiolysis.BedrockOreBaseItem;
import com.hbm.port.machine.slopperradiolysis.BedrockOreGrade;
import com.hbm.port.machine.slopperradiolysis.BedrockOreItem;
import com.hbm.port.machine.slopperradiolysis.BedrockOreType;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the bedrock2 slice: the {@code ore_bedrock} block and its NBT entity, the
 * faithful 1.7.10 Perlin ore levels, {@code BedrockOre.generate/generateAuto} placement with the
 * exact coin-flip and depth-rock shell, the nether weighted definitions, the live electrolyser
 * metal branch (18 crystal entries, buffers, pour), the excavator bedrock vein, and the arc
 * furnace dead-entry status with the updated table counts.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Bedrock2GameTests {

    @GameTest(template = "empty", batch = "bedrock2")
    public static void oreBedrockBlockRegistrationAssetsAndDrops(GameTestHelper helper) {
        Block block = BedrockRegistration.ORE_BEDROCK.get();
        if (!"hbm:ore_bedrock".equals(BuiltInRegistries.BLOCK.getKey(block).toString())
                || !"hbm:ore_bedrock".equals(ForgeRegistries.ITEMS.getKey(BedrockRegistration.ORE_BEDROCK_ITEM.get()).toString())
                || BedrockRegistration.ORE_BEDROCK_ENTITY.get() == null) {
            helper.fail("ore_bedrock block/item/block-entity lost its original id"); return;
        }
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), block);
        var state = level.getBlockState(pos);
        if (state.getDestroySpeed(level, pos) != -1.0F || block.getExplosionResistance() != 1_000_000.0F
                || block.getSoundType(state) != SoundType.STONE) {
            helper.fail("ore_bedrock is not unbreakable / 1,000,000 resistant / stone-sounded"); return;
        }
        if (!block.getLootTable().equals(BuiltInLootTables.EMPTY)
                || !Block.getDrops(state, level, pos, null).isEmpty()) {
            helper.fail("ore_bedrock drops something (original getItemDropped is null)"); return;
        }
        if (!(level.getBlockEntity(pos) instanceof BedrockOreEntity)) {
            helper.fail("ore_bedrock has no TileEntityBedrockOre"); return;
        }
        if (!exists("blockstates/ore_bedrock.json") || !exists("models/block/ore_bedrock.json")
                || !exists("models/item/ore_bedrock.json")) {
            helper.fail("ore_bedrock blockstate/models are missing"); return;
        }
        for (int i = 1; i <= 10; i++) {
            if (!exists("textures/block/ore_random_" + i + ".png")) {
                helper.fail("ore_random_" + i + " overlay texture is missing"); return;
            }
        }
        if (!readResource("models/block/ore_bedrock.json").contains("minecraft:block/bedrock")) {
            helper.fail("ore_bedrock does not render the bedrock pass texture"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock2")
    public static void oreBedrockEntityNbtRoundTripAndFallback(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), BedrockRegistration.ORE_BEDROCK.get());
        BedrockOreEntity ore = (BedrockOreEntity) level.getBlockEntity(pos);
        ore.resource = new ItemStack(Items.GLOWSTONE_DUST, 4);
        ore.acidFluid = HbmFluids.WATER;
        ore.acidAmount = 1_000;
        ore.tier = 3;
        ore.setStyle(0xF9FF4D, 7);

        CompoundTag saved = ore.saveWithFullMetadata();
        if (!"minecraft:glowstone_dust".equals(saved.getString("0id")) || saved.getByte("size") != 4
                || saved.getShort("meta") != 0 || saved.getInt("fluid") != HbmFluids.WATER.getId()
                || saved.getInt("amount") != 1_000 || saved.getInt("tier") != 3
                || saved.getInt("color") != 0xF9FF4D || saved.getInt("shape") != 7) {
            helper.fail("ore_bedrock NBT does not keep the original keys: " + saved); return;
        }
        BedrockOreEntity loaded = new BedrockOreEntity(BlockPos.ZERO, BedrockRegistration.ORE_BEDROCK.get().defaultBlockState());
        loaded.load(saved);
        if (!loaded.resource.is(Items.GLOWSTONE_DUST) || loaded.resource.getCount() != 4
                || loaded.acidFluid != HbmFluids.WATER || loaded.acidAmount != 1_000
                || loaded.tier != 3 || loaded.color != 0xF9FF4D || loaded.shape != 7) {
            helper.fail("ore_bedrock NBT did not round-trip"); return;
        }
        // A bedrock-ore variant resource keeps its meta (the 1.7.10 damage value).
        ore.resource = BedrockOreItem.make(BedrockOreGrade.PRIMARY_FIRST, BedrockOreType.RARE_EARTH, 2);
        ore.acidFluid = null;
        CompoundTag variantSaved = ore.saveWithFullMetadata();
        if (variantSaved.getShort("meta") != 178 || variantSaved.contains("fluid")) {
            helper.fail("variant ore_bedrock meta/acid keys are wrong: " + variantSaved); return;
        }
        loaded.load(variantSaved);
        if (BedrockOreItem.meta(loaded.resource) != 178 || loaded.resource.getCount() != 2 || loaded.acidFluid != null) {
            helper.fail("variant resource did not round-trip through ore_bedrock NBT"); return;
        }
        // Unknown item id: the original falls back to powder_iron.
        CompoundTag broken = new CompoundTag();
        broken.putString("0id", "hbm:no_such_item_xyz");
        broken.putByte("size", (byte) 3);
        loaded.load(broken);
        if (!loaded.resource.is(item("powder_iron")) || loaded.resource.getCount() != 1) {
            helper.fail("unknown ore_bedrock resource did not fall back to powder_iron: " + loaded.resource); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock2")
    public static void perlinLevelsMatchFaithful1710(GameTestHelper helper) {
        // Reference values of the 1.7.10 NoiseGeneratorPerlin/NoiseGeneratorSimplex stack
        // (java.util.Random seeds 2114043 / 2082127+ordinal, 4 octaves, 0.01 scale, chunk snap).
        checkLevel(helper, 100, -50, BedrockOreType.LIGHT_METAL, 0.806848475794423);
        checkLevel(helper, 100, -50, BedrockOreType.RARE_EARTH, 0.9263289795868188);
        checkLevel(helper, 0, 0, BedrockOreType.LIGHT_METAL, 5.534917097541017e-05);
        checkLevel(helper, -37, 123, BedrockOreType.CRYSTALLINE, 0.059814289431489004);
        checkLevel(helper, 1000, 2000, BedrockOreType.HEAVY_METAL, 1.6238049201766729);
        double snapped = BedrockOreBaseItem.getOreLevel(103, -61, BedrockOreType.LIGHT_METAL);
        if (Math.abs(snapped - 0.806848475794423) > 1e-12) {
            helper.fail("chunk-centre snap changed the level: " + snapped); return;
        }
        if (BedrockOreGeneration.getTier(0.75) != 1 || BedrockOreGeneration.getTier(0.76) != 2
                || BedrockOreGeneration.getTier(1.0) != 2 || BedrockOreGeneration.getTier(1.01) != 3
                || BedrockOreGeneration.getTier(1.5) != 3 || BedrockOreGeneration.getTier(1.51) != 4) {
            helper.fail("bore tier thresholds are not >0.75/>1/>1.5"); return;
        }
        if (BedrockOreGeneration.getBoreFluid(0.5) != null
                || BedrockOreGeneration.getBoreFluid(0.76) != HbmFluids.WATER
                || BedrockOreGeneration.getBoreFluid(1.01) != HbmFluids.SULFURIC_ACID
                || BedrockOreGeneration.getBoreFluid(1.51) != HbmFluids.SOLVENT
                || BedrockOreGeneration.boreAmount(2) != 1_000 || BedrockOreGeneration.boreAmount(3) != 1_000
                || BedrockOreGeneration.boreAmount(4) != 2_000) {
            helper.fail("bore fluids/amounts are not WATER 1000 / SULFURIC_ACID 1000 / SOLVENT 2000"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock2")
    public static void generationAutoPlacesOreAndDepthRock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = helper.absolutePos(new BlockPos(4, 1, 4));
        int layerY = centre.getY();
        fillBedrockLayer(level, centre, 3);
        fillStoneShell(level, centre, layerY);
        int placed = BedrockOreGeneration.generateAuto(level, centre.getX(), centre.getZ(), layerY,
                RandomSource.create(42L));
        Block oreBlock = BedrockRegistration.ORE_BEDROCK.get();
        int count = 0;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos pos = centre.offset(dx, 0, dz);
            if (level.getBlockState(pos).is(oreBlock)) count++;
        }
        if (count != placed || placed < 1 || placed > 9) {
            helper.fail("generateAuto placed " + placed + " but the 3x3 holds " + count); return;
        }
        int tier = BedrockOreGeneration.getTier(BedrockOreGeneration.totalLevel(centre.getX(), centre.getZ()));
        if (!(level.getBlockEntity(centre) instanceof BedrockOreEntity ore)
                || !level.getBlockState(centre).is(oreBlock)
                || !ore.resource.is(SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get())
                || ore.resource.getCount() != 1 || ore.resource.hasTag()
                || ore.tier != tier || ore.acidFluid != BedrockOreGeneration.boreFluid(tier)
                || ore.acidAmount != BedrockOreGeneration.boreAmount(tier)
                || ore.color != 0xD78A16 || ore.shape < 0 || ore.shape > 9) {
            helper.fail("generateAuto centre entity does not keep the original values"); return;
        }
        Block depth = DepthRegistration.STONE_DEPTH.get();
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            for (int dy = 1; dy <= 6; dy++) {
                BlockPos pos = centre.offset(dx, dy, dz);
                Block expected = dy < 3 ? depth : Blocks.STONE;
                if (!level.getBlockState(pos).is(expected)) {
                    helper.fail("depth shell at " + pos + " is " + level.getBlockState(pos) + " instead of " + expected);
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock2")
    public static void generationSeededPatternIsExact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = helper.absolutePos(new BlockPos(4, 1, 4));
        int layerY = centre.getY();
        fillBedrockLayer(level, centre, 3);
        fillStoneShell(level, centre, layerY);
        // One layer cell is stone: it is skipped without consuming a coin flip, like the original.
        level.setBlockAndUpdate(centre.offset(-1, 0, -1), Blocks.STONE.defaultBlockState());
        // Bedrock cells high in the shell (iy >= 3) are still replaced by depth rock.
        level.setBlockAndUpdate(centre.offset(3, 3, 3), Blocks.BEDROCK.defaultBlockState());
        level.setBlockAndUpdate(centre.offset(3, 6, 3), Blocks.BEDROCK.defaultBlockState());

        RandomSource reference = RandomSource.create(777L);
        Set<BlockPos> expectedCells = new HashSet<>();
        Map<BlockPos, Integer> expectedShapes = new HashMap<>();
        for (int ix = centre.getX() - 1; ix <= centre.getX() + 1; ix++) {
            for (int iz = centre.getZ() - 1; iz <= centre.getZ() + 1; iz++) {
                BlockPos pos = new BlockPos(ix, layerY, iz);
                if (!level.getBlockState(pos).is(Blocks.BEDROCK)) continue;
                if ((ix == centre.getX() && iz == centre.getZ()) || reference.nextBoolean()) {
                    expectedCells.add(pos);
                    expectedShapes.put(pos, reference.nextInt(10));
                }
            }
        }
        ItemStack resource = new ItemStack(Items.GLOWSTONE_DUST, 4);
        int placed = BedrockOreGeneration.generate(level, centre.getX(), centre.getZ(), layerY, resource,
                null, 0, 0xF9FF4D, 1, DepthRegistration.STONE_DEPTH_NETHER.get(), RandomSource.create(777L));
        if (placed != expectedCells.size()) {
            helper.fail("seeded generate placed " + placed + " instead of " + expectedCells.size()); return;
        }
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            BlockPos pos = centre.offset(dx, 0, dz);
            boolean isOre = level.getBlockState(pos).is(BedrockRegistration.ORE_BEDROCK.get());
            if (isOre != expectedCells.contains(pos)) {
                helper.fail("seeded pattern mismatch at " + pos + ": ore=" + isOre); return;
            }
            if (isOre) {
                BedrockOreEntity ore = (BedrockOreEntity) level.getBlockEntity(pos);
                if (ore == null || ore.shape != expectedShapes.get(pos)
                        || !ore.resource.is(Items.GLOWSTONE_DUST) || ore.resource.getCount() != 4
                        || ore.acidFluid != null || ore.tier != 1 || ore.color != 0xF9FF4D) {
                    helper.fail("seeded ore entity at " + pos + " kept wrong values"); return;
                }
            }
        }
        Block depth = DepthRegistration.STONE_DEPTH_NETHER.get();
        if (!level.getBlockState(centre.offset(3, 3, 3)).is(depth)
                || !level.getBlockState(centre.offset(3, 6, 3)).is(depth)
                || !level.getBlockState(centre.offset(-1, 0, -1)).is(Blocks.STONE)) {
            helper.fail("seeded depth-rock shell kept wrong values"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock2")
    public static void netherDefinitionsAndPick(GameTestHelper helper) {
        List<BedrockOreGeneration.WeightedDef> defs = BedrockOreGeneration.netherDefs();
        if (defs.size() != 3
                || !defs.get(0).stack().is(Items.GLOWSTONE_DUST) || defs.get(0).stack().getCount() != 4
                || defs.get(0).color() != 0xF9FF4D || defs.get(0).tier() != 1 || defs.get(0).weight() != 100
                || !defs.get(1).stack().is(item("powder_fire")) || defs.get(1).stack().getCount() != 4
                || defs.get(1).color() != 0xD7341F || defs.get(1).tier() != 1 || defs.get(1).weight() != 50
                || !defs.get(2).stack().is(Items.QUARTZ) || defs.get(2).stack().getCount() != 4
                || defs.get(2).color() != 0xF0EFDD || defs.get(2).tier() != 1 || defs.get(2).weight() != 100) {
            helper.fail("nether bedrock definitions are not glowstone 100 / powder_fire 50 / quartz 100"); return;
        }
        ServerLevel level = helper.getLevel();
        BlockPos centre = helper.absolutePos(new BlockPos(4, 1, 4));
        fillBedrockLayer(level, centre, 3);
        fillStoneShell(level, centre, centre.getY());
        RandomSource reference = RandomSource.create(99L);
        int roll = reference.nextInt(250);
        BedrockOreGeneration.WeightedDef picked = defs.get(2);
        for (BedrockOreGeneration.WeightedDef def : defs) {
            if (roll < def.weight()) { picked = def; break; }
            roll -= def.weight();
        }
        int placed = BedrockOreGeneration.generateNether(level, centre.getX(), centre.getZ(), centre.getY(),
                RandomSource.create(99L));
        if (placed < 1 || !(level.getBlockEntity(centre) instanceof BedrockOreEntity ore)
                || !ore.resource.is(picked.stack().getItem()) || ore.resource.getCount() != 4
                || ore.color != picked.color() || ore.tier != 1 || ore.acidFluid != null
                || !level.getBlockState(centre.offset(0, 1, 0)).is(DepthRegistration.STONE_DEPTH_NETHER.get())) {
            helper.fail("nether pick did not place the weighted definition with stone_depth_nether"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock2")
    public static void electrolyserCrystalRecipesAreExact(GameTestHelper helper) {
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(ElectrolyserRegistration.ELECTROLYSER_METAL_TYPE.get()).size() != 36) {
            helper.fail("The electrolyser metal table is not 36 entries (18 bedrock + 18 crystal)"); return;
        }
        // id, output1 material, output1 quanta, output2 material, output2 quanta, byproducts "item:count,..."
        Object[][] table = {
                {"crystal_iron", "Iron", 432, "Titanium", 144, "powder_lithium_tiny:3"},
                {"crystal_gold", "Gold", 432, "Lead", 144, "powder_lithium_tiny:3,ingot_mercury:2"},
                {"crystal_uranium", "Uranium", 432, "Radium226", 32, "powder_lithium_tiny:3"},
                {"crystal_thorium", "Thorium232", 432, "Uranium", 144, "powder_lithium_tiny:3"},
                {"crystal_plutonium", "Plutonium", 432, "Polonium210", 144, "powder_lithium_tiny:3"},
                {"crystal_titanium", "Titanium", 432, "Iron", 144, "powder_lithium_tiny:3"},
                {"crystal_copper", "Copper", 432, "Lead", 32, "powder_lithium_tiny:3,sulfur:2"},
                {"crystal_tungsten", "Tungsten", 432, "Iron", 144, "powder_lithium_tiny:3"},
                {"crystal_aluminium", "Aluminum", 144, "Iron", 144, "chunk_cryolite:4,powder_lithium_tiny:3"},
                {"crystal_beryllium", "Beryllium", 432, "Lead", 32, "powder_lithium_tiny:3,powder_quartz:2"},
                {"crystal_lead", "Lead", 432, "Gold", 144, "powder_lithium_tiny:3"},
                {"crystal_schraranium", "Schrabidium", 40, "Uranium", 16, "nugget_neptunium:2"},
                {"crystal_schrabidium", "Schrabidium", 432, "Plutonium", 144, "powder_lithium_tiny:3"},
                {"crystal_rare", "Zirconium", 48, "Boron", 16, "powder_desh_mix:3"},
                {"crystal_trixite", "Plutonium", 216, "Cobalt", 288, "powder_niobium:4,powder_nitan_mix:2"},
                {"crystal_lithium", "Lithium", 432, "Boron", 144, "powder_quartz:2,fluorite:2"},
                {"crystal_starmetal", "DuraSteel", 288, "Cobalt", 288, "powder_astatine:3,ingot_mercury:8"},
                {"crystal_cobalt", "Cobalt", 216, "Iron", 288, "powder_copper:4,powder_lithium_tiny:3"},
        };
        for (Object[] row : table) {
            String id = (String) row[0];
            ElectrolyserMetalRecipe recipe = helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(HbmPort.MOD_ID, "electrolyser_metal/" + id))
                    .filter(ElectrolyserMetalRecipe.class::isInstance).map(ElectrolyserMetalRecipe.class::cast).orElse(null);
            if (recipe == null) { helper.fail("Missing crystal recipe " + id); return; }
            String[] byp = ((String) row[5]).split(",");
            boolean ok = recipe.duration() == 600 && recipe.input().test(new ItemStack(item(id)))
                    && recipe.output1() != null && recipe.output1().material().equals(row[1])
                    && recipe.output1().amount() == (Integer) row[2]
                    && recipe.output2() != null && recipe.output2().material().equals(row[3])
                    && recipe.output2().amount() == (Integer) row[4]
                    && recipe.byproducts().size() == byp.length;
            for (int i = 0; ok && i < byp.length; i++) {
                String[] parts = byp[i].split(":");
                ok = recipe.byproducts().get(i).is(item(parts[0]))
                        && recipe.byproducts().get(i).getCount() == Integer.parseInt(parts[1]);
            }
            if (!ok) { helper.fail("Crystal recipe " + id + " does not keep the original values: " + recipe); return; }
        }
        if (ElectrolyserMetalRecipe.find(helper.getLevel(), new ItemStack(item("ingot_steel"))) != null
                || ElectrolyserMetalRecipe.find(helper.getLevel(), new ItemStack(Items.IRON_INGOT)) != null) {
            helper.fail("A crystal recipe was invented for a non-crystal item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout", batch = "bedrock2")
    public static void electrolyserMetalBranchRealRunAndPour(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = buildElectrolyser(helper);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.usageOre = 10_000;
        electrolyser.power = ElectrolyserEntity.MAX_POWER;
        electrolyser.tanks[3].setFill(16_000);
        electrolyser.setItem(ElectrolyserEntity.SLOT_METAL_INPUT, new ItemStack(item("crystal_gold")));

        electrolyser.tanks[3].setFill(99);
        if (electrolyser.canProcessMetal()) { helper.fail("99 mB nitric acid started a metal operation"); return; }
        electrolyser.tanks[3].setFill(16_000);
        electrolyser.power = 9_999;
        if (electrolyser.canProcessMetal()) { helper.fail("9,999 HE started a metal operation"); return; }
        electrolyser.power = ElectrolyserEntity.MAX_POWER;
        electrolyser.leftStack = new MoltenStack(MoltenMaterials.IRON, 8);
        if (electrolyser.canProcessMetal()) { helper.fail("A mismatched left buffer did not stop the operation"); return; }
        electrolyser.leftStack = null;

        for (int tick = 0; tick < 600; tick++) electrolyser.tick();
        if (!electrolyser.getItem(ElectrolyserEntity.SLOT_METAL_INPUT).isEmpty()
                || electrolyser.tanks[3].getFill() != 15_900
                || electrolyser.power != 14_000_000L || electrolyser.progressOre != 0
                || electrolyser.leftStack == null || electrolyser.leftStack.material != MoltenMaterials.GOLD
                || electrolyser.leftStack.amount != 432
                || electrolyser.rightStack == null || electrolyser.rightStack.material != MoltenMaterials.LEAD
                || electrolyser.rightStack.amount != 144
                || !electrolyser.getItem(ElectrolyserEntity.SLOT_METAL_OUTPUT_1).is(item("powder_lithium_tiny"))
                || electrolyser.getItem(ElectrolyserEntity.SLOT_METAL_OUTPUT_1).getCount() != 3
                || !electrolyser.getItem(ElectrolyserEntity.SLOT_METAL_OUTPUT_1 + 1).is(item("ingot_mercury"))
                || electrolyser.getItem(ElectrolyserEntity.SLOT_METAL_OUTPUT_1 + 1).getCount() != 2) {
            helper.fail("600 ticks of crystal_gold did not keep the original operation values"); return;
        }

        // The right (lead) buffer pours 24 quanta per tick into a basin six blocks south.
        BlockPos basinPos = electrolyser.getBlockPos().offset(0, 0, 6);
        helper.getLevel().setBlockAndUpdate(basinPos, FoundryRegistration.FOUNDRY_BASIN.defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(basinPos) instanceof FoundryBasinEntity basin)) {
            helper.fail("The test basin did not create its block entity"); return;
        }
        basin.setItem(0, ItemMold.stackFor(ItemMold.moldById(10)));
        for (int tick = 0; tick < 10 && basin.amount < 144; tick++) electrolyser.tick();
        if (basin.amount != 144 || basin.type != MoltenMaterials.LEAD || electrolyser.rightStack != null
                || electrolyser.leftStack == null || electrolyser.leftStack.amount != 432) {
            helper.fail("The lead buffer did not pour 144 quanta into the basin"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "electrolyser_layout", batch = "bedrock2")
    public static void electrolyserBufferNbtAndCapacity(GameTestHelper helper) {
        ElectrolyserEntity electrolyser = buildElectrolyser(helper);
        if (electrolyser == null) { helper.fail("Electrolyser core was not created"); return; }
        electrolyser.leftStack = new MoltenStack(MoltenMaterials.GOLD, 10_000);
        electrolyser.rightStack = new MoltenStack(MoltenMaterials.LEAD, 100);
        CompoundTag saved = electrolyser.saveWithFullMetadata();
        if (saved.getInt("leftType") != 7900 || saved.getInt("leftAmount") != 10_000
                || saved.getInt("rightType") != 8200 || saved.getInt("rightAmount") != 100) {
            helper.fail("metal buffers do not use the original leftType/leftAmount keys: " + saved); return;
        }
        ElectrolyserEntity loaded = new ElectrolyserEntity(BlockPos.ZERO,
                ElectrolyserRegistration.MACHINE_ELECTROLYSER.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.leftStack == null || loaded.leftStack.material != MoltenMaterials.GOLD || loaded.leftStack.amount != 10_000
                || loaded.rightStack == null || loaded.rightStack.material != MoltenMaterials.LEAD || loaded.rightStack.amount != 100) {
            helper.fail("metal buffers did not survive save/load"); return;
        }
        loaded.usageOre = 10_000;
        loaded.power = ElectrolyserEntity.MAX_POWER;
        loaded.tanks[3].setFill(16_000);
        loaded.setItem(ElectrolyserEntity.SLOT_METAL_INPUT, new ItemStack(item("crystal_gold")));
        loaded.leftStack.amount = ElectrolyserEntity.MAX_MATERIAL - 100;
        if (loaded.canProcessMetal()) { helper.fail("a buffer without room for 432 quanta started an operation"); return; }
        helper.succeed();
    }

    @GameTest(template = "fluidutil_layout", batch = "bedrock2")
    public static void excavatorBedrockVeinCollectsOre(GameTestHelper helper) {
        BlockPos core = absoluteExcavatorCore(helper);
        clearArea(helper.getLevel(), core);
        helper.getLevel().setBlockAndUpdate(core, ExcavatorRegistration.MACHINE_EXCAVATOR.get().defaultBlockState()
                .setValue(ExcavatorBlock.FACING, Direction.NORTH));
        ExcavatorBlock.createParts(helper.getLevel(), core, Direction.NORTH);
        if (!(helper.getLevel().getBlockEntity(core) instanceof ExcavatorEntity excavator)) {
            helper.fail("The excavator could not be built"); return;
        }
        BlockPos orePos = core.offset(0, -4, 0);
        helper.getLevel().setBlockAndUpdate(orePos, BedrockRegistration.ORE_BEDROCK.get().defaultBlockState());
        BedrockOreEntity ore = (BedrockOreEntity) helper.getLevel().getBlockEntity(orePos);
        ore.resource = new ItemStack(SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get());
        ore.tier = 6;
        ore.acidFluid = HbmFluids.SULFURIC_ACID;
        ore.acidAmount = 1_000;
        ore.setStyle(0xD78A16, 3);
        ore.setChanged();

        excavator.setItem(ExcavatorEntity.SLOT_DRILL, new ItemStack(ExcavatorRegistration.drillbit(DrillType.FERRO_DIAMOND)));
        excavator.tank.setTankType(HbmFluids.SULFURIC_ACID);
        excavator.tank.setFill(5_000);
        excavator.collectBedrock(orePos);
        if (!excavator.getItem(ExcavatorEntity.SLOT_BUFFER_FIRST).isEmpty() || excavator.tank.getFill() != 5_000) {
            helper.fail("tier 6 ore was collected by a tier 5 drill"); return;
        }
        ore.tier = 2;
        ore.setChanged();
        excavator.tank.setTankType(HbmFluids.WATER);
        excavator.tank.setFill(5_000);
        excavator.collectBedrock(orePos);
        if (!excavator.getItem(ExcavatorEntity.SLOT_BUFFER_FIRST).isEmpty() || excavator.tank.getFill() != 5_000) {
            helper.fail("wrong-acid collection still harvested the vein"); return;
        }
        excavator.tank.setTankType(HbmFluids.SULFURIC_ACID);
        excavator.tank.setFill(5_000);

        excavator.enableDrill = true;
        for (int tick = 0; tick < 2400; tick++) {
            excavator.power = ExcavatorEntity.MAX_POWER;
            excavator.tick();
        }
        ItemStack collected = excavator.getItem(ExcavatorEntity.SLOT_BUFFER_FIRST);
        boolean amountsOk = collected.is(SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get()) && collected.getCount() == 1;
        for (BedrockOreType type : BedrockOreType.values()) {
            amountsOk &= BedrockOreBaseItem.getOreAmount(collected, type)
                    == BedrockOreBaseItem.getOreLevel(orePos.getX(), orePos.getZ(), type) * 1.4D;
        }
        if (!amountsOk || excavator.tank.getFill() != 4_000 || excavator.enableCrusher
                || !helper.getLevel().getBlockState(orePos).is(BedrockRegistration.ORE_BEDROCK.get())) {
            helper.fail("bedrock vein did not collect once at hardness 6000/2.5 with 1,000 mB acid: " + collected); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock2")
    public static void arcDeadEntriesAndFeatureRegistration(GameTestHelper helper) {
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(OreProcRegistration.ARC_FURNACE_TYPE.get()).size() != 77) {
            helper.fail("The arc furnace does not have 77 loaded entries"); return;
        }
        Object[][] dead = {
                {BedrockOreGrade.PRIMARY_FIRST, BedrockOreType.NON_METAL},
                {BedrockOreGrade.PRIMARY_SECOND, BedrockOreType.NON_METAL},
                {BedrockOreGrade.CRUMBS, BedrockOreType.NON_METAL},
                {BedrockOreGrade.SULFURIC_WASHED, BedrockOreType.NON_METAL},
                {BedrockOreGrade.SOLVENT_WASHED, BedrockOreType.NON_METAL},
                {BedrockOreGrade.SULFURIC_WASHED, BedrockOreType.LIGHT_METAL},
        };
        for (Object[] row : dead) {
            var stack = BedrockOreItem.make((BedrockOreGrade) row[0], (BedrockOreType) row[1]);
            if (ArcFurnaceRecipes.findLiquid(helper.getLevel(), stack) != null) {
                helper.fail("all-non-smeltable arc entry " + row[0] + "/" + row[1] + " was invented"); return;
            }
        }
        var radWashed = ArcFurnaceRecipes.findLiquid(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.RAD_WASHED, BedrockOreType.NON_METAL));
        if (radWashed == null || radWashed.fluidOutput().size() != 2
                || radWashed.fluidOutput().get(0).material != MoltenMaterials.SILICON
                || radWashed.fluidOutput().get(0).amount != 48
                || radWashed.fluidOutput().get(1).material != MoltenMaterials.SILICON
                || radWashed.fluidOutput().get(1).amount != 48) {
            helper.fail("RAD_WASHED nonmetal arc liquid is not 48 + 48 silicon"); return;
        }
        if (BuiltInRegistries.FEATURE.get(BedrockRegistration.FEATURE_ID) == null) {
            helper.fail("hbm:bedrock_ore_feature is not registered"); return;
        }
        var configured = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        if (configured.get(new ResourceLocation(HbmPort.MOD_ID, "ore_bedrock")) == null
                || configured.get(new ResourceLocation(HbmPort.MOD_ID, "ore_bedrock_nether")) == null
                || placed.get(new ResourceLocation(HbmPort.MOD_ID, "ore_bedrock")) == null
                || placed.get(new ResourceLocation(HbmPort.MOD_ID, "ore_bedrock_nether")) == null) {
            helper.fail("bedrock ore configured/placed features are missing"); return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    private static void checkLevel(GameTestHelper helper, int x, int z, BedrockOreType type, double expected) {
        double actual = BedrockOreBaseItem.getOreLevel(x, z, type);
        if (Math.abs(actual - expected) > 1e-12) {
            helper.fail("getOreLevel(" + x + ", " + z + ", " + type + ") is " + actual + " instead of " + expected);
        }
    }

    private static void fillBedrockLayer(ServerLevel level, BlockPos centre, int radius) {
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            level.setBlockAndUpdate(centre.offset(dx, 0, dz), Blocks.BEDROCK.defaultBlockState());
        }
    }

    private static void fillStoneShell(ServerLevel level, BlockPos centre, int layerY) {
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = 1; dy <= 6; dy++) {
            level.setBlockAndUpdate(new BlockPos(centre.getX() + dx, layerY + dy, centre.getZ() + dz),
                    Blocks.STONE.defaultBlockState());
        }
    }

    private static ElectrolyserEntity buildElectrolyser(GameTestHelper helper) {
        BlockPos core = new BlockPos(10, 8, 10);
        BlockPos anchor = core.relative(Direction.SOUTH, 5);
        var state = ElectrolyserRegistration.MACHINE_ELECTROLYSER.get().defaultBlockState()
                .setValue(ElectrolyserBlock.FACING, Direction.SOUTH);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        var placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((ElectrolyserBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof ElectrolyserEntity electrolyser ? electrolyser : null;
    }

    private static BlockPos absoluteExcavatorCore(GameTestHelper helper) {
        BlockPos origin = helper.absolutePos(new BlockPos(7, 8, 7));
        return new BlockPos(origin.getX(), 64, origin.getZ());
    }

    private static void clearArea(ServerLevel level, BlockPos core) {
        for (int dx = -5; dx <= 5; dx++) for (int dy = -6; dy <= 5; dy++) for (int dz = -5; dz <= 5; dz++) {
            level.setBlockAndUpdate(core.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
        }
    }

    private static boolean exists(String path) {
        return readResource(path) != null || streamResource(path) != null;
    }

    private static String readResource(String path) {
        for (String root : new String[]{"src/main/resources/assets/hbm/", "../src/main/resources/assets/hbm/"}) {
            Path file = Path.of(root + path);
            if (Files.exists(file)) {
                try {
                    return Files.readString(file, StandardCharsets.UTF_8);
                } catch (java.io.IOException e) {
                    return "";
                }
            }
        }
        try (InputStream stream = streamResource(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            return null;
        }
    }

    private static InputStream streamResource(String path) {
        return Bedrock2GameTests.class.getResourceAsStream("/assets/hbm/" + path);
    }
}
