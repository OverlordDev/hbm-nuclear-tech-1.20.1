package com.hbm.port.material.ore;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.radiation.source.HazardRegistry;
import com.mojang.serialization.JsonOps;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the second ore pass: registration and assets, drops and fortune, hardness,
 * resistance, sound and pickaxe tags, the schrabidium radiation hazard, the three shipped worldgen
 * features plus the depth deposits shipped by DepthRegistration, smelting and blasting, the original ore
 * dictionary tags, the count table and the documented absent ids.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Ores2GameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final int EXPECTED_ORES = 19;
    private static final BlockPos POS = new BlockPos(1, 1, 1);
    /** Ore dictionary materials that the original assigned to the added ores and that exist as tags. */
    private static final String[][] TAGS = {
            {"ore_basalt_asbestos", "asbestos"}, {"ore_basalt_sulfur", "sulfur"},
            {"ore_basalt_fluorite", "fluorite"}, {"ore_depth_cinnebar", "cinnebar"}};
    /** Legacy lang-only ids never registered as blocks; documented in {@code merge/oreworld1/NOTES.md}. */
    private static final String[] SKIPPED = {"ore_coal_oil", "ore_coal_oil_burning", "ore_daffergon", "ore_reiium",
            "ore_unobtainium", "ore_verticium", "ore_weidanium", "ore_bedrock_coltan", "ore_meteor_lead",
            "ore_meteor_lithium", "ore_meteor_starmetal", "ore_meteor_sulfur", "ore_meteor_thorium",
            "ore_meteor_titanium", "ore_meteor_tungsten", "ore_meteor_uranium"};
    /** The two metadata blocks are flattened, so the 1.7.10 parent ids stay unregistered. */
    private static final String[] FLATTENED_PARENTS = {"ore_basalt", "ore_meteor"};

    @GameTest(template = "empty")
    public static void everyOreIsRegisteredWithOriginalIdsAndAssets(GameTestHelper helper) {
        if (Ores2Registration.ORES.size() != EXPECTED_ORES) {
            helper.fail("The second ore manifest has " + Ores2Registration.ORES.size() + " entries instead of "
                    + EXPECTED_ORES);
            return;
        }
        BlockPos pos = helper.absolutePos(POS);
        for (Ore2Definition ore : Ores2Registration.ORES) {
            Block block = Ores2Registration.block(ore.id());
            Item item = Ores2Registration.item(ore.id());
            if (block == null || item == null) {
                helper.fail("Missing registration for " + ore.id());
                return;
            }
            if (!BuiltInRegistries.BLOCK.getKey(block).equals(id(ore.id()))
                    || !BuiltInRegistries.ITEM.getKey(item).equals(id(ore.id()))) {
                helper.fail(ore.id() + " is registered under the wrong name");
                return;
            }
            if (!(item instanceof BlockItem blockItem) || blockItem.getBlock() != block) {
                helper.fail(ore.id() + " has no matching block item");
                return;
            }
            BlockState state = block.defaultBlockState();
            if (Math.abs(state.getDestroySpeed(helper.getLevel(), pos) - ore.hardness()) > EPSILON) {
                helper.fail(ore.id() + " has the wrong hardness");
                return;
            }
            if (Math.abs(block.getExplosionResistance() - ore.resistance()) > EPSILON) {
                helper.fail(ore.id() + " has the wrong blast resistance");
                return;
            }
            if (block.getSoundType(state) != SoundType.STONE) {
                helper.fail(ore.id() + " does not use the stone sound type");
                return;
            }
            if (state.getLightEmission() != 0) {
                helper.fail(ore.id() + " invented a light level");
                return;
            }
            if (ore.unbreakable() ? state.requiresCorrectToolForDrops() : !state.requiresCorrectToolForDrops()) {
                helper.fail(ore.id() + " has the wrong tool requirement for its depth/rock class");
                return;
            }
            if (readResource(helper, "/assets/hbm/blockstates/" + ore.id() + ".json") == null) return;
            if (readResource(helper, "/assets/hbm/models/block/" + ore.id() + ".json") == null) return;
            if (readResource(helper, "/assets/hbm/models/item/" + ore.id() + ".json") == null) return;
            if (Ores2GameTests.class.getResourceAsStream("/assets/hbm/textures/block/" + ore.id() + ".png") == null) {
                helper.fail("Missing texture hbm:block/" + ore.id());
                return;
            }
            if (readResource(helper, "/data/hbm/loot_tables/blocks/" + ore.id() + ".json") == null) return;
        }
        for (String parent : FLATTENED_PARENTS) {
            if (BuiltInRegistries.BLOCK.get(id(parent)) != Blocks.AIR
                    || Ores2Registration.block(parent) != null) {
                helper.fail("The flattened parent id is registered: " + parent);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dropsAndFortuneMatchTheOriginal(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        ItemStack fortune = new ItemStack(Items.IRON_PICKAXE);
        fortune.enchant(Enchantments.BLOCK_FORTUNE, 3);
        for (Ore2Definition ore : Ores2Registration.ORES) {
            Block block = Ores2Registration.block(ore.id());
            Item expected = ore.selfDrop() ? block.asItem()
                    : BuiltInRegistries.ITEM.get(new ResourceLocation(ore.drop()));
            if (expected == Items.AIR) {
                helper.fail("Missing drop item " + ore.drop() + " for " + ore.id());
                return;
            }
            List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), BlockPos.ZERO,
                    null, null, pickaxe);
            if (drops.size() != 1 || !drops.get(0).is(expected)
                    || drops.get(0).getCount() < ore.minDrop() || drops.get(0).getCount() > ore.maxDrop()) {
                helper.fail("Wrong normal drop for " + ore.id() + ": " + drops);
                return;
            }
            List<ItemStack> silkDrops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), BlockPos.ZERO,
                    null, null, silk);
            if (silkDrops.size() != 1 || !silkDrops.get(0).is(block.asItem()) || silkDrops.get(0).getCount() != 1) {
                helper.fail("Wrong silk touch drop for " + ore.id() + ": " + silkDrops);
                return;
            }
            int max = 0;
            int min = Integer.MAX_VALUE;
            for (int attempt = 0; attempt < 200; attempt++) {
                List<ItemStack> lucky = Block.getDrops(block.defaultBlockState(), helper.getLevel(), BlockPos.ZERO,
                        null, null, fortune);
                if (lucky.size() != 1 || !lucky.get(0).is(expected)) {
                    helper.fail("Wrong fortune drop for " + ore.id() + ": " + lucky);
                    return;
                }
                max = Math.max(max, lucky.get(0).getCount());
                min = Math.min(min, lucky.get(0).getCount());
            }
            if (min < ore.minDrop() || max > ore.maxDrop() * 4) {
                helper.fail("Fortune on " + ore.id() + " left the original bounds: " + min + ".." + max);
                return;
            }
            if (!ore.hasFortune() && max != ore.maxDrop()) {
                helper.fail(ore.id() + " must ignore fortune, reached " + max);
                return;
            }
            if (ore.hasFortune() && max <= ore.maxDrop()) {
                helper.fail("Fortune on " + ore.id() + " never multiplied the drop, maximum " + max);
                return;
            }
            if (ore.hasFortune() && min != ore.minDrop()) {
                helper.fail("Fortune on " + ore.id() + " dropped " + min + ", below the original minimum");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pickaxeTagsMatchTheOriginalHarvestLevel(GameTestHelper helper) {
        TagKey<Block> local = TagKey.create(Registries.BLOCK, new ResourceLocation(HbmPort.MOD_ID, "ore2_pickaxe"));
        for (Ore2Definition ore : Ores2Registration.ORES) {
            BlockState state = Ores2Registration.block(ore.id()).defaultBlockState();
            if (ore.unbreakable()) {
                if (state.is(local) || state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                    helper.fail(ore.id() + " is unbreakable and must not claim a pickaxe entry");
                    return;
                }
                continue;
            }
            if (!state.is(local) || !state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(ore.id() + " is missing from the pickaxe tags");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void schrabidiumKeepsTheOriginalRadiation(GameTestHelper helper) {
        for (Ore2Definition ore : Ores2Registration.ORES) {
            float actual = HazardRegistry.getRadiation(new ItemStack(Ores2Registration.block(ore.id())));
            float expected = ore.material().isEmpty() ? 0F : HazardRegistry.getMaterialRadiation(ore.material());
            if (Math.abs(actual - expected) > EPSILON) {
                helper.fail(ore.id() + " reads " + actual + " instead of " + expected);
                return;
            }
            if (!ore.material().isEmpty() && Math.abs(actual - HazardRegistry.SA326) > EPSILON) {
                helper.fail(ore.id() + " lost the original sa326 hazard");
                return;
            }
        }
        if (Math.abs(HazardRegistry.getRadiation(new ItemStack(MissingItems2Registration.item("ingot_schrabidium"))) - 15.0F) > EPSILON) {
            helper.fail("ingot_schrabidium did not inherit the sa326 hazard");
            return;
        }
        ServerLevel level = helper.getLevel();
        RadiationData.get(level).clear();
        Block block = Ores2Registration.block("ore_schrabidium");
        if (!(block instanceof RadioactiveOreBlock radioactive) || Math.abs(radioactive.getRadiation() - 0.1F) > EPSILON) {
            helper.fail("ore_schrabidium lost the deprecated BlockOre radiation tick of 0.1");
            return;
        }
        helper.setBlock(POS, block);
        BlockPos pos = helper.absolutePos(POS);
        if (!level.getBlockTicks().hasScheduledTick(pos, block)) {
            helper.fail("ore_schrabidium did not schedule the 20-tick radiation update");
            return;
        }
        block.tick(level.getBlockState(pos), level, pos, RandomSource.create());
        if (Math.abs(RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ()) - 0.1F) > EPSILON) {
            helper.fail("ore_schrabidium added " + RadiationData.get(level, pos.getX(), pos.getY(), pos.getZ())
                    + " instead of 0.1");
            return;
        }
        if (!level.getBlockTicks().hasScheduledTick(pos, block)) {
            helper.fail("ore_schrabidium did not reschedule its radiation update");
            return;
        }
        for (Ore2Definition ore : Ores2Registration.ORES) {
            if (!ore.id().equals("ore_schrabidium")
                    && Ores2Registration.block(ore.id()) instanceof RadioactiveOreBlock) {
                helper.fail(ore.id() + " invented a chunk radiation tick");
                return;
            }
        }
        RadiationData.get(level).clear();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void worldgenFeaturesAreRegisteredAndPlaced(GameTestHelper helper) {
        List<Ore2Definition> generated = Ores2Registration.worldgenOres();
        if (generated.size() != 3) {
            helper.fail("The second worldgen table has " + generated.size() + " ores instead of three");
            return;
        }
        var configured = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var placedRegistry = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        var plains = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        for (Ore2Definition ore : generated) {
            var placed = placedRegistry.getOptional(id(ore.id())).orElse(null);
            if (placed == null) {
                helper.fail("Missing placed feature for " + ore.id());
                return;
            }
            var feature = configured.getOptional(id(ore.id())).orElse(null);
            if (feature == null || placed.feature().value() != feature) {
                helper.fail("Placed feature of " + ore.id() + " does not resolve the configured feature");
                return;
            }
            if (!(feature.config() instanceof OreConfiguration oreConfig)) {
                helper.fail("Feature of " + ore.id() + " is not an ore feature");
                return;
            }
            Block host = BuiltInRegistries.BLOCK.get(new ResourceLocation(ore.host()));
            if (oreConfig.targetStates.size() != 1 || oreConfig.size != ore.size()
                    || !oreConfig.targetStates.get(0).state.is(Ores2Registration.block(ore.id()))
                    || !oreConfig.targetStates.get(0).target.test(host.defaultBlockState(), RandomSource.create())) {
                helper.fail("Configured feature of " + ore.id() + " has the wrong state, size or host rock");
                return;
            }
            if (plains.getGenerationSettings().features().stream().flatMap(set -> set.stream())
                    .noneMatch(entry -> entry.value() == placed)) {
                helper.fail(ore.id() + " is missing from the plains biome");
                return;
            }
            JsonObject json = readResource(helper, "/data/hbm/worldgen/placed_feature/" + ore.id() + ".json");
            if (json == null) return;
            int[] count = count(json);
            if (count[0] != ore.minVeins() || count[1] != ore.veins()
                    || height(json, "min_inclusive") != ore.minY()
                    || height(json, "max_inclusive") != ore.maxY()) {
                helper.fail(ore.id() + " placement values do not match HbmWorldGen");
                return;
            }
            if (ore.id().equals("ore_australium")) {
                if (placed.placement().stream().noneMatch(modifier -> modifier instanceof WithinSquarePlacement square
                        && square.minX() == -450 && square.maxX() == -350
                        && square.minZ() == -450 && square.maxZ() == -350)) {
                    helper.fail("ore_australium lost the -450..-350 deposit filter");
                    return;
                }
                if (!new WithinSquarePlacement(-450, -350, -450, -350).contains(-450, -350)
                        || !new WithinSquarePlacement(-450, -350, -450, -350).contains(-350, -450)
                        || new WithinSquarePlacement(-450, -350, -450, -350).contains(-349, -400)
                        || new WithinSquarePlacement(-450, -350, -450, -350).contains(-400, -451)) {
                    helper.fail("The australium region filter does not use the original inclusive bounds");
                    return;
                }
                JsonElement encoded = WithinSquarePlacement.CODEC
                        .encodeStart(JsonOps.INSTANCE, new WithinSquarePlacement(-450, -350, -450, -350))
                        .result().orElse(null);
                if (encoded == null || encoded.getAsJsonObject().get("min_x").getAsInt() != -450
                        || encoded.getAsJsonObject().get("max_z").getAsInt() != -350) {
                    helper.fail("The australium region filter codec does not round-trip");
                    return;
                }
                if (Ores2Registration.WITHIN_SQUARE == null
                        || Ores2Registration.WITHIN_SQUARE.codec() != WithinSquarePlacement.CODEC) {
                    helper.fail("hbm:within_square is not registered as a placement modifier type");
                    return;
                }
            }
        }
        for (Ore2Definition ore : Ores2Registration.ORES) {
            // Depth ores generate through DepthRegistration's custom deposit feature, not an Ore2Definition vein.
            if (ore.hasWorldgen() || ore.group().equals("depth")) continue;
            if (placedRegistry.getOptional(id(ore.id())).isPresent()
                    || configured.getOptional(id(ore.id())).isPresent()) {
                helper.fail("Non-generating ore has a feature: " + ore.id());
                return;
            }
        }
        for (Ores2Registration.DepthDepositDef deposit : Ores2Registration.DEPTH_DEPOSITS) {
            if (BuiltInRegistries.BLOCK.get(new ResourceLocation(deposit.host())) == Blocks.AIR) {
                helper.fail("The depth host stratum is missing: " + deposit.host());
                return;
            }
        }
        if (Ores2Registration.DEPTH_DEPOSITS.size() != 4
                || !Ores2Registration.DEPTH_DEPOSITS.get(0).ore().equals("ore_depth_cinnebar")
                || Ores2Registration.DEPTH_DEPOSITS.get(0).chance() != 16
                || Ores2Registration.DEPTH_DEPOSITS.get(0).size() != 5
                || Math.abs(Ores2Registration.DEPTH_DEPOSITS.get(0).fill() - 0.8D) > EPSILON
                || Ores2Registration.DEPTH_DEPOSITS.get(3).minY() != 125
                || Ores2Registration.DEPTH_DEPOSITS.get(3).size() != 7) {
            helper.fail("The documented depth deposit table does not match DepthDeposit.generateCondition*");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smeltingAndBlastingMatchTheOriginal(GameTestHelper helper) {
        for (Ore2Definition ore : Ores2Registration.ORES) {
            String name = ore.hasSmelting() ? ore.smelt().substring(ore.smelt().indexOf(':') + 1)
                    + "_from_" + ore.id() : "";
            Recipe<?> recipe = name.isEmpty() ? null
                    : helper.getLevel().getRecipeManager().byKey(id(name)).orElse(null);
            if (!ore.hasSmelting()) {
                if (recipe != null) {
                    helper.fail(ore.id() + " has a smelting recipe the original did not have");
                    return;
                }
                continue;
            }
            if (recipe == null) {
                helper.fail("Missing smelting recipe " + name);
                return;
            }
            Item expected = BuiltInRegistries.ITEM.get(new ResourceLocation(ore.smelt()));
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            if (!result.is(expected) || result.getCount() != ore.smeltCount()) {
                helper.fail("Wrong smelting result for " + ore.id() + ": " + result);
                return;
            }
            if (!(recipe instanceof SmeltingRecipe smelt) || Math.abs(smelt.getExperience() - ore.experience()) > EPSILON
                    || smelt.getCookingTime() != 200) {
                helper.fail("Wrong smelting experience or time for " + ore.id());
                return;
            }
            Recipe<?> blasting = helper.getLevel().getRecipeManager().byKey(id(name + "_from_blasting")).orElse(null);
            if (!(blasting instanceof BlastingRecipe blast)) {
                helper.fail("Missing blasting recipe for " + ore.id());
                return;
            }
            ItemStack blastResult = blast.getResultItem(helper.getLevel().registryAccess());
            if (!blastResult.is(expected) || blastResult.getCount() != ore.smeltCount()
                    || Math.abs(blast.getExperience() - ore.experience()) > EPSILON
                    || blast.getCookingTime() != 100) {
                helper.fail("Wrong blasting recipe for " + ore.id());
                return;
            }
        }
        // SmeltingRecipes line 50: ore_meteor RAREEARTH smelts to 16 chunk_rare at
        // 10 XP (ported by the oreproc2 slice once chunk_rare exists).
        Recipe<?> rareearthSmelt = helper.getLevel().getRecipeManager()
                .byKey(id("chunk_rare_from_ore_meteor_rareearth")).orElse(null);
        if (!(rareearthSmelt instanceof SmeltingRecipe rareSmelt)
                || Math.abs(rareSmelt.getExperience() - 10.0F) > EPSILON || rareSmelt.getCookingTime() != 200
                || !rareSmelt.getResultItem(helper.getLevel().registryAccess())
                        .is(net.minecraft.core.registries.BuiltInRegistries.ITEM
                                .get(new net.minecraft.resources.ResourceLocation("hbm", "chunk_rare")))
                || rareSmelt.getResultItem(helper.getLevel().registryAccess()).getCount() != 16
                || !rareSmelt.getIngredients().get(0)
                        .test(new ItemStack(Ores2Registration.block("ore_meteor_rareearth").asItem()))) {
            helper.fail("ore_meteor_rareearth smelting does not keep the original values");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oreTagsFollowTheOriginalOreDictionary(GameTestHelper helper) {
        for (String[] entry : TAGS) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ores/" + entry[1]));
            if (!new ItemStack(Ores2Registration.block(entry[0])).is(tag)) {
                helper.fail(entry[0] + " is missing from forge:ores/" + entry[1]);
                return;
            }
            if (entry[1].equals("sulfur") || entry[1].equals("fluorite")) {
                TagKey<Block> blockTag = TagKey.create(Registries.BLOCK, new ResourceLocation("forge", "ores/" + entry[1]));
                if (!Ores2Registration.block(entry[0]).defaultBlockState().is(blockTag)) {
                    helper.fail(entry[0] + " is missing from the block tag forge:ores/" + entry[1]);
                    return;
                }
            }
        }
        if (new ItemStack(Ores2Registration.block("ore_gneiss_lithium"))
                .is(TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ores/uranium")))) {
            helper.fail("Schist lithium ore leaked into the uranium tag");
            return;
        }
        if (new ItemStack(Ores2Registration.block("ore_basalt_gem"))
                .is(TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ores/fluorite")))) {
            helper.fail("Volcanic gem basalt leaked into the fluorite tag");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oreCountTableIsComplete(GameTestHelper helper) {
        Map<String, Integer> perGroup = new LinkedHashMap<>();
        for (Ore2Definition ore : Ores2Registration.ORES) perGroup.merge(ore.group(), 1, Integer::sum);
        int generated = Ores2Registration.worldgenOres().size();
        if (perGroup.getOrDefault("schrabidium", 0) != 3 || perGroup.getOrDefault("australium", 0) != 1
                || perGroup.getOrDefault("lithium", 0) != 1 || perGroup.getOrDefault("gas", 0) != 1
                || perGroup.getOrDefault("depth", 0) != 3 || perGroup.getOrDefault("basalt", 0) != 5
                || perGroup.getOrDefault("meteor", 0) != 5 || perGroup.getOrDefault("other", 0) != 0) {
            helper.fail("Second ore group table changed: " + perGroup);
            return;
        }
        if (generated != 3 || Ores2Registration.ORES.size() != 19) {
            helper.fail("Second ore count table is " + Ores2Registration.ORES.size() + " total, " + generated
                    + " generating");
            return;
        }
        StringBuilder report = new StringBuilder("second ore count table:");
        perGroup.forEach((name, count) -> report.append(' ').append(name).append('=').append(count));
        System.out.println(report + " total=" + Ores2Registration.ORES.size() + " generated=" + generated);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void documentedSkipsStayAbsent(GameTestHelper helper) {
        for (String name : SKIPPED) {
            if (BuiltInRegistries.BLOCK.get(id(name)) != Blocks.AIR || BuiltInRegistries.ITEM.get(id(name)) != Items.AIR) {
                helper.fail("Legacy lang-only ore id is registered: " + name);
                return;
            }
        }
        for (String name : new String[]{"ore_rare", "ore_gneiss_rare", "ore_alexandrite", "ore_depth_zirconium"}) {
            if (BuiltInRegistries.BLOCK.get(id(name)) == Blocks.AIR || BuiltInRegistries.ITEM.get(id(name)) == Items.AIR) {
                helper.fail("Ore-world ore block is missing: " + name);
                return;
            }
        }
        helper.succeed();
    }

    /** Count placement: int or uniform int provider, returned as {min, max}. */
    private static int[] count(JsonObject placed) {
        for (var entry : placed.getAsJsonArray("placement")) {
            JsonObject json = entry.getAsJsonObject();
            if (!"minecraft:count".equals(json.get("type").getAsString())) continue;
            JsonElement value = json.get("count");
            if (!value.isJsonObject()) return new int[]{value.getAsInt(), value.getAsInt()};
            JsonObject uniform = value.getAsJsonObject().getAsJsonObject("value");
            return new int[]{uniform.get("min_inclusive").getAsInt(), uniform.get("max_inclusive").getAsInt()};
        }
        return new int[]{-1, -1};
    }

    private static int height(JsonObject placed, String bound) {
        for (var entry : placed.getAsJsonArray("placement")) {
            JsonObject json = entry.getAsJsonObject();
            if (!"minecraft:height_range".equals(json.get("type").getAsString())) continue;
            return json.getAsJsonObject("height").getAsJsonObject(bound).get("absolute").getAsInt();
        }
        return -1;
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static JsonObject readResource(GameTestHelper helper, String path) {
        try (InputStream stream = Ores2GameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                helper.fail("Missing resource " + path);
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception exception) {
            helper.fail("Could not read resource " + path + ": " + exception.getMessage());
            return null;
        }
    }

    private Ores2GameTests() { }
}
