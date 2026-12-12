package com.hbm.port.missile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.missile.EntityMissileBaseNT} for the conventional tier 0..2
 * warheads. The flight is the original one: spawn with {@code motionY = 2}, a horizontal heading
 * whose per-tick acceleration is {@code 1 / distance} and whose vertical deceleration is
 * {@code 2 / distance}, a speed multiplier that starts at 0 and rises by
 * {@code clamp(ticks / 60 * 0.05, 0, 0.05)} up to 4, and the post-apogee sign flip that steers the
 * missile back onto the target. Position advances by {@code motion * velocity} per tick and the
 * impact check is the original block-only hitscan; entities are not hit, exactly like
 * {@code doesImpactEntities() == false}.
 *
 * <p>ForgeChunkManager does not exist on 1.20.1 and no entity ticket API replaces it, so the
 * original neighboring-chunk force-loading is not ported. Missiles fly inside the chunks already
 * loaded by the pad/player; this is documented in {@code merge/missiles/NOTES.md}. Contrail
 * particles are reduced to a cheap smoke plume; the original custom particle system is not ported.
 */
public class MissileEntity extends Projectile {
    /** {@code EntityMissileBaseNT.MAX_VELOCITY}, hardcoded in the original as 4. */
    public static final double MAX_VELOCITY = 4D;
    /** Safety net only: the original had no in-air lifetime, this keeps stray missiles bounded. */
    public static final int MAX_LIFE = 2_400;

    private static final EntityDataAccessor<Integer> DATA_TYPE =
            SynchedEntityData.defineId(MissileEntity.class, EntityDataSerializers.INT);

    public int startX;
    public int startZ;
    public int targetX;
    public int targetZ;
    public double velocity;
    public double decelY;
    public double accelXZ;
    public int health = 50;
    /** The original {@code ticksExisted}; maintained here so manual ticks in tests fly the same. */
    public int age;

    public MissileEntity(EntityType<? extends MissileEntity> type, Level level) {
        super(type, level);
        this.startX = (int) this.getX();
        this.startZ = (int) this.getZ();
        this.targetX = this.startX;
        this.targetZ = this.startZ;
    }

