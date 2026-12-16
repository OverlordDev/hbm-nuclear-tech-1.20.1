package com.hbm.port.pollution;

import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.config.HbmConfig;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Port of {@code com.hbm.handler.pollution.PollutionHandler}: the 64 x 64 chunk pollution grid,
 * the API around it and the original spread/decay, plant-damage and poison rules.
 *
 * <p>1.7.10 kept a {@code HashMap<World, PollutionPerWorld>} filled by world load/unload events.
 * The port stores the same per-world record in {@link PollutionSavedData}, one
 * {@code DimensionDataStorage} entry per dimension, so the public API below is per-{@link Level}
 * and the data survives saves exactly where the original file did.</p>
 *
 * <p>The original config toggles {@code RadiationConfig.enablePollution} /
 * {@code MobConfig.pollutionMult} are read from {@code HbmConfig} ({@code POL_00_enablePollution},
 * default on; {@code 12.R08_pollutionMult}, runtime default 1, rampant-adjusted). When pollution
 * is disabled every accessor returns the original zero/null and every writer is a no-op. The
 * multiplier applies inside {@link #incrementPollution} exactly as in the original, so every
 * emission path (machines, fluid traits, chimneys) is scaled by it, decrements included.</p>
 */
public final class PollutionHandler {
    /** Baserate of soot generation for a furnace-equivalent machine per second. */
    public static final float SOOT_PER_SECOND = 1F / 25F;
    /** Baserate of heavy metal generation, balanced around the soot values of combustion engines. */
    public static final float HEAVY_METAL_PER_SECOND = 1F / 50F;
    /** Baserate for poison when spilled. */
    public static final float POISON_PER_SECOND = 1F / 50F;

    /** {@code x >> 6}: the original chunk cell is 64 x 64 blocks, not 16 x 16. */
    public static final int GRID_SHIFT = 6;
    /** {@code eggTimer < 60}: the spread/decay pass runs every 60 server ticks. */
    public static final int SPREAD_INTERVAL = 60;
    /** {@code DESTRUCTION_THRESHOLD}. */
    public static final float DESTRUCTION_THRESHOLD = 15F;
    /** {@code DESTRUCTION_COUNT}: attempted blocks per polluted cell per server tick. */
    public static final int DESTRUCTION_COUNT = 5;

    /// WRITERS ///

    public static void incrementPollution(Level level, int x, int y, int z, PollutionType type, float amount) {
        if (!HbmConfig.enablePollution()) return;
        PollutionSavedData data = getSavedData(level);
        if (data == null) return;
        PollutionData cell = data.getOrCreate(x >> GRID_SHIFT, z >> GRID_SHIFT);
        cell.pollution[type.ordinal()] = Mth.clamp(
                cell.pollution[type.ordinal()] + amount * (float) HbmConfig.pollutionMult(),
                0F, PollutionConfig.MAX_POLLUTION);
        data.setDirty();
    }

    public static void decrementPollution(Level level, int x, int y, int z, PollutionType type, float amount) {
        incrementPollution(level, x, y, z, type, -amount);
    }

    public static void setPollution(Level level, int x, int y, int z, PollutionType type, float amount) {
        if (!HbmConfig.enablePollution()) return;
        PollutionSavedData data = getSavedData(level);
        if (data == null) return;
        PollutionData cell = data.getOrCreate(x >> GRID_SHIFT, z >> GRID_SHIFT);
        cell.pollution[type.ordinal()] = amount;
        data.setDirty();
    }

    /** Alias used by the machine side; same arithmetic as {@link #incrementPollution}. */
    public static void pollute(Level level, BlockPos pos, PollutionType type, float amount) {
        incrementPollution(level, pos.getX(), pos.getY(), pos.getZ(), type, amount);
    }

    /// READERS ///

    public static float getPollution(Level level, int x, int y, int z, PollutionType type) {
        if (!HbmConfig.enablePollution()) return 0F;
        PollutionSavedData data = getSavedData(level);
        if (data == null) return 0F;
        PollutionData cell = data.getCell(x >> GRID_SHIFT, z >> GRID_SHIFT);
        if (cell == null) return 0F;
        return cell.pollution[type.ordinal()];
    }

    public static PollutionData getPollutionData(Level level, int x, int y, int z) {
        if (!HbmConfig.enablePollution()) return null;
        PollutionSavedData data = getSavedData(level);
        if (data == null) return null;
        return data.getCell(x >> GRID_SHIFT, z >> GRID_SHIFT);
    }

    /** {@code null} on the client, like the original's missing {@code perWorld} entry. */
    public static PollutionSavedData getSavedData(Level level) {
        if (!(level instanceof ServerLevel server)) return null;
        return PollutionSavedData.get(server);
    }

    /// SYSTEM UPDATE LOOP ///

    /**
     * One original {@code updateSystem} pass: decay every cell and push 5% of the soot and 2.5%
     * of the poison above 10 into the four horizontal neighbours. Fallout is carried unchanged,
     * exactly as in the original.
     */
    public static void spread(ServerLevel level) {
        PollutionSavedData data = getSavedData(level);
        if (data == null) return;
        HashMap<Long, PollutionData> newPollution = new HashMap<>();

        for (Map.Entry<Long, PollutionData> chunk : data.pollution.entrySet()) {
            ChunkPos pos = new ChunkPos(chunk.getKey());
            PollutionData cell = chunk.getValue();
            float[] pollutionForNeighbors = new float[PollutionType.values().length];
            int s = PollutionType.SOOT.ordinal();
            int h = PollutionType.HEAVYMETAL.ordinal();
            int p = PollutionType.POISON.ordinal();

            /* CALCULATION */
            if (cell.pollution[s] > 10) {
                pollutionForNeighbors[s] = cell.pollution[s] * 0.05F;
                cell.pollution[s] *= 0.8F;
            }
            cell.pollution[s] *= 0.99F;
            cell.pollution[h] *= 0.9995F;
            if (cell.pollution[p] > 10) {
                pollutionForNeighbors[p] = cell.pollution[p] * 0.025F;
                cell.pollution[p] *= 0.9F;
            } else {
                cell.pollution[p] *= 0.995F;
            }

            /* SPREADING: self */
            PollutionData newData = newPollution.get(chunk.getKey());
            if (newData == null) newData = new PollutionData();
            boolean shouldPut = false;
            for (int i = 0; i < newData.pollution.length; i++) {
                newData.pollution[i] += cell.pollution[i];
                if (newData.pollution[i] > 0) shouldPut = true;
            }
            if (shouldPut) newPollution.put(chunk.getKey(), newData);

            /* SPREADING: the four horizontal neighbours */
            int[][] offsets = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] offset : offsets) {
                long offKey = ChunkPos.asLong(pos.x + offset[0], pos.z + offset[1]);
                PollutionData offsetData = newPollution.get(offKey);
                if (offsetData == null) offsetData = new PollutionData();
                shouldPut = false;
                for (int i = 0; i < offsetData.pollution.length; i++) {
                    offsetData.pollution[i] += pollutionForNeighbors[i];
                    if (offsetData.pollution[i] > 0) shouldPut = true;
                }
                if (shouldPut) newPollution.put(offKey, offsetData);
            }
        }

        data.pollution.clear();
        data.pollution.putAll(newPollution);
        data.setDirty();
    }

    /**
     * One original {@code handleWorldDestruction} pass for one dimension: each cell with poison
     * of at least 15 makes five random block attempts. Grass and normal dirt become coarse dirt,
     * and tall grass, leaves and bush-type plants are removed.
     *
     * <p>Differences from 1.7.10: {@code World.getHeightValue} is represented by the 1.20.1
     * {@code MOTION_BLOCKING} heightmap (the same first-air-above-terrain value), and normal dirt
     * has no metadata in 1.20.1, so the original {@code dirt:0} test is a plain dirt-block test.
     * The original {@code Material.plants} test becomes the leaf/flower/grass tags plus
     * {@link net.minecraft.world.level.block.BushBlock}.</p>
     */
    public static void handleWorldDestruction(ServerLevel level) {
        PollutionSavedData data = getSavedData(level);
        if (data == null) return;
        for (Map.Entry<Long, PollutionData> entry : data.pollution.entrySet()) {
            float poison = entry.getValue().pollution[PollutionType.POISON.ordinal()];
            if (poison < DESTRUCTION_THRESHOLD) continue;
            ChunkPos cell = new ChunkPos(entry.getKey());
            for (int i = 0; i < DESTRUCTION_COUNT; i++) {
                int x = cell.getMinBlockX() + level.random.nextInt(64);
                int z = cell.getMinBlockZ() + level.random.nextInt(64);
                if (!level.hasChunkAt(new BlockPos(x, level.getMinBuildHeight(), z))) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - level.random.nextInt(3) + 1;
                BlockPos pos = new BlockPos(x, y, z);
                if (level.isOutsideBuildHeight(pos)) continue;
                damageBlock(level, pos);
            }
        }
    }

    /** The block conversion of {@code handleWorldDestruction}, split out so it is testable. */
    public static void damageBlock(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)) {
            level.setBlock(pos, Blocks.COARSE_DIRT.defaultBlockState(), 3);
        } else if (state.is(Blocks.GRASS)
                || state.is(Blocks.TALL_GRASS)
                || state.is(BlockTags.LEAVES)
                || state.getBlock() instanceof BushBlock) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
    }

    /// MOB EFFECTS ///

    /**
     * The poison half of the original {@code EntityEffectHandler.handlePollution}. It ran every
     * 60 entity ticks at the entity's eye position; the caller in {@code PollutionEvents} keeps
     * that cadence.
     *
     * <p>The original lead-poisoning half used the unported {@code HbmPotion.lead}; it is not
     * applied here. The original hazmat checks use the unported armor hazard API as well.</p>
     */
    public static void applyEntityEffects(LivingEntity entity) {
        if (!HbmConfig.enablePollution() || !HbmConfig.enablePoison()) return;
        Level level = entity.level();
        if (level.isClientSide) return;
        float poison = getPollution(level, Mth.floor(entity.getX()),
                Mth.floor(entity.getY() + entity.getEyeHeight()), Mth.floor(entity.getZ()), PollutionType.POISON);
        if (poison <= 10F) return;
        if (poison < 25F) {
            entity.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
        } else if (poison < 50F) {
            entity.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
        } else {
            entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 2));
        }
    }

    /// TEST AND ADMIN HELPERS ///

    public static void clear(ServerLevel level) {
        PollutionSavedData data = getSavedData(level);
        if (data == null) return;
        data.pollution.clear();
        data.setDirty();
    }

    public static int cellCount(ServerLevel level) {
        PollutionSavedData data = getSavedData(level);
        return data == null ? 0 : data.pollution.size();
    }

    private PollutionHandler() { }
}
