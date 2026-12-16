package com.hbm.port.material.oreworld;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.plants.PlantsRegistration;
import com.hbm.port.machine.converters.ConverterRegistration;
import com.hbm.port.machine.oil.OilRegistration;
import com.mojang.serialization.Codec;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Port of {@code com.hbm.world.gen.terrain.MapGenBubble} with the two setups from
 * {@code HbmWorld.registerNTMTerrain}: {@code ore_oil} bubbles in stone and {@code ore_oil_sand}
 * bubbles in the sand of hot, dry biomes, both with the oily surface spot and the spill hole.
 *
 * <p>Like {@link BedrockOilFeature}, every target chunk replays all source chunks in range with the
 * {@code MapGenBase} per-source seed and only writes inside itself, so a bubble that crosses chunk
 * borders comes out whole whatever order the chunks generate in.</p>
 */
public class OilBubbleFeature extends Feature<NoneFeatureConfiguration> {
    public static final int SPOT_COUNT = 150;
    public static final int SPOT_WIDTH = 7;
    private static final String[] DEAD_PLANTS = {
            "plant_dead", "plant_dead_grass", "plant_dead_flower", "plant_dead_bigflower", "plant_dead_fern"
    };
    // ForgeDirection 1..5: up, north, south, west, east
    private static final int[][] HOLE_COLUMNS = {{0, 0}, {0, -1}, {0, 1}, {-1, 0}, {1, 0}};

    public enum Kind {
        STONE(100, 8, 16, 15, 25, false),
        SAND(200, 16, 48, 56, 16, true);

        public final int frequency, minSize, maxSize, minY, rangeY, range;
        public final boolean fuzzy;

        Kind(int frequency, int minSize, int maxSize, int minY, int rangeY, boolean fuzzy) {
            this.frequency = frequency;
            this.minSize = minSize;
            this.maxSize = maxSize;
            this.minY = minY;
            this.rangeY = rangeY;
            this.range = maxSize / 8 + 1;
            this.fuzzy = fuzzy;
        }

        boolean replaces(BlockState state) {
            return this == SAND ? state.is(Blocks.SAND) || state.is(Blocks.RED_SAND)
                    : state.is(BlockTags.STONE_ORE_REPLACEABLES) || state.is(BlockTags.DEEPSLATE_ORE_REPLACEABLES);
        }

        public Block deposit() {
            return this == SAND ? OilRegistration.ORE_OIL_SAND.get() : OilRegistration.ORE_OIL.get();
        }
    }

    /** What the original read off {@code BiomeGenBase}. */
    public record Climate(float temperature, float downfall, boolean precipitation) {
        static Climate of(Holder<Biome> holder) {
            Biome biome = holder.value();
            // Savannas became as hot as deserts after 1.7.10, where they were 1.2.
            float temperature = holder.is(BiomeTags.IS_SAVANNA) ? 1.2F : biome.getBaseTemperature();
            return new Climate(temperature, biome.getModifiedClimateSettings().downfall(), biome.hasPrecipitation());
        }
    }

    @FunctionalInterface
    public interface ClimateLookup {
        Climate at(int blockX, int blockZ);
    }

    private final Kind kind;

    public OilBubbleFeature(Codec<NoneFeatureConfiguration> codec, Kind kind) {
        super(codec);
        this.kind = kind;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        // source chunks can lie outside the generation region, so ask the biome source directly
        ClimateLookup climate = (x, z) -> Climate.of(level.getUncachedNoiseBiome(x >> 2, 64 >> 2, z >> 2));
        return generate(level, origin.getX() >> 4, origin.getZ() >> 4, level.getSeed(), kind, climate) > 0;
    }

    /** Applies every bubble that reaches the target chunk; returns the number of blocks changed. */
    public static int generate(WorldGenLevel level, int targetX, int targetZ, long worldSeed, Kind kind,
            ClimateLookup climates) {
        int changed = 0;
        for (int sourceX = targetX - kind.range; sourceX <= targetX + kind.range; sourceX++) {
            for (int sourceZ = targetZ - kind.range; sourceZ <= targetZ + kind.range; sourceZ++) {
                Random random = new Random(BedrockOilFeature.sourceSeed(worldSeed, sourceX, sourceZ));
                Climate climate = climates.at(sourceX << 4, sourceZ << 4);
                int frequency = kind.frequency;
                if (climate.temperature() >= 2.0F && climate.downfall() < 0.1F) frequency /= 3;
                if (random.nextInt(frequency) != frequency - 1) continue;
                if (kind == Kind.SAND && (climate.precipitation() || climate.temperature() < 1.5F)) continue;
                changed += applySource(level, sourceX, sourceZ, targetX, targetZ, random, kind);
            }
        }
        return changed;
    }

