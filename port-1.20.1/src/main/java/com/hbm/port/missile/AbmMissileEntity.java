package com.hbm.port.missile;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code EntityMissileAntiBallistic}: 1.5 x 1.5 hitbox, {@code baseSpeed = 1.5}, velocity
 * grows 0.1 per tick to 6, the first 40 ticks hold {@code motionY = 1.5}, then it acquires the
 * closest non-stealth missile within 1,000 blocks, flies a lead-pursuit intercept and detonates
 * with 15F once within 10 blocks (20F on block impact). It never impacts entities directly.
 * The radar's static entity list is replaced by a level query of {@link MissileEntity} targets;
 * ForgeChunkManager ticket handling is omitted like the other ported missiles.
 */
public class AbmMissileEntity extends Entity {
    public static final double BASE_SPEED = 1.5D;
    public static final int ACTIVATION_TICKS = 40;
    public static final int STRAY_LIFETIME = 600;
    public static final double TARGET_RANGE = 1_000D;
    public static final float INTERCEPT_BLAST = 15F;
    public static final float IMPACT_BLAST = 20F;

    public Entity tracking;
    public double velocity;
    public int activationTimer;

    public AbmMissileEntity(EntityType<? extends AbmMissileEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            Vec3 motion = this.getDeltaMovement();
            if (motion.lengthSqr() > 0.01D && this.tickCount % 2 == 0) {
                this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY(), this.getZ(),
                        -motion.x, -motion.y, -motion.z);
            }
            return;
        }

        // EntityThrowableNT.onUpdate movement first: pos += motion * velocity, block hitscan.
        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion.scale(this.velocity));
        BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            this.setPos(hit.getLocation());
            this.onImpactBlock();
            if (this.isRemoved()) return;
        } else {
            this.setPos(to);
        }

        if (this.velocity < 6D) this.velocity += 0.1D;
        if (this.activationTimer < ACTIVATION_TICKS) {
            this.activationTimer++;
            this.setDeltaMovement(this.getDeltaMovement().x, BASE_SPEED, this.getDeltaMovement().z);
        } else {
            Entity previous = this.tracking;
            if (this.tracking == null || !this.tracking.isAlive()) this.targetMissile();
            if (previous == null && this.tracking != null) {
                /* ExplosionLarge.spawnShock: client particle packet, represented by a smoke puff. */
                for (int i = 0; i < 24; i++) {
                    this.level().addParticle(ParticleTypes.CLOUD, this.getX(), this.getY(), this.getZ(), 0D, 0D, 0D);
                }
            }
            if (this.tracking != null && this.tracking.isAlive()) {
                this.aimAtTarget();
                if (this.isRemoved()) return;
            } else if (this.tickCount > STRAY_LIFETIME) {
                this.discard();
                return;
            }
        }

        if (this.getY() > 2000D && (this.tracking == null || !this.tracking.isAlive())) {
            this.discard();
            return;
        }

        float horizontal = (float) Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setYRot((float) (Math.atan2(this.getDeltaMovement().x, this.getDeltaMovement().z) * 180D / Math.PI));
        this.setXRot((float) (Math.atan2(this.getDeltaMovement().y, horizontal) * 180D / Math.PI) - 90F);
    }

    /** {@code targetMissile}: nearest live non-stealth missile in the same level within 1,000 blocks. */
    public void targetMissile() {
        Entity closest = null;
        double dist = TARGET_RANGE;
        AABB box = this.getBoundingBox().inflate(TARGET_RANGE);
        for (MissileEntity missile : this.level().getEntitiesOfClass(MissileEntity.class, box)) {
            if (!missile.isAlive() || missile.level() != this.level()) continue;
            if (missile.getProfile().stealth()) continue;
            double d = missile.position().distanceTo(this.position());
            if (d < dist) {
                dist = d;
                closest = missile;
            }
        }
        this.tracking = closest;
    }

    /** {@code aimAtTarget}: lead-pursuit toward the target's per-tick motion; 15F blast inside 10 blocks. */
    protected void aimAtTarget() {
        Entity target = this.tracking;
        Vec3 delta = new Vec3(target.getX() - this.getX(), target.getY() - this.getY(), target.getZ() - this.getZ());
        double distance = delta.length();
        double intercept = distance / (BASE_SPEED * Math.max(this.velocity, 1.0E-6D));
        Vec3 predicted = new Vec3(
                target.getX() + (target.getX() - target.xOld) * intercept,
                target.getY() + (target.getY() - target.yOld) * intercept,
                target.getZ() + (target.getZ() - target.zOld) * intercept);
        Vec3 dir = predicted.subtract(this.position());
        if (dir.lengthSqr() > 1.0E-12D) {
            dir = dir.normalize();
            this.setDeltaMovement(dir.x * BASE_SPEED, dir.y * BASE_SPEED, dir.z * BASE_SPEED);
        }
        if (distance < 10D && this.activationTimer >= ACTIVATION_TICKS) {
            this.discard();
            this.level().explode(null, this.getX(), this.getY(), this.getZ(), INTERCEPT_BLAST, true,
                    Level.ExplosionInteraction.TNT);
        }
    }

    private void onImpactBlock() {
        if (this.activationTimer >= ACTIVATION_TICKS) {
            this.discard();
            this.level().explode(null, this.getX(), this.getY(), this.getZ(), IMPACT_BLAST, true,
                    Level.ExplosionInteraction.TNT);
        }
    }

    @Override
    public boolean isPickable() { return false; }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putDouble("veloc", this.velocity);
        tag.putInt("activationTimer", this.activationTimer);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.velocity = tag.getDouble("veloc");
        this.activationTimer = tag.getInt("activationTimer");
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
