package com.hbm.port.block.glyphid;

import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.entity.glyphid.EntityGlyphid;
import com.hbm.port.entity.glyphid.EntityGlyphidBehemoth;
import com.hbm.port.entity.glyphid.EntityGlyphidBlaster;
import com.hbm.port.entity.glyphid.EntityGlyphidBombardier;
import com.hbm.port.entity.glyphid.EntityGlyphidBrawler;
import com.hbm.port.entity.glyphid.EntityGlyphidBrenda;
import com.hbm.port.entity.glyphid.EntityGlyphidDigger;
import com.hbm.port.entity.glyphid.EntityGlyphidNuclear;
import com.hbm.port.entity.glyphid.EntityGlyphidScout;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.entity.glyphid.Glyphid2Registration;
import com.hbm.port.entity.glyphid.GlyphidConfig;
import com.hbm.port.entity.glyphid.GlyphidRegistration;
import com.hbm.port.pollution.PollutionHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code BlockGlyphidSpawner.TileEntityGlpyhidSpawner}: every
 * {@code MobConfig.swarmCooldown} ticks (and once right after placement) it rolls the original
 * glyphid swarm for the surrounding soot level and spawns it in a seven-block column around the
 * block, then optionally adds a scout.
 *
 * <p>The spawn table is the original order and the original chances:
 * grunt, bombardier, brawler, digger, blaster, behemoth, brenda, Big Man Johnson. The wave size
 * formula is {@code min(baseSwarmSize * max(swarmScalingMult * soot / sootStep, 1), 10)} with the
 * {@code size <= swarmAmount} loop condition and the {@code 100} iteration cap, including the
 * original per-type chance formula
 * {@code (int) (base + (mod - mod / max((soot + 1) / 3, 1)))}.</p>
 *
 * <p>Substitutions: the original iterated {@code worldObj.loadedEntityList} for the
 * {@code spawnMax} count; 1.20.1 exposes {@link ServerLevel#getAllEntities()}. The original
 * {@code getCanSpawnHere} body checks are reproduced verbatim in {@link #canSpawnHere} (difficulty,
 * collision, liquid) instead of going through {@code Mob.checkSpawnRules}, whose 1.20.1 Forge
 * super implementation adds a spawn-placement check the original did not have. The original built
 * its swarm with an unseeded {@link Random}; the public overload taking a {@link Random} exists so
 * the wave can be tested deterministically and is used only by tests.</p>
 */
public class GlyphidSpawnerBlockEntity extends BlockEntity {
    public static final int SPAWN_TRIES = 7;
    public static final int SWARM_CAP = 100;

    /** {@code spawnMap}: entity constructor plus the original chance triplet. */
    public record SpawnEntry(Function<Level, EntityGlyphid> factory, int[] chance) { }

    public static final List<SpawnEntry> SPAWN_MAP = List.of(
            new SpawnEntry(level -> new EntityGlyphid(GlyphidRegistration.GLYPHID.get(), level),
                    GlyphidConfig.GLYPHID_CHANCE),
            new SpawnEntry(level -> new EntityGlyphidBombardier(
                    GlyphidRegistration.GLYPHID_BOMBARDIER.get(), level), GlyphidConfig.BOMBARDIER_CHANCE),
            new SpawnEntry(level -> new EntityGlyphidBrawler(
                    GlyphidRegistration.GLYPHID_BRAWLER.get(), level), GlyphidConfig.BRAWLER_CHANCE),
            new SpawnEntry(level -> new EntityGlyphidDigger(
                    GlyphidRegistration.GLYPHID_DIGGER.get(), level), GlyphidConfig.DIGGER_CHANCE),
            new SpawnEntry(level -> new EntityGlyphidBlaster(
                    Glyphid2Registration.GLYPHID_BLASTER.get(), level), GlyphidConfig.BLASTER_CHANCE),
            new SpawnEntry(level -> new EntityGlyphidBehemoth(
                    GlyphidRegistration.GLYPHID_BEHEMOTH.get(), level), GlyphidConfig.BEHEMOTH_CHANCE),
            new SpawnEntry(level -> new EntityGlyphidBrenda(
                    Glyphid2Registration.GLYPHID_BRENDA.get(), level), GlyphidConfig.BRENDA_CHANCE),
            new SpawnEntry(level -> new EntityGlyphidNuclear(
                    Glyphid2Registration.GLYPHID_NUCLEAR.get(), level), GlyphidConfig.JOHNSON_CHANCE));

    /**
     * The live {@code MobConfig} chance triplet for a {@link #SPAWN_MAP} entry, in the original
     * order (grunt, bombardier, brawler, digger, blaster, behemoth, brenda, Johnson). The map's
     * own arrays keep the compiled-in defaults; the config values win at spawn time.
     */
    public static int[] chanceFor(int entryIndex) {
        return switch (entryIndex) {
            case 0 -> HbmConfig.glyphidChance();
            case 1 -> HbmConfig.bombardierChance();
            case 2 -> HbmConfig.brawlerChance();
            case 3 -> HbmConfig.diggerChance();
            case 4 -> HbmConfig.blasterChance();
            case 5 -> HbmConfig.behemothChance();
            case 6 -> HbmConfig.brendaChance();
            case 7 -> HbmConfig.johnsonChance();
            default -> SPAWN_MAP.get(entryIndex).chance();
        };
    }

    public boolean initialSpawn = true;

    public GlyphidSpawnerBlockEntity(BlockPos pos, BlockState state) {
        super(Glyphid2Registration.GLYPHID_SPAWNER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GlyphidSpawnerBlockEntity spawner) {
        spawner.tick();
    }

    /** {@code TileEntityGlpyhidSpawner.updateEntity}, server side. */
    public void tick() {
        Level level = this.level;
        if (level == null || level.isClientSide) return;
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        if (!this.initialSpawn && level.getGameTime() % HbmConfig.swarmCooldown() != 0) return;

        this.initialSpawn = false;
        if (!(level instanceof ServerLevel server)) return;

        int count = 0;
        for (Entity entity : server.getAllEntities()) {
            if (entity instanceof EntityGlyphid) {
                count++;
                if (count >= HbmConfig.spawnMax()) return;
            }
        }

        BlockPos pos = this.worldPosition;
        AABB box = new AABB(pos.getX() - 5, pos.getY() + 1, pos.getZ() - 5,
                pos.getX() + 6, pos.getY() + 7, pos.getZ() + 6);
        List<EntityGlyphid> nearby = level.getEntitiesOfClass(EntityGlyphid.class, box);
        float soot = PollutionHandler.getPollution(level, pos.getX(), pos.getY(), pos.getZ(),
                PollutionType.SOOT);
        int subtype = variant();

        if (nearby.size() > 3 && subtype != EntityGlyphid.TYPE_RADIOACTIVE) return;

        List<EntityGlyphid> swarm = createSwarm(soot, subtype);
        for (EntityGlyphid glyphid : swarm) trySpawnEntity(glyphid);
        // The original clears initialSpawn before this roll, so the check is always true here.
        if (!this.initialSpawn
                && level.random.nextInt(HbmConfig.scoutSwarmSpawnChance() + 1) == 0
                && soot >= HbmConfig.scoutThreshold()
                && subtype != EntityGlyphid.TYPE_RADIOACTIVE) {
            EntityGlyphidScout scout = new EntityGlyphidScout(GlyphidRegistration.GLYPHID_SCOUT.get(), level);
            if (subtype == EntityGlyphid.TYPE_INFECTED) scout.setSubtype(EntityGlyphid.TYPE_INFECTED);
            trySpawnEntity(scout);
        }
    }

    /** Original metadata as a variant constant. */
    public int variant() {
        return getBlockState().getBlock() instanceof GlyphidSpawnerBlock spawner ? spawner.variant() : 0;
    }

    public void trySpawnEntity(EntityGlyphid glyphid) {
        double offsetX = glyphid.getRandom().nextGaussian() * 3D;
        double offsetZ = glyphid.getRandom().nextGaussian() * 3D;
        BlockPos pos = this.worldPosition;

        for (int i = 0; i < SPAWN_TRIES; i++) {
            glyphid.moveTo(pos.getX() + 0.5D + offsetX, pos.getY() - 2 + i, pos.getZ() + 0.5D + offsetZ,
                    this.level.random.nextFloat() * 360F, 0F);
            if (canSpawnHere(glyphid)) {
                this.level.addFreshEntity(glyphid);
                return;
            }
        }
    }

    /**
     * {@code EntityGlyphid.getCanSpawnHere()} as the original spawner calls it: difficulty,
     * collision and liquid. The port's {@code checkSpawnRules} additionally runs the Forge
     * spawn-placement super implementation, which is not part of the original position check.
     */
    public boolean canSpawnHere(EntityGlyphid glyphid) {
        return this.level.getDifficulty() != Difficulty.PEACEFUL
                && this.level.noCollision(glyphid, glyphid.getBoundingBox())
                && !this.level.containsAnyLiquid(glyphid.getBoundingBox());
    }

    public List<EntityGlyphid> createSwarm(float soot, int metadata) {
        return createSwarm(soot, metadata, new Random());
    }

    /** {@code createSwarm}; the random argument mirrors the original local {@code new Random()}. */
    public List<EntityGlyphid> createSwarm(float soot, int metadata, Random random) {
        List<EntityGlyphid> currentSpawns = new ArrayList<>();
        int swarmAmount = (int) Math.min(
                HbmConfig.baseSwarmSize()
                        * Math.max(HbmConfig.swarmScalingMult() * (soot / HbmConfig.sootStep()), 1),
                10);
        int cap = SWARM_CAP;

        while (currentSpawns.size() <= swarmAmount && cap >= 0) {
            for (int entryIndex = 0; entryIndex < SPAWN_MAP.size(); entryIndex++) {
                SpawnEntry glyphid = SPAWN_MAP.get(entryIndex);
                int[] chance = chanceFor(entryIndex);
                int adjustedChance = (int) (chance[0]
                        + (chance[1] - chance[1] / Math.max((soot + 1) / 3F, 1F)));
                if (soot >= chance[2] && random.nextInt(100) <= adjustedChance) {
                    EntityGlyphid entity = glyphid.factory().apply(this.level);
                    if (metadata == EntityGlyphid.TYPE_INFECTED) {
                        entity.setSubtype(EntityGlyphid.TYPE_INFECTED);
                    }
                    if (metadata == EntityGlyphid.TYPE_RADIOACTIVE) {
                        entity.setSubtype(EntityGlyphid.TYPE_RADIOACTIVE);
                    }
                    currentSpawns.add(entity);
                }
            }
            cap--;
        }
        return currentSpawns;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("initialSpawn", this.initialSpawn);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.initialSpawn = tag.getBoolean("initialSpawn");
    }
}
