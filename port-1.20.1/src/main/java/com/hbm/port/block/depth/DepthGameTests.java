package com.hbm.port.block.depth;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.material.ore.Ores2Registration;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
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
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RandomOffsetPlacement;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the depth strata and deposits: {@code stone_depth}/{@code stone_depth_nether}
 * registration and properties, the four original {@code DepthDeposit} calls (1/16, radius, fill,
 * height bands, hosts and targets), the sphere placement with the original counts, and the
 * existing depth ore drops.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class DepthGameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final String[][] STONE = {
            {"stone_depth", "hbm:stone_depth"}, {"stone_depth_nether", "hbm:stone_depth_nether"}};
    /** ore id, drop id, min drop, max drop from BlockDepthOre (borax 1, cinnebar 2+0..2, neodymium 2+0..1). */
    private static final String[][] DROPS = {
            {"ore_depth_cinnebar", "hbm:cinnebar", "2", "4"},
            {"ore_depth_borax", "hbm:powder_borax", "1", "1"},
            {"ore_depth_nether_neodymium", "hbm:fragment_neodymium", "2", "3"}};

    @GameTest(template = "empty")
    public static void stoneBlocksAreRegisteredWithOriginalDepthProperties(GameTestHelper helper) {
        TagKey<Block> local = TagKey.create(Registries.BLOCK, id("depth_pickaxe"));
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (String[] entry : STONE) {
            Block block = DepthRegistration.block(entry[0]);
            if (block == null || !BuiltInRegistries.BLOCK.getKey(block).equals(id(entry[0]))) {
                helper.fail(entry[0] + " is not registered under its original id"); return;
            }
            Item item = BuiltInRegistries.ITEM.get(id(entry[0]));
            if (!(item instanceof BlockItem blockItem) || blockItem.getBlock() != block) {
                helper.fail(entry[0] + " has no matching block item"); return;
            }
            BlockState state = block.defaultBlockState();
            // BlockDepth: Material.rock, setBlockUnbreakable(), resistance 10.
            if (Math.abs(state.getDestroySpeed(helper.getLevel(), pos) + 1.0F) > EPSILON
                    || Math.abs(block.getExplosionResistance() - 10.0F) > EPSILON
                    || block.getSoundType(state) != SoundType.STONE || state.getLightEmission() != 0
                    || state.requiresCorrectToolForDrops()) {
                helper.fail(entry[0] + " lost BlockDepth hardness -1, resistance 10 or stone sound"); return;
            }
            if (!state.is(local) || state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(entry[0] + " must be in the local hbm:depth_pickaxe tag only"); return;
            }
            if (readResource(helper, "/assets/hbm/blockstates/" + entry[0] + ".json") == null
                    || readResource(helper, "/assets/hbm/models/block/" + entry[0] + ".json") == null
                    || readResource(helper, "/assets/hbm/models/item/" + entry[0] + ".json") == null
                    || readResource(helper, "/data/hbm/loot_tables/blocks/" + entry[0] + ".json") == null) return;
            if (DepthGameTests.class.getResourceAsStream("/assets/hbm/textures/block/" + entry[0] + ".png") == null) {
                helper.fail("Missing texture hbm:block/" + entry[0]); return;
            }
            List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), BlockPos.ZERO, null, null,
                    new ItemStack(Items.IRON_PICKAXE));
            if (drops.size() != 1 || !drops.get(0).is(block.asItem()) || drops.get(0).getCount() != 1) {
                helper.fail(entry[0] + " must drop itself once: " + drops); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void depositsMatchTheOriginalCalls(GameTestHelper helper) {
        if (BuiltInRegistries.FEATURE.get(DepthRegistration.FEATURE_ID) != DepthRegistration.FEATURE) {
            helper.fail("hbm:depth_deposit is not the ported DepthDeposit feature"); return;
        }
        if (DepthRegistration.DEPOSITS.size() != 5) {
            helper.fail("The depth deposit table has " + DepthRegistration.DEPOSITS.size() + " entries"); return;
        }
        var configured = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var placedRegistry = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        for (DepthRegistration.DepthDeposit deposit : DepthRegistration.DEPOSITS) {
            ConfiguredFeature<?, ?> feature = configured.get(id(deposit.id()));
            if (feature == null || feature.feature() != DepthRegistration.FEATURE
                    || !(feature.config() instanceof DepthDepositConfig config)) {
                helper.fail("Configured feature of " + deposit.id() + " has the wrong type"); return;
            }
            if (!BuiltInRegistries.BLOCK.getKey(config.ore()).toString().equals("hbm:" + deposit.ore())
                    || !BuiltInRegistries.BLOCK.getKey(config.filler()).toString().equals("hbm:" + deposit.filler())
                    || !BuiltInRegistries.BLOCK.getKey(config.target()).equals(new ResourceLocation(deposit.target()))
                    || config.size() != deposit.size() || Math.abs(config.fill() - deposit.fill()) > EPSILON) {
                helper.fail("Configured feature of " + deposit.id() + " has the wrong ore, filler, target, size or fill");
                return;
            }
            PlacedFeature placed = placedRegistry.get(id(deposit.id()));
            if (placed == null || placed.feature().value() != feature) {
                helper.fail("Placed feature of " + deposit.id() + " does not resolve its configured feature"); return;
            }
            if (placed.placement().size() != 5
                    || !(placed.placement().get(0) instanceof RarityFilter)
                    || !(placed.placement().get(1) instanceof InSquarePlacement)
                    || !(placed.placement().get(2) instanceof RandomOffsetPlacement)
                    || !(placed.placement().get(3) instanceof HeightRangePlacement)
                    || !(placed.placement().get(4) instanceof BiomeFilter)) {
                helper.fail("Placed feature of " + deposit.id() + " has the wrong placement modifiers"); return;
            }
            JsonObject placedJson = readResource(helper, "/data/hbm/worldgen/placed_feature/" + deposit.id() + ".json");
            if (placedJson == null) return;
            JsonObject configJson = readResource(helper,
                    "/data/hbm/worldgen/configured_feature/" + deposit.id() + ".json");
            if (configJson == null) return;
            JsonObject configBody = configJson.getAsJsonObject("config");
            if (!"hbm:depth_deposit".equals(configJson.get("type").getAsString())
                    || configBody.get("size").getAsInt() != deposit.size()
                    || Math.abs(configBody.get("fill").getAsDouble() - deposit.fill()) > EPSILON
                    || placedJson.getAsJsonArray("placement").get(0).getAsJsonObject().get("chance").getAsInt() != deposit.chance()
                    || height(placedJson, "min_inclusive") != deposit.minY()
                    || height(placedJson, "max_inclusive") != deposit.maxY()) {
                helper.fail("JSON values of " + deposit.id() + " do not match HbmWorldGen"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void biomeModifiersAddDepositsToOverworldAndNether(GameTestHelper helper) {
        var plains = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        var wastes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(Biomes.NETHER_WASTES);
        int underground = GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
        String[][] expected = {{"ore_depth_cinnebar", "depth_ores_overworld"}, {"ore_depth_borax", "depth_ores_overworld"},
                {"ore_depth_zirconium", "depth_ores_overworld"}, {"ore_depth_nether_neodymium", "depth_ores_nether"},
                {"ore_depth_nether_neodymium_high", "depth_ores_nether"}};
        for (String[] entry : expected) {
            PlacedFeature placed = helper.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE).get(id(entry[0]));
            var biome = entry[1].endsWith("nether") ? wastes : plains;
            boolean found = biome.getGenerationSettings().features().size() > underground
                    && biome.getGenerationSettings().features().get(underground).stream().anyMatch(h -> h.value() == placed);
            if (!found) {
                helper.fail(entry[0] + " is missing from its biome generation step"); return;
            }
            JsonObject modifier = readResource(helper, "/data/hbm/forge/biome_modifier/" + entry[1] + ".json");
            if (modifier == null) return;
            boolean listed = false;
            for (var feature : modifier.getAsJsonArray("features")) {
                if (("hbm:" + entry[0]).equals(feature.getAsString())) listed = true;
            }
            String biomes = entry[1].endsWith("nether") ? "#minecraft:is_nether" : "#minecraft:is_overworld";
            if (!listed || !"forge:add_features".equals(modifier.get("type").getAsString())
                    || !biomes.equals(modifier.get("biomes").getAsString())
                    || !"underground_ores".equals(modifier.get("step").getAsString())) {
                helper.fail("Biome modifier " + entry[1] + " lost " + entry[0]); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void overworldDepositPlacesOreCoreIntoStoneDepth(GameTestHelper helper) {
        // FixedRandom(1): ore where len + 1 < 5 * 0.8 (93 cells), filler where len + 1 <= 5 (164 cells).
        if (!runDeposit(helper, "ore_depth_cinnebar", Blocks.STONE, 1, 93 - 2, 164)) return;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void netherDepositPlacesOreCoreIntoStoneDepthNether(GameTestHelper helper) {
        // FixedRandom(0): ore where len < 7 * 0.6 (305 cells), filler where len <= 7 (1114 cells).
        if (!runDeposit(helper, "ore_depth_nether_neodymium", Blocks.NETHERRACK, 0, 305 - 2, 1114)) return;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void depthOreDropsMatchTheOriginal(GameTestHelper helper) {
        ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
        ItemStack fortune = new ItemStack(Items.IRON_PICKAXE);
        fortune.enchant(Enchantments.BLOCK_FORTUNE, 3);
        for (String[] entry : DROPS) {
            Block block = Ores2Registration.block(entry[0]);
            Item expected = BuiltInRegistries.ITEM.get(new ResourceLocation(entry[1]));
            int min = Integer.parseInt(entry[2]);
            int max = Integer.parseInt(entry[3]);
            if (expected == Items.AIR) {
                helper.fail("Missing drop item " + entry[1]); return;
            }
            for (int attempt = 0; attempt < 200; attempt++) {
                List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), BlockPos.ZERO,
                        null, null, pickaxe);
                if (drops.size() != 1 || !drops.get(0).is(expected)
                        || drops.get(0).getCount() < min || drops.get(0).getCount() > max) {
                    helper.fail("Wrong normal drop for " + entry[0] + ": " + drops); return;
                }
                List<ItemStack> lucky = Block.getDrops(block.defaultBlockState(), helper.getLevel(), BlockPos.ZERO,
                        null, null, fortune);
                if (lucky.size() != 1 || !lucky.get(0).is(expected) || lucky.get(0).getCount() < min
                        || lucky.get(0).getCount() > max * 4) {
                    helper.fail("Wrong fortune drop for " + entry[0] + ": " + lucky); return;
                }
            }
        }
        helper.succeed();
    }

    private static boolean runDeposit(GameTestHelper helper, String featureId, Block target, int roll,
            int expectedOre, int expectedFiller) {
        var configured = helper.getLevel().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id(featureId));
        if (!(configured.config() instanceof DepthDepositConfig config)) {
            helper.fail("No depth config for " + featureId); return false;
        }
        // Game test structures sit below y=0, where the original deposit skips every cell; run at y=20 in the same loaded column.
        BlockPos templatePos = helper.absolutePos(new BlockPos(2, 16, 2));
        BlockPos origin = new BlockPos(templatePos.getX(), 20, templatePos.getZ());
        int radius = config.size() + 1;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    helper.getLevel().setBlockAndUpdate(origin.offset(dx, dy, dz), target.defaultBlockState());
                }
            }
        }
        // Air and dirt inside the ore radius stay untouched; bedrock inside it is replaced like the target rock.
        helper.getLevel().setBlockAndUpdate(origin.offset(2, 0, 0), Blocks.AIR.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(origin.offset(-2, 0, 0), Blocks.DIRT.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(origin.offset(0, 2, 0), Blocks.BEDROCK.defaultBlockState());
        if (!DepthDepositFeature.generate(helper.getLevel(), origin, config, new FixedRandom(roll))) {
            helper.fail("Deposit " + featureId + " placed nothing"); return false;
        }
        int ore = 0;
        int filler = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    BlockState state = helper.getLevel().getBlockState(pos);
                    if (state.is(config.ore())) {
                        ore++;
                        if (pos.getY() < 1 || pos.getY() > 126) {
                            helper.fail("Deposit wrote outside the original y 1..126 at " + pos); return false;
                        }
                    } else if (state.is(config.filler())) {
                        filler++;
                        if (pos.getY() < 1 || pos.getY() > 126) {
                            helper.fail("Deposit wrote outside the original y 1..126 at " + pos); return false;
                        }
                    }
                }
            }
        }
        if (ore != expectedOre || filler != expectedFiller) {
            helper.fail("Deposit " + featureId + " wrote " + ore + " ore and " + filler + " filler instead of "
                    + expectedOre + "/" + expectedFiller); return false;
        }
        if (!helper.getLevel().getBlockState(origin).is(config.ore())
                || !helper.getLevel().getBlockState(origin.offset(2, 0, 0)).isAir()
                || !helper.getLevel().getBlockState(origin.offset(-2, 0, 0)).is(Blocks.DIRT)) {
            helper.fail("Deposit " + featureId + " lost its centre or replaced air/dirt"); return false;
        }
        return true;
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
        try (InputStream stream = DepthGameTests.class.getResourceAsStream(path)) {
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

    /** A {@link RandomSource} returning one fixed roll for every {@code nextInt(2)} sphere roll. */
    private static final class FixedRandom implements RandomSource {
        private final int roll;

        FixedRandom(int roll) {
            this.roll = roll;
        }

        @Override public RandomSource fork() { return this; }
        @Override public PositionalRandomFactory forkPositional() { throw new UnsupportedOperationException(); }
        @Override public void setSeed(long seed) { }
        @Override public int nextInt() { return 0; }
        @Override public long nextLong() { return 0L; }
        @Override public boolean nextBoolean() { return false; }
        @Override public float nextFloat() { return 0F; }
        @Override public double nextDouble() { return 0D; }
        @Override public double nextGaussian() { return 0D; }
        @Override public int nextInt(int bound) { return bound == 2 ? roll : 0; }
    }
}
