package com.hbm.port.entity.fx;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntityModFX}: the base of the old particle-cloud entities (chlorine, pink cloud,
 * cloud, agent orange, nuclear fog). Fields and the original full constructor's randomized motion
 * (f = (rand+rand+1)*0.15, normalized then scaled by f*0.4, +0.1 Y) are kept. Subclasses run the
 * original {@code onUpdate} bodies; NBT stores the original {@code age} short plus the port's
 * {@code maxAge} so a saved cloud keeps its lifetime.
 */
public class ModFxEntity extends Entity {
    public int particleTextureIndexX;
    public int particleTextureIndexY;
    public float particleTextureJitterX;
    public float particleTextureJitterY;
    public int particleMaxAge;
    public float particleScale;
    public float particleGravity;
    public float particleRed;
    public float particleGreen;
    public float particleBlue;
    public float particleAlpha;
    float smokeParticleScale;
    public int particleAge;
    public int maxAge;

    public ModFxEntity(EntityType<? extends ModFxEntity> type, Level level) {
        super(type, level);
        this.particleAlpha = 1F;
        this.particleRed = this.particleGreen = this.particleBlue = 1F;
        this.particleTextureJitterX = this.random.nextFloat() * 3F;
        this.particleTextureJitterY = this.random.nextFloat() * 3F;
        this.particleScale = (this.random.nextFloat() * 0.5F + 0.5F) * 2F;
        this.particleAge = 0;
        this.noPhysics = false;
    }

    /** Original {@code EntityModFX(World, x, y, z, mx, my, mz)}. */
    public ModFxEntity(EntityType<? extends ModFxEntity> type, Level level, double x, double y, double z,
            double mx, double my, double mz) {
        this(type, level);
        this.setPos(x, y, z);
        this.xOld = x;
        this.yOld = y;
        this.zOld = z;
        double vx = mx + (this.random.nextDouble() * 2D - 1D) * 0.4D;
        double vy = my + (this.random.nextDouble() * 2D - 1D) * 0.4D;
        double vz = mz + (this.random.nextDouble() * 2D - 1D) * 0.4D;
        float f = (float) (this.random.nextDouble() + this.random.nextDouble() + 1D) * 0.15F;
        float f1 = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (f1 > 1.0E-6F) {
            this.setDeltaMovement(vx / f1 * f * 0.4D, vy / f1 * f * 0.4D + 0.1D, vz / f1 * f * 0.4D);
        }
    }

    protected void initCloudMotion(double mx, double my, double mz, float scaleArg) {
        var motion = this.getDeltaMovement();
        mx = motion.x * 0.1D + mx;
        my = motion.y * 0.1D + my;
        mz = motion.z * 0.1D + mz;
        this.setDeltaMovement(mx, my, mz);
        float shade = (float) (Math.random() * 0.3D);
        this.particleRed = this.particleGreen = this.particleBlue = shade;
        this.particleScale *= 0.75F;
        this.particleScale *= scaleArg;
        this.smokeParticleScale = this.particleScale;
    }

    @Override
    protected void defineSynchedData() { }

    protected void basePositions() {
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
    }

    /** Base {@code EntityModFX.onUpdate}: gravity, move, 0.98 drag and ground friction. */
    @Override
    public void tick() {
        super.tick();
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        var motion = this.getDeltaMovement();
        this.setDeltaMovement(motion.x, motion.y - 0.04D * this.particleGravity, motion.z);
        this.move(MoverType.SELF, this.getDeltaMovement());
        motion = this.getDeltaMovement();
        this.setDeltaMovement(motion.x * 0.9800000190734863D, motion.y * 0.9800000190734863D,
                motion.z * 0.9800000190734863D);
        if (this.onGround()) {
            motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x * 0.699999988079071D, motion.y, motion.z * 0.699999988079071D);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putShort("age", (short) this.particleAge);
        tag.putShort("maxAge", (short) this.maxAge);
        tag.putFloat("particleScale", this.particleScale);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.particleAge = tag.getShort("age");
        if (tag.contains("maxAge")) this.maxAge = tag.getShort("maxAge");
        if (tag.contains("particleScale")) this.particleScale = tag.getFloat("particleScale");
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 25000D * 25000D; }
    @Override public boolean isPickable() { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
