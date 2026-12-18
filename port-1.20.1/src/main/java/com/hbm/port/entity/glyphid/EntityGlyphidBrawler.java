package com.hbm.port.entity.glyphid;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.EntityGlyphidBrawler}, tier 2 melee.
 *
 * <p>Values: hitbox 2 x 1.125, scale 1.25, 35 health, speed 1.0, 10 attack damage,
 * {@code isArmorBroken = (amount * 0.25)^2}, falls of 10 damage or less are ignored, and the body
 * leap: every 80 + rand(30) ticks the brawler turns itself into a projectile aimed with the
 * original {@code v0 = 1.5}, {@code g = 0.01}, 60 tick prediction, {@code len < 3} guard and the
 * {@code rotateAroundZ(-pitch / 3.5)} muzzle adjustment.</p>
 *
 * <p>The original never assigns {@code lastTarget} in this class, so the velocity prediction is
 * always zeroed; that is kept as-is. Its {@code setThrowableHeading} (motion plus the original yaw
 * and pitch) is reproduced verbatim.</p>
 */
public class EntityGlyphidBrawler extends EntityGlyphid {
    public int timer = 0;
    protected Entity lastTarget;
    protected double lastX;
    protected double lastY;
    protected double lastZ;

    public EntityGlyphidBrawler(EntityType<? extends EntityGlyphidBrawler> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GlyphidStats.getBrawler().health)
                .add(Attributes.MOVEMENT_SPEED, GlyphidStats.getBrawler().movementSpeed())
                .add(Attributes.ATTACK_DAMAGE, GlyphidStats.getBrawler().damage);
    }

    @Override
    public double getGlyphidScale() {
        return 1.25D;
    }

    @Override
    public GlyphidStats.StatBundle getStats() {
        return GlyphidStats.getBrawler();
    }

    @Override
    public boolean isArmorBroken(float amount) {
        return this.random.nextInt(100) <= Math.min(Math.pow(amount * 0.25, 2), 100);
    }

    @Override
    public void tick() {
        super.tick();
        Entity target = getTarget();
        if (target != null && isAlive()) {
            this.lastX = target.getX();
            this.lastY = target.getY();
            this.lastZ = target.getZ();
            if (--this.timer <= 0) {
                leap();
                this.timer = 80 + this.random.nextInt(30);
            }
        }
    }

    /** Mainly composed of repurposed bombardier code. */
    public void leap() {
        Entity target = getTarget();
        if (this.level().isClientSide || !(target instanceof LivingEntity) || distanceTo(target) >= 20F) return;

        double velX = target.getX() - this.lastX;
        double velY = target.getY() - this.lastY;
        double velZ = target.getZ() - this.lastZ;
        if (this.lastTarget != target) velX = velY = velZ = 0D;

        int prediction = 60;
        Vec3 delta = new Vec3(target.getX() - getX() + velX * prediction,
                (target.getY() + target.getBbHeight() / 2) - (getY() + 1) + velY * prediction,
                target.getZ() - getZ() + velZ * prediction);
        double len = delta.length();
        if (len < 3) return;

        double targetYaw = -Math.atan2(delta.x, delta.z);
        double x = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        double y = delta.y;
        double v0 = 1.5D;
        double v02 = v0 * v0;
        double g = 0.01D;
        double targetPitch = Math.atan((v02 + Math.sqrt(v02 * v02 - g * (g * x * x + 2 * y * v02))) / (g * x));
        Vec3 fireVec = null;
        if (!Double.isNaN(targetPitch)) {
            fireVec = new Vec3(v0, 0D, 0D)
                    .zRot((float) (-targetPitch / 3.5D))
                    .yRot((float) -(targetYaw + Math.PI * 0.5D));
        }
        if (fireVec != null) {
            setThrowableHeading(fireVec.x, fireVec.y, fireVec.z, (float) v0, this.random.nextFloat());
        }
    }

    /** The brawler is now a projectile: {@code EntityThrowableNT.setThrowableHeading}. */
    public void setThrowableHeading(double motionX, double motionY, double motionZ, float velocity, float inaccuracy) {
        float throwLen = Mth.sqrt((float) (motionX * motionX + motionY * motionY + motionZ * motionZ));
        motionX /= throwLen;
        motionY /= throwLen;
        motionZ /= throwLen;
        motionX += this.random.nextGaussian() * 0.0075D * inaccuracy;
        motionY += this.random.nextGaussian() * 0.0075D * inaccuracy;
        motionZ += this.random.nextGaussian() * 0.0075D * inaccuracy;
        motionX *= velocity;
        motionY *= velocity;
        motionZ *= velocity;
        this.setDeltaMovement(motionX, motionY, motionZ);
        float hyp = Mth.sqrt((float) (motionX * motionX + motionZ * motionZ));
        this.setYRot((float) (Math.atan2(motionX, motionZ) * 180.0D / Math.PI));
        this.setXRot((float) (Math.atan2(motionY, hyp) * 180.0D / Math.PI));
        this.yRotO = getYRot();
        this.xRotO = getXRot();
    }

    /** Short leaps ignore fall damage; big drops still hurt. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_FALL) && amount <= 10F) return false;
        return super.hurt(source, amount);
    }
}
