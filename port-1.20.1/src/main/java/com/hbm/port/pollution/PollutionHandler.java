package com.hbm.port.pollution;

import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.armor.ArmorUtil;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.entity.glyphid.EntityGlyphid;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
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

    /** {@code PollutionHandler.maxHealth} of the original mob buff. */
    public static final UUID MOB_BUFF_HEALTH = UUID.fromString("25462f6c-2cb2-4ca8-9b47-3a011cc61207");
    /** {@code PollutionHandler.attackDamage} of the original mob buff. */
    public static final UUID MOB_BUFF_ATTACK = UUID.fromString("8f442d7c-d03f-49f6-a040-249ae742eed9");

    /**
     * The entity half of the original {@code EntityEffectHandler.handlePollution}, both halves:
     * poison (gated by {@code enablePoison} and {@code GAS_BLISTERING} helmet protection) and
     * lead poisoning (gated by {@code enableLeadPoisoning} and {@code PARTICLE_FINE} helmet
     * protection, the original {@code ArmorRegistry.hasProtection(entity, 3, ...)} helmet-slot
     * checks, ported as {@link ArmorUtil#hasAllProtection}). Both ran every 60 entity ticks at
     * the entity's eye position; the caller in {@code PollutionEvents} keeps that cadence.
     *
     * <p>Lead thresholds are the original ones, including the repeated amplifier 2: above 25
     * gives lead I, at least 50 gives lead III. The absent {@code HbmPotion.lead} is ported as
     * {@link LeadMobEffect}.</p>
     */
    public static void applyEntityEffects(LivingEntity entity) {
        if (!HbmConfig.enablePollution()) return;
        Level level = entity.level();
        if (level.isClientSide) return;
        int x = Mth.floor(entity.getX());
        int y = Mth.floor(entity.getY() + entity.getEyeHeight());
        int z = Mth.floor(entity.getZ());

        if (HbmConfig.enablePoison() && !ArmorUtil.hasAllProtection(entity, HazardClass.GAS_BLISTERING)) {
            float poison = getPollution(level, x, y, z, PollutionType.POISON);
            if (poison > 10F) {
                if (poison < 25F) {
                    entity.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
                } else if (poison < 50F) {
                    entity.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                } else {
                    entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 2));
                }
            }
        }

        if (HbmConfig.enableLeadPoisoning() && !ArmorUtil.hasAllProtection(entity, HazardClass.PARTICLE_FINE)) {
            MobEffect lead = Pollution2Registration.leadEffect();
            if (lead == null) return;
            float metal = getPollution(level, x, y, z, PollutionType.HEAVYMETAL);
            if (metal > 25F) {
                if (metal < 50F) {
                    entity.addEffect(new MobEffectInstance(lead, 100, 0));
                } else if (metal < 75F) {
                    entity.addEffect(new MobEffectInstance(lead, 100, 2));
                } else {
                    entity.addEffect(new MobEffectInstance(lead, 100, 2));
                }
            }
        }
    }

    /**
     * The heavy-metal block-break half of the original {@code ModEventHandler.onBlockBreak}:
     * breaking a block in a cell with at least 5 heavy metal poisons the (server-side) player,
     * gated by {@code enableLeadFromBlocks} and {@code PARTICLE_FINE} helmet protection.
     * Thresholds: below 10 lead I, below 25 lead II, otherwise lead III, each for 100 ticks.
     */
    public static void applyLeadFromBlock(Player player, int x, int y, int z) {
        if (!HbmConfig.enablePollution() || !HbmConfig.enableLeadFromBlocks()) return;
        if (player.level().isClientSide) return;
        if (ArmorUtil.hasAllProtection(player, HazardClass.PARTICLE_FINE)) return;
        MobEffect lead = Pollution2Registration.leadEffect();
        if (lead == null) return;
        float metal = getPollution(player.level(), x, y, z, PollutionType.HEAVYMETAL);
        if (metal < 5F) return;
        if (metal < 10F) {
            player.addEffect(new MobEffectInstance(lead, 100, 0));
        } else if (metal < 25F) {
            player.addEffect(new MobEffectInstance(lead, 100, 1));
        } else {
            player.addEffect(new MobEffectInstance(lead, 100, 2));
        }
    }

    /**
     * The original {@code PollutionHandler.decorateMob}: a hostile mob (but never a glyphid)
     * spawning in a cell with soot above {@code buffMobThreshold} gets its max health doubled
     * and its attack damage multiplied by 2.5 (operation 1 = multiply base, amounts 1.0 and
     * 1.5), then a full heal. The port hooks this at entity join (see {@code PollutionEvents});
     * the heal only runs when a modifier was newly applied, so chunk reloads do not re-top-up.
     */
    public static void decorateMob(LivingEntity living) {
        if (!HbmConfig.enablePollution()) return;
        Level level = living.level();
        if (level.isClientSide) return;
        if (!(living instanceof Enemy) || living instanceof EntityGlyphid) return;
        PollutionData data = getPollutionData(level, Mth.floor(living.getX()),
                Mth.floor(living.getY()), Mth.floor(living.getZ()));
        if (data == null) return;
        if (data.pollution[PollutionType.SOOT.ordinal()] <= HbmConfig.buffMobThreshold()) return;

        boolean applied = applyBuffModifier(living, Attributes.MAX_HEALTH, MOB_BUFF_HEALTH,
                "Soot Anger Health Increase", 1D);
        applied |= applyBuffModifier(living, Attributes.ATTACK_DAMAGE, MOB_BUFF_ATTACK,
                "Soot Anger Damage Increase", 1.5D);
        if (applied) living.heal(living.getMaxHealth());
    }

    private static boolean applyBuffModifier(LivingEntity living, net.minecraft.world.entity.ai.attributes.Attribute attribute,
            UUID id, String name, double amount) {
        AttributeInstance instance = living.getAttribute(attribute);
        if (instance == null || instance.getModifier(id) != null) return false;
        instance.addPermanentModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.MULTIPLY_BASE));
        return true;
    }

    /** The synced cell values of one server player, for the perma-sync fog packet. */
    public static float[] pollutionAt(ServerPlayer player) {
        float[] values = new float[PollutionType.values().length];
        if (!HbmConfig.enablePollution()) return values;
        PollutionData data = getPollutionData(player.level(), Mth.floor(player.getX()),
                Mth.floor(player.getY()), Mth.floor(player.getZ()));
        if (data != null) System.arraycopy(data.pollution, 0, values, 0, values.length);
        return values;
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
