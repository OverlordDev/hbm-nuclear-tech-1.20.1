package com.hbm.port.block.bomb.nuke;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntityFallingNuke}, spawned by the custom nuke when a {@code custom_fall} rod is
 * present in its grid.
 *
 * <p>The original was an {@code EntityThrowable} that overrode the tick: position moves by the
 * motion vector, horizontal drag 0.99, gravity 0.05 with a terminal velocity of -1, and once the
 * block at its position is not air it calls {@code NukeCustom.explodeCustom} with the seven stored
 * levels. All of that is kept; the fields are saved under the original NBT keys. The original render
 * entity data watcher (block metadata for the falling model) is kept as {@link #facing} so the
 * placement orientation survives, but no renderer is registered - documented in
 * {@code merge/bombs2/NOTES.md}.</p>
 */
public class NukeFallingBomb extends Entity {
    private static final EntityDataAccessor<Integer> DATA_FACING =
            SynchedEntityData.defineId(NukeFallingBomb.class, EntityDataSerializers.INT);
    private float tnt;
    private float nuke;
    private float hydro;
    private float amat;
    private float dirty;
    private float schrab;
    private float euph;
    /** Original data watcher 20: the block metadata saved by {@code NukeCustom.explode}. */
    private int facing;

    public NukeFallingBomb(EntityType<? extends NukeFallingBomb> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    public NukeFallingBomb(Level level, NukeCustomNuke.Levels levels) {
        this(NukeBomb2Registration.FALLING_BOMB.get(), level);
        this.apply(levels);
        // EntityFallingNuke(World, floats): rotationYaw = rotationPitch = 90 (client + server).
        this.setYRot(90F);
        this.setXRot(90F);
        this.yRotO = 90F;
        this.xRotO = 90F;
    }

    public void apply(NukeCustomNuke.Levels levels) {
        this.tnt = levels.tnt();
        this.nuke = levels.nuke();
        this.hydro = levels.hydro();
        this.amat = levels.amat();
        this.dirty = levels.dirty();
        this.schrab = levels.schrab();
        this.euph = levels.euph();
    }

    public NukeCustomNuke.Levels levels() {
        return new NukeCustomNuke.Levels(this.tnt, this.nuke, this.hydro, this.amat, this.dirty,
                this.schrab, this.euph);
    }

    public void setFacing(int facing) {
        this.facing = facing;
        this.entityData.set(DATA_FACING, facing);
    }

    /** Original data watcher 20: synced to the client for {@code RenderFallingNuke}. */
    public int getFacing() { return this.entityData.get(DATA_FACING); }

    /** {@code EntityFallingNuke.rotation()}: pitch drops 2 degrees per tick to -75. */
    public void rotation() {
        this.xRotO = this.getXRot();
        if (this.getXRot() > -75F) this.setXRot(this.getXRot() - 2F);
    }

    @Override
    public void tick() {
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        this.setPos(this.getX() + this.getDeltaMovement().x, this.getY() + this.getDeltaMovement().y,
                this.getZ() + this.getDeltaMovement().z);

        this.setDeltaMovement(this.getDeltaMovement().x * 0.99D,
                Math.max(this.getDeltaMovement().y - 0.05D, -1D),
                this.getDeltaMovement().z * 0.99D);

        this.rotation();

        if (!this.level().isClientSide) {
            BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
            if (!this.level().getBlockState(pos).isAir()) {
                NukeBomb2Effects.custom(this.level(), this.getX(), this.getY(), this.getZ(),
                        this.levels());
                this.discard();
            }
        }
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_FACING, 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("tnt", this.tnt);
        tag.putFloat("nuke", this.nuke);
        tag.putFloat("hydro", this.hydro);
        tag.putFloat("amat", this.amat);
        tag.putFloat("dirty", this.dirty);
        tag.putFloat("schrab", this.schrab);
        tag.putFloat("euph", this.euph);
        tag.putInt("facing", this.facing);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.tnt = tag.getFloat("tnt");
        this.nuke = tag.getFloat("nuke");
        this.hydro = tag.getFloat("hydro");
        this.amat = tag.getFloat("amat");
        this.dirty = tag.getFloat("dirty");
        this.schrab = tag.getFloat("schrab");
        this.euph = tag.getFloat("euph");
        this.setFacing(tag.getInt("facing"));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }
}