    private static int applySource(WorldGenLevel level, int sourceX, int sourceZ, int targetX, int targetZ,
            Random random, Kind kind) {
        int xCoord = (targetX - sourceX) * 16 + random.nextInt(16);
        int zCoord = (targetZ - sourceZ) * 16 + random.nextInt(16);
        int yCoord = random.nextInt(kind.rangeY) + kind.minY;
        double radius = random.nextInt(kind.maxSize - kind.minSize) + kind.minSize;
        double radiusSqr = (radius * radius) / 2;
        int yMin = Math.max(1, (int) Math.floor(yCoord - radius));
        int yMax = Math.min(127, (int) Math.ceil(yCoord + radius));

        int baseX = targetX << 4, baseZ = targetZ << 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockState deposit = kind.deposit().defaultBlockState();
        int changed = 0;

        for (int bx = 15; bx >= 0; bx--) {
            for (int bz = 15; bz >= 0; bz--) {
                int x = xCoord + bx, z = zCoord + bz;
                if (!kind.fuzzy && x * x + z * z >= radiusSqr) continue; // whole column is outside
                for (int by = yMin; by < yMax; by++) {
                    pos.set(baseX + bx, by, baseZ + bz);
                    if (!kind.replaces(level.getBlockState(pos))) continue;
                    int y = yCoord - by;
                    double rSqr = x * x + z * z + y * y * 3;
                    if (kind.fuzzy) rSqr -= random.nextDouble() * radiusSqr / 3;
                    if (rSqr < radiusSqr) {
                        level.setBlock(pos, deposit, 2);
                        changed++;
                    }
                }
            }
        }

        random.nextInt(1); // the original rolled nextInt(1) == 0 here, which still advances the generator
        return changed + surfaceSpot(level, baseX, baseZ, xCoord, zCoord, random);
    }

    private static int surfaceSpot(WorldGenLevel level, int baseX, int baseZ, int xCoord, int zCoord,
            Random random) {
        int changed = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int top = level.getMaxBuildHeight() - 1;

        for (int i = 0; i < SPOT_COUNT; i++) {
            int offX = (int) (random.nextGaussian() * SPOT_WIDTH);
            int offZ = (int) (random.nextGaussian() * SPOT_WIDTH);
            int rx = offX - xCoord, rz = offZ - zCoord;
            if (rx < 0 || rx >= 16 || rz < 0 || rz >= 16) continue;

            for (int y = top; y >= 0; y--) {
                pos.set(baseX + rx, y, baseZ + rz);
                if (!isGround(level, pos, level.getBlockState(pos))) continue;

                boolean inner = offX * offX + offZ * offZ < (SPOT_WIDTH / 2) * (SPOT_WIDTH / 2);
                for (int oy = 1; oy > -3; oy--) {
                    pos.set(baseX + rx, y + oy, baseZ + rz);
                    BlockState sub = level.getBlockState(pos);
                    if (sub.is(Blocks.GRASS_BLOCK) || sub.is(Blocks.DIRT) || sub.is(Blocks.COARSE_DIRT)
                            || sub.is(Blocks.PODZOL)) {
                        Block dirt = inner ? DecoRegistration.DIRT_OILY.get() : DecoRegistration.DIRT_DEAD.get();
                        level.setBlock(pos, dirt.defaultBlockState(), 2);
                        changed++;
                        if (!inner && oy == 0 && random.nextInt(20) == 0) {
                            Block plant = PlantsRegistration.block(DEAD_PLANTS[random.nextInt(DEAD_PLANTS.length)]);
                            pos.move(0, 1, 0);
                            BlockState above = level.getBlockState(pos);
                            if (above.canBeReplaced() && above.getFluidState().isEmpty()) {
                                level.setBlock(pos, plant.defaultBlockState(), 2);
                                changed++;
                            }
                        }
                        break;
                    } else if (sub.is(Blocks.SAND) || sub.is(Blocks.RED_SAND)
                            || sub.is(OilRegistration.ORE_OIL_SAND.get())) {
                        Block sand = sub.is(Blocks.RED_SAND) ? DecoRegistration.SAND_DIRTY_RED.get()
                                : DecoRegistration.SAND_DIRTY.get();
                        level.setBlock(pos, sand.defaultBlockState(), 2);
                        changed++;
                        break;
                    } else if (sub.is(Blocks.STONE)) {
                        level.setBlock(pos, DecoRegistration.STONE_CRACKED.get().defaultBlockState(), 2);
                        changed++;
                        break;
                    }
                }
                break;
            }
        }

        for (int i = 0; i < HOLE_COLUMNS.length; i++) {
            int x = HOLE_COLUMNS[i][0] - xCoord, z = HOLE_COLUMNS[i][1] - zCoord;
            if (x < 0 || x >= 16 || z < 0 || z >= 16) continue;

            int solids = 0;
            for (int y = top; y >= 0; y--) {
                pos.set(baseX + x, y, baseZ + z);
                BlockState state = level.getBlockState(pos);
                if (!state.getFluidState().isEmpty()) break;
                if (!isGround(level, pos, state)) continue;

                solids++;
                BlockState cracked = DecoRegistration.STONE_CRACKED.get().defaultBlockState();
                if (i > 0) {
                    level.setBlock(pos, cracked, 2);
                    changed++;
                    if (solids >= 4) break;
                } else {
                    if (solids >= 7) break;
                    BlockState next = solids < 3 ? Blocks.AIR.defaultBlockState()
                            : solids == 3 ? ConverterRegistration.OIL_SPILL.get().defaultBlockState() : cracked;
                    level.setBlock(pos, next, 2);
                    changed++;
                }
            }
        }
        return changed;
    }

    // logs are solid, but a tree from an already decorated neighbour chunk is not the ground
    private static boolean isGround(WorldGenLevel level, BlockPos pos, BlockState state) {
        return !state.isAir() && state.isSolidRender(level, pos) && !state.is(BlockTags.LOGS);
    }
}
