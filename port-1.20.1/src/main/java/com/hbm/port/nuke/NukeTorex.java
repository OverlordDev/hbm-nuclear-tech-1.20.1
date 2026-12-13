package com.hbm.port.nuke;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Minimal server-side remainder of {@code com.hbm.entity.effect.EntityNukeTorex}, the "Toroidial
 * Convection Simulation Explosion" mushroom cloud.
 *
 * <p>The full original is a client-side particle simulation: thousands of {@code Cloudlet}s, the
 * shock/ring/condensation shells, the lightning flash, the custom nuclear explosion sound and a
 * 1,000 block tracking range. This slice deliberately ports none of the particle or render code.
 * What is kept is the data the original entity carried on the server and that any server-side
 * consumer could observe: the scale (the original {@code squirt(scale * 0.01) * 1.5} clamped to
 * 0.5..5 and applied to the core height, convection height, torus width and roller size) and the
 * lifetime {@code 45 * 20 * scale} ticks before the entity removes itself. The scale is synced so a
 * future renderer can read it, and the entity saves its scale across a reload.</p>
 *
 * <p>Documented deviation: no visuals, no sound, no shock wave entities.</p>
 */
public class NukeTorex extends Entity {
    private static final EntityDataAccessor<Float> DATA_SCALE =
            SynchedEntityData.defineId(NukeTorex.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_TYPE =
            SynchedEntityData.defineId(NukeTorex.class, EntityDataSerializers.INT);
    /** {@code EntityNukeTorex.TorexType}: {@code statFacBale} passes 1. */
    public static final int TYPE_STANDARD = 0;
    public static final int TYPE_BALE = 1;
    /** The original {@code coreHeight}/{@code convectionHeight}/{@code torusWidth}/{@code rollerSize} start value. */
    public static final double BASE_SIZE = 3D;

    public NukeTorex(EntityType<? extends NukeTorex> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    /** {@code EntityNukeTorex.setScale}: same 0.5..5 clamp and same derived size fields. */
    public NukeTorex setScale(float scale) {
        if (!this.level().isClientSide) this.entityData.set(DATA_SCALE, scale);
        return this;
    }

    public float getScale() {
        return this.entityData.get(DATA_SCALE);
    }

    /** {@code EntityNukeTorex.setType}. */
    public NukeTorex setType(int type) {
        this.entityData.set(DATA_TYPE, type);
        return this;
    }

    public int getTorexType() { return this.entityData.get(DATA_TYPE); }

    /** {@code EntityNukeTorex.getMaxAge}: {@code (int)(45 * 20 * scale)}. */
    public int getMaxAge() {
        return (int) (45 * 20 * this.getScale());
    }

    public double coreHeight() { return BASE_SIZE / 1.5D * this.getScale(); }
    public double convectionHeight() { return BASE_SIZE / 1.5D * this.getScale(); }
    public double torusWidth() { return BASE_SIZE / 1.5D * this.getScale(); }
    public double rollerSize() { return BASE_SIZE / 1.5D * this.getScale(); }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.tickCount > this.getMaxAge()) this.discard();
    }

    /** {@code EntityNukeTorex.statFacStandard}: spawns the cloud with the original scale formula. */
    public static NukeTorex statFacStandard(Level level, double x, double y, double z, float scale) {
        return statFac(level, x, y, z, scale, TYPE_STANDARD);
    }

    /** {@code EntityNukeTorex.statFacBale}: the balefire variant of the same cloud. */
    public static NukeTorex statFacBale(Level level, double x, double y, double z, float scale) {
        return statFac(level, x, y, z, scale, TYPE_BALE);
    }

    /** {@code EntityNukeTorex.statFac(world, x, y, z, scale, type)}. */
    public static NukeTorex statFac(Level level, double x, double y, double z, float scale, int type) {
        NukeTorex torex = new NukeTorex(NukeRegistration.TOREX.get(), level);
        torex.setScale((float) Mth.clamp(squirt(scale * 0.01D) * 1.5D, 0.5D, 5D));
        torex.setType(type);
        torex.setPos(x, y, z);
        level.addFreshEntity(torex);
        return torex;
    }

    /** {@code BobMathUtil.squirt}: the original smooth ramp used for the cloud scale. */
    public static double squirt(double x) {
        return Math.sqrt(x + 1D / ((x + 2D) * (x + 2D))) - 1D / (x + 2D);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_SCALE, 1F);
        this.entityData.define(DATA_TYPE, TYPE_STANDARD);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("scale", this.getScale());
        tag.putInt("torexType", this.getTorexType());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.setScale(tag.contains("scale") ? tag.getFloat("scale") : 1F);
        this.setType(tag.contains("torexType") ? tag.getInt("torexType") : TYPE_STANDARD);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
}
