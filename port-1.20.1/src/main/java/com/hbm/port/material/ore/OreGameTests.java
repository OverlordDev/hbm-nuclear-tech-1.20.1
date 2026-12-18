package com.hbm.port.material.ore;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.radiation.source.HazardRegistry;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the ore pass: registration and assets, the original drops and fortune, hardness,
 * resistance and pickaxe tags, the hazard exemption of the uranium ores, the schist world
 * generation, smelting and blasting, the ore tags, the count table and the ores that stay absent.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class OreGameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final String[] TAGS = {"uranium", "asbestos", "copper", "iron", "gold"};
    /**
     * Legacy 1.7.10 lang-only ids listed in {@code MainRegistry.ignoreMappings}. They never had
     * a {@code ModBlocks} entry or texture (the eight legacy meteor ids predate the five-metadata
     * {@code BlockMeteorOre}; only its five typed variants are real blocks and all five are
     * ported by Ores2Registration). The nine ids previously in this list were registered by the
     * ore-world slice.
     */
    private static final String[] ABSENT = {
            "ore_coal_oil", "ore_coal_oil_burning", "ore_daffergon", "ore_reiium", "ore_unobtainium",
            "ore_verticium", "ore_weidanium", "ore_bedrock_coltan", "ore_meteor_lead", "ore_meteor_lithium",
            "ore_meteor_starmetal", "ore_meteor_sulfur", "ore_meteor_thorium", "ore_meteor_titanium",
            "ore_meteor_tungsten", "ore_meteor_uranium"};

    @GameTest(template = "empty")
    public static void everyOreIsRegisteredWithOriginalIdsAndAssets(GameTestHelper helper) {
        if (OreRegistration.ORES.size() != 8) {
            helper.fail("The ore manifest has " + OreRegistration.ORES.size() + " entries instead of 8");
            return;
        }
        for (OreDefinition ore : OreRegistration.ORES) {
            Block block = OreRegistration.block(ore.id());
            Item item = OreRegistration.item(ore.id());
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
            if (readResource(helper, "/assets/hbm/blockstates/" + ore.id() + ".json") == null) return;
            if (readResource(helper, "/assets/hbm/models/block/" + ore.id() + ".json") == null) return;
            if (readResource(helper, "/assets/hbm/models/item/" + ore.id() + ".json") == null) return;
            if (OreGameTests.class.getResourceAsStream("/assets/hbm/textures/block/" + ore.id() + ".png") == null) {
                helper.fail("Missing texture hbm:block/" + ore.id());
                return;
            }
            if (readResource(helper, "/data/hbm/loot_tables/blocks/" + ore.id() + ".json") == null) return;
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
        for (OreDefinition ore : OreRegistration.ORES) {
            Block block = OreRegistration.block(ore.id());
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
            if (min < ore.minDrop()) {
                helper.fail("Fortune on " + ore.id() + " dropped " + min + ", below the original minimum");
                return;
            }
            if (ore.selfDrop() && max != ore.maxDrop()) {
                helper.fail("A self-dropping ore must ignore fortune: " + ore.id() + " reached " + max);
                return;
            }
            if (!ore.selfDrop() && max <= ore.maxDrop()) {
                helper.fail("Fortune on " + ore.id() + " never multiplied the drop, maximum " + max);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hardnessResistanceAndToolTagsMatchTheOriginal(GameTestHelper helper) {
        TagKey<Block> local = TagKey.create(Registries.BLOCK, new ResourceLocation(HbmPort.MOD_ID, "ore_pickaxe"));
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (OreDefinition ore : OreRegistration.ORES) {
            Block block = OreRegistration.block(ore.id());
            BlockState state = block.defaultBlockState();
            if (Math.abs(state.getDestroySpeed(helper.getLevel(), pos) - ore.hardness()) > EPSILON) {
                helper.fail(ore.id() + " has the wrong hardness");
                return;
            }
            if (Math.abs(block.getExplosionResistance() - ore.resistance()) > EPSILON) {
                helper.fail(ore.id() + " has the wrong blast resistance");
                return;
            }
            if (state.getLightEmission() != 0) {
                helper.fail(ore.id() + " invented a light level");
                return;
            }
            if (!state.requiresCorrectToolForDrops()) {
                helper.fail(ore.id() + " must require the correct tool, like Material.rock");
                return;
            }
            if (!state.is(local) || !state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(ore.id() + " is missing from the pickaxe tags");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void uraniumOresKeepTheOriginalHazardExemption(GameTestHelper helper) {
        for (OreDefinition ore : OreRegistration.ORES) {
            float actual = HazardRegistry.getRadiation(new ItemStack(OreRegistration.block(ore.id())));
            // All ore forms in this slice are either non-radioactive or blacklisted uranium.
            float expected = 0F;
            if (Math.abs(actual - expected) > EPSILON) {
                helper.fail(ore.id() + " reads " + actual + " instead of " + expected);
                return;
            }
        }
        if (HazardRegistry.getRadiation(new ItemStack(OreRegistration.block("ore_gneiss_uranium"))) != 0F) {
            helper.fail("Schist uranium ore lost the original carried-item hazard exemption");
            return;
        }
        if (HazardRegistry.getRadiation(new ItemStack(OreRegistration.block("ore_gneiss_iron"))) != 0F) {
            helper.fail("Schist iron ore invented a radiation hazard");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void schistWorldgenFeaturesAreRegisteredAndPlaced(GameTestHelper helper) {
        List<OreDefinition> generated = OreRegistration.worldgenOres();
        if (generated.size() != 5) {
            helper.fail("The worldgen table has " + generated.size() + " ores instead of the five schist ores");
            return;
        }
        var configured = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var placedRegistry = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        var plains = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        for (OreDefinition ore : generated) {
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
                    || !oreConfig.targetStates.get(0).state.is(OreRegistration.block(ore.id()))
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
            if (count(json) != ore.veins() || height(json, "min_inclusive") != ore.minY()
                    || height(json, "max_inclusive") != ore.maxY()) {
                helper.fail(ore.id() + " placement values do not match HbmWorldGen");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smeltingAndBlastingMatchTheOriginal(GameTestHelper helper) {
        for (OreDefinition ore : OreRegistration.ORES) {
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
            if (!recipe.getResultItem(helper.getLevel().registryAccess()).is(expected)) {
                helper.fail("Wrong smelting result for " + ore.id());
                return;
            }
            if (!(recipe instanceof SmeltingRecipe smelt) || Math.abs(smelt.getExperience() - ore.experience()) > EPSILON
                    || smelt.getCookingTime() != 200) {
                helper.fail("Wrong smelting experience or time for " + ore.id());
                return;
            }
            Recipe<?> blasting = helper.getLevel().getRecipeManager().byKey(id(name + "_from_blasting")).orElse(null);
            if (!(blasting instanceof BlastingRecipe blast)
                    || !blast.getResultItem(helper.getLevel().registryAccess()).is(expected)
                    || Math.abs(blast.getExperience() - ore.experience()) > EPSILON
                    || blast.getCookingTime() != 100) {
                helper.fail("Wrong blasting recipe for " + ore.id());
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oreTagsFollowTheOriginalOreDictionary(GameTestHelper helper) {
        for (String material : TAGS) {
            TagKey<Item> tag = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ores/" + material));
            for (OreDefinition ore : OreRegistration.ORES) {
                if (!material.equals(tagMaterial(ore))) continue;
                if (!new ItemStack(OreRegistration.block(ore.id())).is(tag)) {
                    helper.fail(ore.id() + " is missing from forge:ores/" + material);
                    return;
                }
            }
        }
        if (new ItemStack(OreRegistration.block("ore_gneiss_asbestos"))
                .is(TagKey.create(Registries.ITEM, new ResourceLocation("forge", "ores/uranium")))) {
            helper.fail("Schist asbestos ore leaked into the uranium tag");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oreCountTableIsComplete(GameTestHelper helper) {
        Map<String, Integer> perGroup = new LinkedHashMap<>();
        for (OreDefinition ore : OreRegistration.ORES) perGroup.merge(group(ore), 1, Integer::sum);
        int generated = OreRegistration.worldgenOres().size();
        if (perGroup.getOrDefault("scorched", 0) != 3 || perGroup.getOrDefault("schist", 0) != 5) {
            helper.fail("Ore group table changed: " + perGroup);
            return;
        }
        if (generated != 5 || OreRegistration.ORES.size() != generated + 3) {
            helper.fail("Ore count table is " + OreRegistration.ORES.size() + " total, " + generated + " generating");
            return;
        }
        StringBuilder report = new StringBuilder("ore count table:");
        perGroup.forEach((name, count) -> report.append(' ').append(name).append('=').append(count));
        System.out.println(report + " total=" + OreRegistration.ORES.size() + " generated=" + generated);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void documentedSkipsStayAbsent(GameTestHelper helper) {
        for (String name : ABSENT) {
            if (BuiltInRegistries.BLOCK.get(id(name)) != Blocks.AIR || BuiltInRegistries.ITEM.get(id(name)) != Items.AIR
                    || OreRegistration.block(name) != null || OreRegistration.item(name) != null) {
                helper.fail("Documented absent ore is registered: " + name);
                return;
            }
        }
        helper.succeed();
    }

    /** The forge ore tag of an ore, taken from the 1.7.10 ore dictionary material. */
    private static String tagMaterial(OreDefinition ore) {
        return switch (ore.id()) {
            case "ore_uranium_scorched", "ore_nether_uranium_scorched", "ore_gneiss_uranium_scorched",
                    "ore_gneiss_uranium" -> "uranium";
            case "ore_gneiss_asbestos" -> "asbestos";
            case "ore_gneiss_copper" -> "copper";
            case "ore_gneiss_iron" -> "iron";
            case "ore_gneiss_gold" -> "gold";
            default -> "";
        };
    }

    private static String group(OreDefinition ore) {
        return ore.hasWorldgen() ? "schist" : "scorched";
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static JsonObject readResource(GameTestHelper helper, String path) {
        try (InputStream stream = OreGameTests.class.getResourceAsStream(path)) {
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

    private static int count(JsonObject placed) {
        for (var entry : placed.getAsJsonArray("placement")) {
            JsonObject json = entry.getAsJsonObject();
            if ("minecraft:count".equals(json.get("type").getAsString())) return json.get("count").getAsInt();
        }
        return -1;
    }

    private static int height(JsonObject placed, String bound) {
        for (var entry : placed.getAsJsonArray("placement")) {
            JsonObject json = entry.getAsJsonObject();
            if (!"minecraft:height_range".equals(json.get("type").getAsString())) continue;
            return json.getAsJsonObject("height").getAsJsonObject(bound).get("absolute").getAsInt();
        }
        return -1;
    }

    private OreGameTests() { }
}
