package com.hbm.port.nuke;

import com.hbm.port.config.HbmConfig;
import com.hbm.port.machine.satellite.SatelliteDetector;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import com.hbm.port.radiation.RadiationData;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.logic.EntityNukeExplosionMK5}, the procedural nuclear explosion
 * core. The tick body is the original one in the original order:
 *
 * <ol>
 *   <li>a strength of zero kills the entity;</li>
 *   <li>the center chunk is force loaded;</li>
 *   <li>while {@code ticksExisted < 10} and {@code strength >= 75} every living entity in
 *       {@code length * 2} is contaminated with
 *       {@code 2_500_000 / (ticksExisted * 5 + 1)} RAD, divided by the summed explosion resistance
 *       of the blocks on the line of sight and by {@code distance^2} (RAD_BYPASS, the original
 *       {@code ContaminationType.RAD_BYPASS});</li>
 *   <li>{@code ExplosionNukeGeneric.dealDamage(..., length * 2)} runs every tick;</li>
 *   <li>the first tick builds the {@link NukeRay} with the original generalized-spiral settings;</li>
 *   <li>the ray cache and the destruction pass each get {@code 50} ms per tick;</li>
 *   <li>once complete the {@link FalloutRain} is spawned with
 *       {@code (int)(length * 2.5 + falloutAdd) * falloutRange / 100} and the entity dies.</li>
 * </ol>
 *
 * <p>Deviations, all documented in {@code merge/nuke/NOTES.md}:</p>
 * <ul>
 *   <li>{@code ForgeChunkManager} does not exist on 1.20.1; the original single center-chunk ticket
 *       is replaced by {@link ServerLevel#setChunkForced}, released when the entity is removed.</li>
 *   <li>the original {@code triggerAchievement(MainRegistry.achManhattan)} has no equivalent in
 *       this port (the advancement system is not part of the slice) and is omitted.</li>
 *   <li>{@code SatelliteDetector.reportEvent} is ported and called where the original called it, on
 *       the tick that builds the explosion ray.</li>
 *   <li>the original only persisted {@code ticksExisted}; a reloaded 1.7.10 explosion therefore had
 *       {@code strength == 0} and died immediately. The port saves the full state so the entity
 *       survives a save/load cycle.</li>
 * </ul>
 */
public class NukeExplosion extends Entity {
    /** {@code EntityNukeExplosionMK5.strength}: {@code radius * 2}. */
    public int strength;
    /** {@code EntityNukeExplosionMK5.speed}: {@code ceil(100000 / strength)} rays per cache pass step. */
    public int speed;
    /** {@code EntityNukeExplosionMK5.length}: {@code strength / 2}, also the entity damage radius / 2. */
    public int length;
    /** {@code EntityNukeExplosionMK5.fallout}. */
    public boolean fallout = true;
    /** {@code EntityNukeExplosionMK5.falloutAdd}, set by {@link #moreFallout(int)}. */
    public int falloutAdd;

    private NukeRay explosion;
    private final ForcedChunkTicket chunkTicket = new ForcedChunkTicket(this);

    public NukeExplosion(EntityType<? extends NukeExplosion> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** {@code EntityNukeExplosionMK5(World, strength, speed, length)}. */
    public NukeExplosion(EntityType<? extends NukeExplosion> type, Level level, int strength, int speed, int length) {
        this(type, level);
        this.strength = strength;
        this.speed = speed;
        this.length = length;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.strength == 0) {
            this.clearChunkLoader();
            this.discard();
            return;
        }

        if (!this.level().isClientSide) {
            this.loadChunk(Mth.floor(this.getX()) >> 4, Mth.floor(this.getZ()) >> 4);
        }

        if (!this.level().isClientSide && this.fallout && this.explosion != null && this.tickCount < 10
                && this.strength >= 75) {
            this.radiate(NukeEffects.radiationAt(this.tickCount), this.length * 2D);
        }

        NukeEffects.dealDamage(this.level(), this.getX(), this.getY(), this.getZ(), this.length * 2D);

        if (this.explosion == null) {
            this.explosion = new NukeRay(this.level(), Mth.floor(this.getX()), Mth.floor(this.getY()),
                    Mth.floor(this.getZ()), this.strength, this.speed, this.length);
            if (this.fallout) this.depositChunkRadiation();
            SatelliteDetector.reportEvent(this.level(), SatelliteDetector.DURATION_HIGH,
                    SatelliteDetector.BurstIntensity.HIGH, this.getX(), this.getZ());
        }

        if (!this.explosion.isComplete()) {
            this.explosion.cacheChunksTick(HbmConfig.mk5());
            this.explosion.destructionTick(HbmConfig.mk5());
        } else {
            if (this.fallout) {
                FalloutRain rain = new FalloutRain(NukeRegistration.FALLOUT_RAIN.get(), this.level(),
                        falloutScale(this.length, this.falloutAdd));
                rain.setPos(this.getX(), this.getY(), this.getZ());
                this.level().addFreshEntity(rain);
            }
            this.clearChunkLoader();
            this.discard();
        }
    }

    /** {@code radiate}: the original resistance-summed line of sight contamination. */
    private void radiate(float rads, double range) {
        double x = this.getX();
        double y = this.getY();
        double z = this.getZ();
        AABB box = new AABB(x - range, y - range, z - range, x + range, y + range, z + range);
        List<LivingEntity> entities = this.level().getEntitiesOfClass(LivingEntity.class, box);

        for (LivingEntity entity : entities) {
            Vec3 vec = new Vec3(entity.getX() - x, entity.getY() + entity.getEyeHeight() - y, entity.getZ() - z);
            double len = vec.length();
            if (len == 0D) continue;
            vec = vec.normalize();

            float res = 0F;
            for (int i = 1; i < len; i++) {
                BlockPos pos = BlockPos.containing(x + vec.x * i, y + vec.y * i, z + vec.z * i);
                BlockState state = this.level().getBlockState(pos);
                res += state.getExplosionResistance(this.level(), pos, null);
            }
            if (res < 1F) res = 1F;

            float eRads = rads;
            eRads /= res;
            eRads /= (float) (len * len);

            RadiationContamination.contaminate(entity, ContaminationType.RAD_BYPASS, eRads);
        }
    }

    /**
     * The port's chunk-radiation hook; see {@link NukeConfig#FALLOUT_CHUNK_RAD}. The 1.7.10
     * explosion wrote no chunk radiation, this single deposit is the documented bridge to the
     * ported chunk radiation system.
     */
    private void depositChunkRadiation() {
        if (this.level().isClientSide) return;
        RadiationData.increment(this.level(), Mth.floor(this.getX()), Mth.floor(this.getY()),
                Mth.floor(this.getZ()), NukeConfig.FALLOUT_CHUNK_RAD);
    }

    /** {@code EntityNukeExplosionMK5.statFac}: the original radius defaults and strength math. */
    public static NukeExplosion statFac(Level level, int r, double x, double y, double z) {
        int strength = blastStrength(r);
        NukeExplosion mk5 = new NukeExplosion(NukeRegistration.NUKE_EXPLOSION.get(), level, strength,
                blastSpeed(strength), blastLength(strength));
        mk5.setPos(x, y, z);
        mk5.loadChunk(Mth.floor(x) >> 4, Mth.floor(z) >> 4);
        return mk5;
    }

    /** {@code statFac} with {@code fallout = false}. */
    public static NukeExplosion statFacNoRad(Level level, int r, double x, double y, double z) {
        NukeExplosion mk5 = statFac(level, r, x, y, z);
        mk5.fallout = false;
        return mk5;
    }

    /** {@code statFac}'s radius step: 0 becomes 25, then the radius is doubled. */
    public static int blastStrength(int radius) {
        if (radius == 0) radius = 25;
        return radius * 2;
    }

    /** {@code statFac}'s {@code speed = (int) Math.ceil(100000 / strength)}. */
    public static int blastSpeed(int strength) {
        if (strength <= 0) return 0;
        return (int) Math.ceil(100_000D / strength);
    }

    /** {@code statFac}'s {@code length = strength / 2}. */
    public static int blastLength(int strength) {
        return strength / 2;
    }

    /** {@code setScale((int)(length * 2.5 + falloutAdd) * BombConfig.falloutRange / 100)}. */
    public static int falloutScale(int length, int falloutAdd) {
        return (int) (length * 2.5D + falloutAdd) * HbmConfig.falloutRange() / 100;
    }

    /** {@code moreFallout(int)}: adds to the fallout radius of the rain. */
    public NukeExplosion moreFallout(int fallout) {
        this.falloutAdd = fallout;
        return this;
    }

    /** The original chunk ticket replacement: force load exactly one chunk. */
    public void loadChunk(int chunkX, int chunkZ) {
        this.chunkTicket.load(chunkX, chunkZ);
    }

    public void clearChunkLoader() {
        this.chunkTicket.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        this.clearChunkLoader();
        if (this.explosion != null) this.explosion.cancel();
        super.remove(reason);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("strength", this.strength);
        tag.putInt("speed", this.speed);
        tag.putInt("length", this.length);
        tag.putBoolean("fallout", this.fallout);
        tag.putInt("falloutAdd", this.falloutAdd);
        tag.putInt("ticksExisted", this.tickCount);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.strength = tag.getInt("strength");
        this.speed = tag.contains("speed") ? tag.getInt("speed") : blastSpeed(this.strength);
        this.length = tag.contains("length") ? tag.getInt("length") : blastLength(this.strength);
        this.fallout = !tag.contains("fallout") || tag.getBoolean("fallout");
        this.falloutAdd = tag.getInt("falloutAdd");
        this.tickCount = tag.getInt("ticksExisted");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
}
