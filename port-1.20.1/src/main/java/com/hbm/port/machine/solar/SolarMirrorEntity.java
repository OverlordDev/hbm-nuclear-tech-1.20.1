package com.hbm.port.machine.solar;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntitySolarMirror}.
 *
 * <p>Every server tick the mirror requires its target to be at or above its own Y, requires the
 * sky light at its position minus the current sky darkening to be greater than 11, and requires
 * the block above it to see the sky. It then adds that sun value to the {@code heat} field of the
 * boiler one block below the target. If the target block is not above a solar boiler, nothing is
 * heated. The original points the mirror with the mirror adjustment tool; that tool is outside
 * this slice, so {@link #linkTo(BlockPos)} reproduces its two checks (reach of 100 blocks and the
 * 45-degree minimum elevation) and the raw {@link #setTarget(int, int, int)} stays public for NBT
 * and automation.</p>
 *
 * <p>The client half adds the mirror position to the boiler's {@code primary} render queue when
 * {@code isOn} is set, exactly like the original; the beam renderer is omitted, the queue is kept.
 * NBT uses the original {@code targetX}/{@code targetY}/{@code targetZ} keys; {@code isOn} is
 * recomputed and therefore not saved.</p>
 */
public class SolarMirrorEntity extends BlockEntity {
    /** {@code item.mirror_tool.reach}: the original tool's maximum distance. */
    public static final double MAX_REACH = 100.0D;
    /** The original sun gate: {@code skyLight - skyDarken - 11}. */
    public static final int SUN_THRESHOLD = 11;

    public int tX;
    public int tY;
    public int tZ;
    public boolean isOn;

    private boolean loaded = true;

    public SolarMirrorEntity(BlockPos pos, BlockState state) {
        super(SolarRegistration.SOLAR_MIRROR_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, SolarMirrorEntity mirror) {
        mirror.tick();
    }

    /** {@code TileEntitySolarMirror.updateEntity}. */
    public void tick() {
        if (this.level == null) return;
        this.loaded = true;

        if (this.level.isClientSide) {
            this.clientTick();
            return;
        }

        if (this.tY < this.worldPosition.getY()) {
            this.setOn(false);
            return;
        }

        int sun = this.level.getBrightness(LightLayer.SKY, this.worldPosition) - this.level.getSkyDarken() - SUN_THRESHOLD;

        if (sun <= 0 || !this.level.canSeeSky(this.worldPosition.above())) {
            this.setOn(false);
            return;
        }

        this.setOn(true);
        SolarBoilerEntity boiler = this.findBoiler();
        if (boiler != null) boiler.heat += sun;
    }

    /** Sets {@code isOn} and syncs the change to the client for the render queue. */
    private void setOn(boolean on) {
        boolean changed = this.isOn != on;
        this.isOn = on;
        if (changed && this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Client half of the original update: add this mirror to the target boiler's {@code primary}
     * queue. Public and level-independent so the game tests can exercise it on a server level.
     */
    public void clientTick() {
        if (!this.isOn) return;
        SolarBoilerEntity boiler = this.findBoiler();
        if (boiler != null) boiler.primary.add(this.worldPosition.immutable());
    }

    /** {@code world.getTileEntity(targetX, targetY - 1, targetZ)}. */
    public SolarBoilerEntity findBoiler() {
        if (this.level == null) return null;
        BlockEntity be = this.level.getBlockEntity(new BlockPos(this.tX, this.tY - 1, this.tZ));
        return be instanceof SolarBoilerEntity boiler ? boiler : null;
    }

    /** {@code TileEntitySolarMirror.setTarget}: no validation, exactly like the original setter. */
    public void setTarget(int x, int y, int z) {
        this.tX = x;
        this.tY = y;
        this.tZ = z;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Applies the original mirror tool rules to a boiler core: the stored target is one block above
     * the core, the mirror must be within 100 blocks of it and its horizontal distance must not
     * exceed its vertical distance (at least 45 degrees of elevation). Returns false and leaves the
     * current target untouched when a rule fails.
     */
    public boolean linkTo(BlockPos core) {
        if (this.level == null) return false;
        if (!this.level.getBlockState(core).is(SolarRegistration.MACHINE_SOLAR_BOILER.get())) return false;

        BlockPos target = core.above();
        if (!isWithinReach(this.worldPosition, target) || !isWithinAngle(this.worldPosition, target)) return false;
        this.setTarget(target.getX(), target.getY(), target.getZ());
        return true;
    }

    /** {@code Vec3.createVectorHelper(x - tx, y - ty, z - tz).lengthVector() <= 100}. */
    public static boolean isWithinReach(BlockPos mirror, BlockPos target) {
        double dx = mirror.getX() - target.getX();
        double dy = mirror.getY() - target.getY();
        double dz = mirror.getZ() - target.getZ();
        return Math.sqrt(dx * dx + dy * dy + dz * dz) <= MAX_REACH;
    }

    /** {@code (x - tx)^2 + (z - tz)^2 <= (y - ty)^2}: the mirror must be at least 45 degrees below. */
    public static boolean isWithinAngle(BlockPos mirror, BlockPos target) {
        int dx = mirror.getX() - target.getX();
        int dy = mirror.getY() - target.getY();
        int dz = mirror.getZ() - target.getZ();
        return dx * dx + dz * dz <= dy * dy;
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 25, this.worldPosition.getY() - 25, this.worldPosition.getZ() - 25,
                this.worldPosition.getX() + 25, this.worldPosition.getY() + 25, this.worldPosition.getZ() + 25);
    }

    /// FLUID/POWER: the mirror has no tanks and no energy. ///

    /** {@code TileEntityLoadedBase.isLoaded} equivalent; the mirror does not join a net. */
    public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT AND SYNC ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.tX = tag.getInt("targetX");
        this.tY = tag.getInt("targetY");
        this.tZ = tag.getInt("targetZ");
        this.isOn = tag.getBoolean("isOn");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("targetX", this.tX);
        tag.putInt("targetY", this.tY);
        tag.putInt("targetZ", this.tZ);
    }

    /**
     * The original {@code networkPackNT(200)} message carried the target and {@code isOn}; the
     * target is already part of the saved data, {@code isOn} is added only to the sync tag so it
     * still is not persisted to disk.
     */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = this.saveWithoutMetadata();
        tag.putBoolean("isOn", this.isOn);
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
