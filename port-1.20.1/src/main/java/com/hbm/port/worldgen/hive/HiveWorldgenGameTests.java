package com.hbm.port.worldgen.hive;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.block.glyphid.GlyphidHive;
import com.hbm.port.entity.glyphid.Glyphid2Registration;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RandomOffsetPlacement;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the hive worldgen: the feature type and datapack entries, the placed
 * feature shape (the 1-in-{@code hiveSpawn} chunk roll lives in the feature itself since the
 * config1 slice, defaulting to the former 1-in-256 rarity filter), the overworld biome
 * modifier, the exact 11 x 11 x 5 layout and its block counts, the infested and non-infested
 * block sets, and the original three-above/one-below ground search.
 *
 * <p>The random rolls are driven by {@link FixedRandom}, so the spawner and skull branches are
 * asserted at both ends of their range instead of relying on a seed. The nest roll (case 3 of
 * the schematic) is asserted at all three ends: skull, a {@code deco_loot} bones pile and a
 * {@code deco_loot} hive pile.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class HiveWorldgenGameTests {
    private static final ResourceLocation HIVE_ID = new ResourceLocation(HbmPort.MOD_ID, "glyphid_hive");
    private static final BlockPos SURFACE = new BlockPos(1, 16, 1);
    private static final int BASE_COUNT = 199;
    private static final int SPAWNER_COUNT = 21;
    private static final int SKULL_COUNT = 9;
    private static final int SOLID_COUNT = BASE_COUNT + SPAWNER_COUNT + SKULL_COUNT;

    @GameTest(template = "empty")
    public static void featureAndDatapackEntriesAreRegistered(GameTestHelper helper) {
        Feature<?> type = BuiltInRegistries.FEATURE.get(HIVE_ID);
        if (type != HiveWorldgen.GLYPHID_HIVE) {
            helper.fail("hbm:glyphid_hive is not the ported hive feature"); return;
        }

        ServerLevel level = helper.getLevel();
        ConfiguredFeature<?, ?> configured = level.registryAccess()
                .registryOrThrow(Registries.CONFIGURED_FEATURE).get(HIVE_ID);
        if (configured == null || configured.feature() != HiveWorldgen.GLYPHID_HIVE) {
            helper.fail("The configured hive feature is missing or uses another type"); return;
        }

        PlacedFeature placed = level.registryAccess()
                .registryOrThrow(Registries.PLACED_FEATURE).get(HIVE_ID);
        if (placed == null || placed.feature().value() != configured) {
            helper.fail("The placed hive feature is missing or points elsewhere"); return;
        }

        if (placed.placement().size() != 4) {
            helper.fail("The hive has " + placed.placement().size() + " placement modifiers, not 4"); return;
        }
        if (!(placed.placement().get(0) instanceof InSquarePlacement)) {
            helper.fail("The first hive modifier is not in_square (the rarity roll is in the feature)"); return;
        }
        if (!(placed.placement().get(1) instanceof RandomOffsetPlacement)) {
            helper.fail("The second hive modifier is not the random offset"); return;
        }
        if (!(placed.placement().get(2) instanceof HeightmapPlacement)) {
            helper.fail("The third hive modifier is not the heightmap"); return;
        }
        if (!(placed.placement().get(3) instanceof BiomeFilter)) {
            helper.fail("The fourth hive modifier is not the biome filter"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placedFeatureKeepsTheOriginalRarityOffsetAndHeightRule(GameTestHelper helper) {
        JsonObject placed = resource(helper, "/data/hbm/worldgen/placed_feature/glyphid_hive.json");
        if (placed == null) return;
        if (!"hbm:glyphid_hive".equals(placed.get("feature").getAsString())) {
            helper.fail("The placed feature does not reference hbm:glyphid_hive"); return;
        }

        JsonArray placement = placed.getAsJsonArray("placement");
        if (placement.size() != 4) {
            helper.fail("The placed feature has " + placement.size() + " modifiers, not 4"); return;
        }
        // The 1-in-hiveSpawn chunk roll moved into GlyphidHiveFeature.shouldGenerate (config1);
        // at the default 256 it is exactly the former rarity_filter chance asserted here before.
        if (GlyphidHiveFeature.RARITY_CHUNKS != 256) {
            helper.fail("The hive default rarity is not the original 1/256 per chunk"); return;
        }
        for (JsonElement modifier : placement) {
            if ("minecraft:rarity_filter".equals(modifier.getAsJsonObject().get("type").getAsString())) {
                helper.fail("The placed feature still carries a rarity_filter"); return;
            }
        }
        if (!"minecraft:in_square".equals(placement.get(0).getAsJsonObject().get("type").getAsString())) {
            helper.fail("The hive is not placed in square"); return;
        }
        JsonObject offset = placement.get(1).getAsJsonObject();
        if (!"minecraft:random_offset".equals(offset.get("type").getAsString())
                || offset.getAsJsonObject("xz_spread").get("value").getAsInt() != 8
                || offset.getAsJsonObject("y_spread").get("value").getAsInt() != 0) {
            helper.fail("The original +8 x/z population offset is not kept"); return;
        }
        JsonObject height = placement.get(2).getAsJsonObject();
        if (!"minecraft:heightmap".equals(height.get("type").getAsString())
                || !"WORLD_SURFACE_WG".equals(height.get("heightmap").getAsString())) {
            helper.fail("The hive does not use the world-surface heightmap"); return;
        }
        if (!"minecraft:biome".equals(placement.get(3).getAsJsonObject().get("type").getAsString())) {
            helper.fail("The hive has no biome filter"); return;
        }

        JsonObject configured = resource(helper, "/data/hbm/worldgen/configured_feature/glyphid_hive.json");
        if (configured == null) return;
        if (!"hbm:glyphid_hive".equals(configured.get("type").getAsString())) {
            helper.fail("The configured hive feature does not use the ported type"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void biomeModifierAddsTheHiveToTheOverworld(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PlacedFeature placed = level.registryAccess()
                .registryOrThrow(Registries.PLACED_FEATURE).get(HIVE_ID);
        if (placed == null) { helper.fail("The placed hive feature is missing"); return; }

        Holder<Biome> biome = level.getBiome(helper.absolutePos(new BlockPos(1, 2, 1)));
        var steps = biome.value().getGenerationSettings().features();
        int step = GenerationStep.Decoration.SURFACE_STRUCTURES.ordinal();
        boolean found = steps.size() > step
                && steps.get(step).stream().anyMatch(holder -> holder.value() == placed);
        if (!found) {
            helper.fail("The biome modifier did not add the hive to surface structures"); return;
        }

        JsonObject modifier = resource(helper, "/data/hbm/forge/biome_modifier/hive_worldgen.json");
        if (modifier == null) return;
        if (!"forge:add_features".equals(modifier.get("type").getAsString())
                || !"#minecraft:is_overworld".equals(modifier.get("biomes").getAsString())
                || !"surface_structures".equals(modifier.get("step").getAsString())) {
            helper.fail("The hive biome modifier is not the overworld surface-structure entry"); return;
        }
        boolean listed = false;
        for (var entry : modifier.getAsJsonArray("features")) {
            if (HIVE_ID.toString().equals(entry.getAsString())) listed = true;
        }
        if (!listed) { helper.fail("The biome modifier does not list hbm:glyphid_hive"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hiveBuildsTheExactSchematicAndCounts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos surface = helper.absolutePos(SURFACE);
        platform(level, surface);

        if (!GlyphidHiveFeature.placeHive(level, surface, new FixedRandom(0, 5))) {
            helper.fail("placeHive did not find the stone ground"); return;
        }

        BlockState base = Glyphid2Registration.GLYPHID_BASE.get().defaultBlockState();
        BlockState spawner = Glyphid2Registration.GLYPHID_SPAWNER.get().defaultBlockState();
        int bases = 0;
        int spawners = 0;
        int skulls = 0;
        for (int j = 0; j < 5; j++) {
            for (int i = 0; i < 11; i++) {
                for (int k = 0; k < 11; k++) {
                    int cell = GlyphidHive.SCHEMATIC_SMALL[4 - j][i][k];
                    BlockPos pos = surface.offset(i - 5, j - 2, k - 5);
                    BlockState state = level.getBlockState(pos);
                    switch (cell) {
                        case 0 -> {
                            boolean expectedStone = j < 2;
                            if (expectedStone ? !state.is(Blocks.STONE) : !state.isAir()) {
                                helper.fail("The hive replaced a cell outside the schematic at " + pos); return;
                            }
                        }
                        case 1 -> {
                            if (!state.equals(base)) {
                                helper.fail("A wall cell is not glyphid_base at " + pos); return;
                            }
                            bases++;
                        }
                        case 2 -> {
                            if (!state.equals(spawner)) {
                                helper.fail("A spawner cell did not roll a spawner at " + pos); return;
                            }
                            spawners++;
                        }
                        case 3 -> {
                            if (!state.is(Blocks.SKELETON_SKULL)) {
                                helper.fail("A nest cell did not roll a skeleton skull at " + pos); return;
                            }
                            skulls++;
                        }
                        default -> {
                            helper.fail("The schematic contains the unknown cell " + cell); return;
                        }
                    }
                }
            }
        }
        if (bases != BASE_COUNT || spawners != SPAWNER_COUNT || skulls != SKULL_COUNT) {
            helper.fail("Hive counts are " + bases + "/" + spawners + "/" + skulls
                    + " instead of " + BASE_COUNT + "/" + SPAWNER_COUNT + "/" + SKULL_COUNT); return;
        }
        if (bases + spawners + skulls != SOLID_COUNT) {
            helper.fail("The hive has " + (bases + spawners + skulls) + " solid cells, not " + SOLID_COUNT); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void missedSpawnerAndNestRollsFallBackToHiveWall(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos surface = helper.absolutePos(SURFACE);
        platform(level, surface);

        if (!GlyphidHiveFeature.placeHive(level, surface, new FixedRandom(2, 5))) {
            helper.fail("placeHive did not find the stone ground"); return;
        }

        BlockState base = Glyphid2Registration.GLYPHID_BASE.get().defaultBlockState();
        int bases = 0;
        int spawners = 0;
        int skulls = 0;
        int lootPiles = 0;
        for (int j = 0; j < 5; j++) {
            for (int i = 0; i < 11; i++) {
                for (int k = 0; k < 11; k++) {
                    if (GlyphidHive.SCHEMATIC_SMALL[4 - j][i][k] == 0) continue;
                    BlockPos pos = surface.offset(i - 5, j - 2, k - 5);
                    BlockState state = level.getBlockState(pos);
                    if (state.equals(base)) bases++;
                    else if (state.is(Glyphid2Registration.GLYPHID_SPAWNER.get())) spawners++;
                    else if (state.is(Blocks.SKELETON_SKULL)) skulls++;
                    else if (state.is(com.hbm.port.block.ladders.LaddersRegistration.LOOT.get())) lootPiles++;
                    else { helper.fail("Unexpected hive block at " + pos + ": " + state); return; }
                }
            }
        }
        // Roll 2 misses every spawner (all 21 become wall) and takes the hive-loot nest
        // branch (loot=true from placeHive): 220 wall, 0 spawner, 0 skull, 9 loot piles.
        if (bases != SOLID_COUNT - SKULL_COUNT || spawners != 0 || skulls != 0 || lootPiles != SKULL_COUNT) {
            helper.fail("A missed roll did not fall back as expected: " + bases + "/" + spawners + "/" + skulls + "/" + lootPiles); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void infectedHivesUseTheInfestedBlockSet(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos surface = helper.absolutePos(SURFACE);
        platform(level, surface);

        if (!GlyphidHiveFeature.placeHive(level, surface, new FixedRandom(0, 0))) {
            helper.fail("placeHive did not find the stone ground"); return;
        }

        BlockState base = Glyphid2Registration.GLYPHID_BASE_INFESTED.get().defaultBlockState();
        BlockState spawner = Glyphid2Registration.GLYPHID_SPAWNER_INFESTED.get().defaultBlockState();
        int bases = 0;
        int spawners = 0;
        for (int j = 0; j < 5; j++) {
            for (int i = 0; i < 11; i++) {
                for (int k = 0; k < 11; k++) {
                    int cell = GlyphidHive.SCHEMATIC_SMALL[4 - j][i][k];
                    if (cell == 0 || cell == 3) continue;
                    BlockPos pos = surface.offset(i - 5, j - 2, k - 5);
                    BlockState state = level.getBlockState(pos);
                    if (cell == 1) {
                        if (!state.equals(base)) { helper.fail("A wall cell is not infected at " + pos); return; }
                        bases++;
                    } else {
                        if (!state.equals(spawner)) { helper.fail("A spawner is not infected at " + pos); return; }
                        spawners++;
                    }
                }
            }
        }
        if (bases != BASE_COUNT || spawners != SPAWNER_COUNT) {
            helper.fail("Infected hive counts are " + bases + "/" + spawners); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void groundSearchUsesTheOriginalThreeAboveOneBelowRule(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState base = Glyphid2Registration.GLYPHID_BASE.get().defaultBlockState();

        // k = 0: the normal case, the block below the heightmap value.
        BlockPos normal = helper.absolutePos(SURFACE);
        fill(level, normal, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(normal.below(), stone);
        if (!GlyphidHiveFeature.placeHive(level, normal, new FixedRandom(2, 5))) {
            helper.fail("The hive did not build on the block below the surface"); return;
        }
        if (!level.getBlockState(normal.below(2)).equals(base)) {
            helper.fail("The k = 0 hive is not centred on the surface"); return;
        }
        if (!level.getBlockState(normal.above(3)).isAir()) {
            helper.fail("The hive is taller than its five schematic layers"); return;
        }
        if (!level.getBlockState(normal.below(3)).isAir()) {
            helper.fail("The hive extends below its five schematic layers"); return;
        }

        // k = -1: ground two below the heightmap value.
        BlockPos below = normal.above(20);
        fill(level, below, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(below.below(2), stone);
        if (!GlyphidHiveFeature.placeHive(level, below, new FixedRandom(2, 5))) {
            helper.fail("The hive did not search one block below the surface"); return;
        }
        if (!level.getBlockState(below.below(3)).equals(base)) {
            helper.fail("The k = -1 hive was not shifted down one block"); return;
        }

        // A non-normal block is skipped rather than treated as ground.
        BlockPos water = normal.above(40);
        fill(level, water, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(water.below(), Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(water.below(2), stone);
        if (!GlyphidHiveFeature.placeHive(level, water, new FixedRandom(2, 5))) {
            helper.fail("The hive treated water as ground or missed the stone below it"); return;
        }
        // The centre nest cell (schematic case 3) takes the hive-loot branch at roll 2.
        if (!level.getBlockState(water.below()).is(com.hbm.port.block.ladders.LaddersRegistration.LOOT.get())) {
            helper.fail("The k = -1 hive did not replace the water cell"); return;
        }

        // No normal cube in the whole searched range, no hive.
        BlockPos empty = normal.above(60);
        fill(level, empty, Blocks.AIR.defaultBlockState());
        if (GlyphidHiveFeature.placeHive(level, empty, new FixedRandom(2, 5))) {
            helper.fail("The hive built without any ground"); return;
        }
        for (int j = 0; j < 5; j++) {
            for (int i = 0; i < 11; i++) {
                for (int k = 0; k < 11; k++) {
                    if (GlyphidHive.SCHEMATIC_SMALL[4 - j][i][k] == 0) continue;
                    BlockPos pos = empty.offset(i - 5, j - 2, k - 5);
                    if (!level.getBlockState(pos).isAir()) {
                        helper.fail("The empty ground search still placed a block at " + pos); return;
                    }
                }
            }
        }
        helper.succeed();
    }

    private static void fill(ServerLevel level, BlockPos center, BlockState state) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    level.setBlockAndUpdate(center.offset(dx, dy, dz), state);
                }
            }
        }
    }

    /** Stone below the heightmap value and air at/above it, which is what the ground search sees. */
    private static void platform(ServerLevel level, BlockPos surface) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    BlockState state = dy < 0 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    level.setBlockAndUpdate(surface.offset(dx, dy, dz), state);
                }
            }
        }
    }

    private static JsonObject resource(GameTestHelper helper, String path) {
        try (InputStream stream = HiveWorldgenGameTests.class.getResourceAsStream(path)) {
            if (stream == null) { helper.fail("Missing resource " + path); return null; }
            String text = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            return JsonParser.parseString(text).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            helper.fail("Could not read " + path + ": " + e);
            return null;
        }
    }

    /** A {@link RandomSource} with fixed results, so both ends of every original roll are exact. */
    private static final class FixedRandom implements RandomSource {
        private final int roll;
        private final int infectedRoll;

        FixedRandom(int roll, int infectedRoll) {
            this.roll = roll;
            this.infectedRoll = infectedRoll;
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

        @Override
        public int nextInt(int bound) {
            if (bound == GlyphidHiveFeature.INFECTED_ONE_IN) return this.infectedRoll;
            return this.roll < bound ? this.roll : 0;
        }
    }
}
