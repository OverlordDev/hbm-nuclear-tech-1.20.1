package com.hbm.port.material.oreworld;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.plants.PlantsRegistration;
import com.hbm.port.machine.oil.OilRegistration;
import com.mojang.serialization.Codec;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Port of {@code com.hbm.world.gen.terrain.MapGenBedrockOil} ({@code HbmWorld.setup}:
 * {@code new MapGenBedrockOil(WorldConfig.bedrockOilSpawn)} with the default frequency 200 and
 * range 4): the source chunk's bedrock-oil node and the surface oil damage around it.
 *
 * <p>The original runs inside {@code MapGenBase.func_151539_a}: a fresh {@link Random} seeded
 * with the world seed draws two multiplier longs; for every source chunk in the 9 x 9 chunk
 * region around the target chunk it reseeds a new {@link Random} with
 * {@code (sourceX * mulX) ^ (sourceZ * mulZ) ^ worldSeed} and rolls
 * {@code rand.nextInt(200) == 198}. A hit runs the node and the damage against the target
 * chunk using the same per-source RNG. This feature reproduces that loop exactly against the
 * current target chunk's live block states (the 1.7.10 block array is not available at feature
 * time; the stone/bedrock and air checks are the equivalent block-state tests). The placed
 * feature runs once per overworld chunk with the height range fixed at Y 0, so the original
 * absolute Y 0..4 layer is unchanged.</p>
 *
 * <p>Surface damage matches the latest original: {@code rx = (int)(rand.nextGaussian() *
 * spotWidth) - xCoord} (using the MapGenBase RNG, not {@code world.rand}),
 * {@code addWillows = true} placing {@code plant_flower_cd0}, dead plant subtypes on
 * {@code rand.nextInt(20) == 0} at {@code oy == 0}, oily/dead dirt at 1/10, dirty sand and
 * cracked stone. The {@code src/main} 1.7.10 code was read at commit 7d6fea764
 * ("fix semi-flipped oily spot gaussian distribution").</p>
 */
public class BedrockOilFeature extends Feature<NoneFeatureConfiguration> {
    public static final int FREQUENCY = 200;
    public static final int RANGE = 4;
    public static final int SPOT_WIDTH = 5;
    public static final int SPOT_COUNT = 50;
    public static final boolean ADD_WILLOWS = true;
    public static final int DEAD_META_COUNT = 5;
    private static final String[] DEAD_PLANTS = {
            "plant_dead", "plant_dead_grass", "plant_dead_flower", "plant_dead_bigflower", "plant_dead_fern"
    };

    public BedrockOilFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        BlockPos origin = context.origin();
        int chunkX = origin.getX() >> 4;
        int chunkZ = origin.getZ() >> 4;
        return generate(context.level(), chunkX, chunkZ, context.level().getSeed()) > 0;
    }

    /** The per-source-chunk seed from {@code MapGenBase.func_151539_a}. */
    public static long sourceSeed(long worldSeed, int sourceChunkX, int sourceChunkZ) {
        Random setup = new Random(worldSeed);
        long mulX = setup.nextLong();
        long mulZ = setup.nextLong();
        return (long) sourceChunkX * mulX ^ (long) sourceChunkZ * mulZ ^ worldSeed;
    }

    /** Runs the original 9 x 9 source-chunk scan against the target chunk; returns blocks changed. */
    public static int generate(WorldGenLevel level, int targetChunkX, int targetChunkZ, long worldSeed) {
        Random setup = new Random(worldSeed);
        long mulX = setup.nextLong();
        long mulZ = setup.nextLong();
        int changed = 0;
        for (int sourceX = targetChunkX - RANGE; sourceX <= targetChunkX + RANGE; sourceX++) {
            for (int sourceZ = targetChunkZ - RANGE; sourceZ <= targetChunkZ + RANGE; sourceZ++) {
                Random random = new Random((long) sourceX * mulX ^ (long) sourceZ * mulZ ^ worldSeed);
                if (random.nextInt(FREQUENCY) != FREQUENCY - 2) continue;
                changed += applySourceChunk(level, sourceX, sourceZ, targetChunkX, targetChunkZ, random);
            }
        }
        return changed;
    }

    private static int applySourceChunk(WorldGenLevel level, int sourceChunkX, int sourceChunkZ,
            int targetChunkX, int targetChunkZ, Random random) {
        int changed = 0;
        int xCoord = (targetChunkX - sourceChunkX) * 16 + random.nextInt(16);
        int zCoord = (targetChunkZ - sourceChunkZ) * 16 + random.nextInt(16);
        int baseX = targetChunkX << 4;
        int baseZ = targetChunkZ << 4;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Block oil = OreWorldRegistration.ORE_BEDROCK_OIL.get();

        for (int bx = 15; bx >= 0; bx--) {
            for (int bz = 15; bz >= 0; bz--) {
                for (int y = 0; y < 5; y++) {
                    int x = xCoord + bx;
                    int z = zCoord + bz;
                    if (Math.abs(x) >= 5 || Math.abs(z) >= 5 || Math.abs(x) + Math.abs(y) + Math.abs(z) > 6) {
                        continue;
                    }
                    pos.set(baseX + bx, y, baseZ + bz);
                    BlockState state = level.getBlockState(pos);
                    if (state.is(Blocks.STONE) || state.is(Blocks.BEDROCK)) {
                        level.setBlock(pos, oil.defaultBlockState(), 2);
                        changed++;
                    }
                }
            }
        }

        for (int i = 0; i < SPOT_COUNT; i++) {
            int rx = (int) (random.nextGaussian() * SPOT_WIDTH) - xCoord;
            int rz = (int) (random.nextGaussian() * SPOT_WIDTH) - zCoord;
            if (rx < 0 || rx >= 16 || rz < 0 || rz >= 16) continue;

            for (int y = 127; y >= 0; y--) {
                pos.set(baseX + rx, y, baseZ + rz);
                BlockState surface = level.getBlockState(pos);
                if (surface.isAir() || !surface.isSolidRender(level, pos)) continue;

                for (int oy = 1; oy > -3; oy--) {
                    pos.set(baseX + rx, y + oy, baseZ + rz);
                    BlockState sub = level.getBlockState(pos);
                    if (sub.is(Blocks.GRASS_BLOCK) || sub.is(Blocks.DIRT)) {
                        Block dirt = random.nextInt(10) == 0 ? DecoRegistration.DIRT_OILY.get()
                                : DecoRegistration.DIRT_DEAD.get();
                        level.setBlock(pos, dirt.defaultBlockState(), 2);
                        changed++;

                        if (ADD_WILLOWS && oy == 0 && random.nextInt(50) == 0) {
                            pos.set(baseX + rx, y + oy + 1, baseZ + rz);
                            level.setBlock(pos, PlantsRegistration.block("plant_flower_cd0").defaultBlockState(), 2);
                            changed++;
                        }
                        if (oy == 0 && random.nextInt(20) == 0) {
                            int deadMeta = random.nextInt(DEAD_META_COUNT);
                            pos.set(baseX + rx, y + oy + 1, baseZ + rz);
                            level.setBlock(pos, PlantsRegistration.block(DEAD_PLANTS[deadMeta]).defaultBlockState(), 2);
                            changed++;
                        }
                        break;
                    } else if (sub.is(Blocks.SAND) || sub.is(OilRegistration.ORE_OIL_SAND.get())
                            || sub.is(Blocks.RED_SAND)) {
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
        return changed;
    }
}