    /** Original {@code EntityMissileBaseNT(World, float x, y, z, int targetX, int targetZ)}. */
    public MissileEntity(Level level, double x, double y, double z, int targetX, int targetZ, MissileType type) {
        this(MissileRegistration.MISSILE_ENTITY.get(), level);
        this.setPos(x, y, z);
        this.startX = (int) x;
        this.startZ = (int) z;
        this.targetX = targetX;
        this.targetZ = targetZ;
        this.setMissileType(type);
        this.setDeltaMovement(0D, 2D, 0D);

        double length = Math.sqrt((double) (targetX - this.startX) * (targetX - this.startX)
                + (double) (targetZ - this.startZ) * (targetZ - this.startZ));
        if (length < 1.0E-4D) {
            /* The original divided by zero here; guard the degenerate vertical shot. */
            this.accelXZ = 0.05D;
            this.decelY = 0.1D;
        } else {
            this.accelXZ = 1D / length;
            this.decelY = 2D / length;
        }
        this.velocity = 0D;
        this.setYRot((float) (Math.atan2(targetX - x, targetZ - z) * 180D / Math.PI));
        this.setXRot(90F);
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TYPE, MissileType.GENERIC.ordinal());
    }

    public MissileType getMissileType() { return MissileType.byId(this.entityData.get(DATA_TYPE)); }
    public void setMissileType(MissileType type) { this.entityData.set(DATA_TYPE, type.ordinal()); }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.spawnContrail();
            return;
        }
        if (this.age > MAX_LIFE) { this.discard(); return; }
        this.age++;

        double speed = this.velocity;
        Vec3 from = this.position();
        Vec3 to = from.add(this.getDeltaMovement().scale(speed));
        BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            this.setPos(hit.getLocation());
            this.onMissileImpact();
            return;
        }
        this.setPos(to);

        if (this.velocity < MAX_VELOCITY) {
            this.velocity += Mth.clamp(this.age / 60D * 0.05D, 0D, 0.05D);
        }
        if (this.velocity > MAX_VELOCITY) this.velocity = MAX_VELOCITY;

        Vec3 motion = this.getDeltaMovement();
        motion = new Vec3(motion.x, motion.y - this.decelY * this.velocity, motion.z);
        Vec3 heading = new Vec3(this.targetX - this.startX, 0D, this.targetZ - this.startZ);
        if (heading.lengthSqr() > 0D) {
            heading = heading.normalize().scale(this.accelXZ);
            if (motion.y > 0D) motion = motion.add(heading.x * this.velocity, 0D, heading.z * this.velocity);
            if (motion.y < 0D) motion = motion.subtract(heading.x * this.velocity, 0D, heading.z * this.velocity);
        }
        this.setDeltaMovement(motion);

        this.setYRot((float) (Math.atan2(this.targetX - this.getX(), this.targetZ - this.getZ()) * 180D / Math.PI));
        float horizontal = Mth.sqrt((float) (motion.x * motion.x + motion.z * motion.z));
        this.setXRot((float) (Math.atan2(motion.y, horizontal) * 180D / Math.PI) - 90F);

        if (motion.y < -1.5D && this.getMissileType().isCluster()) {
            this.onMissileImpact();
        }
    }

    /** Original {@code onMissileImpact} dispatch for the ported warhead kinds. */
    public void onMissileImpact() {
        MissileType type = this.getMissileType();
        double x = this.getX(), y = this.getY(), z = this.getZ();
        switch (type.effect()) {
            case SELLAFIELD -> MissileEffects.sellafield(this.level(), x, y, z, (int) type.radius());
            case STANDARD -> {
                MissileEffects.standard(this.level(), x, y, z, type.radius(), type.resolution(), type.fire());
                if (type == MissileType.INCENDIARY_STRONG) {
                    MissileEffects.igniteFlammable(this.level(), Mth.floor(x + 0.5F), Mth.floor(y + 0.5F),
                            Mth.floor(z + 0.5F), 25);
                }
            }
            case VANILLA -> MissileEffects.vanilla(this.level(), x, y, z, type.radius(), type.fire());
            case CLUSTER -> MissileEffects.cluster(this.level(), x, y, z, type.radius(), type.fire(),
                    type.count(), this.getYRot(), this.getXRot());
            case BUSTER -> MissileEffects.buster(this.level(), x, y, z, type.radius(), type.count());
        }
        this.discard();
    }

    /** Original {@code killMissile}: the 5 block death explosion. */
    public void killMissile() {
        if (!this.isRemoved()) {
            this.discard();
            MissileEffects.vanilla(this.level(), this.getX(), this.getY(), this.getZ(), 5F, false);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return false;
        if (this.level().isClientSide) return true;
        this.health -= amount;
        if (this.health <= 0F) this.killMissile();
        return true;
    }

    @Override public boolean isPickable() { return true; }

    private void spawnContrail() {
        if (this.tickCount % 2 != 0) return;
        Vec3 motion = this.getDeltaMovement().normalize();
        this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                this.getX() - motion.x * 0.5D, this.getY() - motion.y * 0.5D, this.getZ() - motion.z * 0.5D,
                -motion.x * 0.05D, -motion.y * 0.05D, -motion.z * 0.05D);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("moX", this.getDeltaMovement().x);
        tag.putDouble("moY", this.getDeltaMovement().y);
        tag.putDouble("moZ", this.getDeltaMovement().z);
        tag.putDouble("poX", this.getX());
        tag.putDouble("poY", this.getY());
        tag.putDouble("poZ", this.getZ());
        tag.putDouble("decel", this.decelY);
        tag.putDouble("accel", this.accelXZ);
        tag.putInt("tX", this.targetX);
        tag.putInt("tZ", this.targetZ);
        tag.putInt("sX", this.startX);
        tag.putInt("sZ", this.startZ);
        tag.putDouble("veloc", this.velocity);
        tag.putInt("missile", this.getMissileType().ordinal());
        tag.putInt("health", this.health);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.setDeltaMovement(tag.getDouble("moX"), tag.getDouble("moY"), tag.getDouble("moZ"));
        this.setPos(tag.getDouble("poX"), tag.getDouble("poY"), tag.getDouble("poZ"));
        this.decelY = tag.getDouble("decel");
        this.accelXZ = tag.getDouble("accel");
        this.targetX = tag.getInt("tX");
        this.targetZ = tag.getInt("tZ");
        this.startX = tag.getInt("sX");
        this.startZ = tag.getInt("sZ");
        this.velocity = tag.getDouble("veloc");
        this.setMissileType(MissileType.byId(tag.getInt("missile")));
        this.health = tag.contains("health") ? tag.getInt("health") : 50;
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
