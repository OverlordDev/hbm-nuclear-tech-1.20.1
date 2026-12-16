package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityCraneConsole}.
 *
 * <p>The crane model, its keybinds and its TESR are not ported. The console keeps the original
 * link/span/height fields, the 0.05 position step, the 0.04 loading progress, the target column
 * lookup and the {@link IRbmkLoadable} load/unload handshake. Movement and the load command are
 * driven from the console GUI (and the public {@link #move}/{@link #requestLoad} methods) instead
 * of the 1.7.10 crane keybinds.</p>
 *
 * <p>Stage-1 columns are single blocks, so the target lookup drops the original
 * {@code findCore} step: the column core sits at {@code centerY - columnHeight - 1} directly.
 * {@code height} stays the original 7-block girder clearance and the spans still scan air at
 * {@code centerY + 6}.</p>
 */
public class RbmkCraneConsoleEntity extends RbmkPanelEntity {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    public static final double SPEED = 0.05D;

    public int centerX;
    public int centerY;
    public int centerZ;
    public int spanF;
    public int spanB;
    public int spanL;
    public int spanR;
    public int height;

    public boolean setUpCrane;
    public int craneRotationOffset;

    public double lastTiltFront;
    public double lastTiltLeft;
    public double tiltFront;
    public double tiltLeft;
    public double lastPosFront;
    public double lastPosLeft;
    public double posFront;
    public double posLeft;
    public double syncFront;
    public double syncLeft;

    private boolean goesDown;
    public double lastProgress = 1D;
    public double progress = 1D;
    public double syncProgress = 1D;

    private ItemStack loadedItem = ItemStack.EMPTY;
    public boolean hasLoaded;
    public double loadedHeat;
    public double loadedEnrichment;

    public RbmkCraneConsoleEntity(BlockPos pos, BlockState state) {
        super(RbmkPanelRegistration.RBMK_CRANE_CONSOLE_ENTITY.get(), pos, state, RbmkPanelKind.CRANE);
    }

    @Override
    public void periodicTick() {
        if (this.level == null || this.level.isClientSide) return;
        this.lastTiltFront = this.tiltFront;
        this.lastTiltLeft = this.tiltLeft;
        this.lastPosFront = this.posFront;
        this.lastPosLeft = this.posLeft;
        this.lastProgress = this.progress;

        RbmkColumnEntity above = this.getColumnAtPos();
        if (above != null) above.craneIndicator = 10;

        if (this.goesDown) {
            if (this.progress > 0D) {
                this.progress -= 0.04D;
            } else {
                this.progress = 0D;
                this.goesDown = false;
                if (above instanceof IRbmkLoadable loadable && this.canTargetInteract(loadable)) {
                    if (!this.loadedItem.isEmpty()) {
                        loadable.load(this.loadedItem);
                        this.loadedItem = ItemStack.EMPTY;
                    } else {
                        this.loadedItem = loadable.provideNext();
                        loadable.unload();
                    }
                    this.setChanged();
                }
            }
        } else if (this.progress != 1D) {
            this.progress += 0.04D;
            if (this.progress > 1D) this.progress = 1D;
        }

        this.posFront = Math.max(-this.spanB, Math.min(this.spanF, this.posFront));
        this.posLeft = Math.max(-this.spanR, Math.min(this.spanL, this.posLeft));

        if (!this.loadedItem.isEmpty() && this.loadedItem.getItem() instanceof RbmkFuelRodItem) {
            this.loadedHeat = RbmkFuelRodItem.getHullHeat(this.loadedItem);
            this.loadedEnrichment = RbmkFuelRodItem.getEnrichment(this.loadedItem);
        } else {
            this.loadedHeat = 0D;
            this.loadedEnrichment = 0D;
        }
        this.hasLoaded = !this.loadedItem.isEmpty();
    }

    public boolean hasItemLoaded() {
        return !this.loadedItem.isEmpty();
    }

    public boolean isCraneLoading() {
        return this.progress != 1D;
    }

    public boolean isAboveValidTarget() {
        return this.getLoadableAtPos() != null;
    }

    public boolean canTargetInteract(IRbmkLoadable column) {
        if (column == null) return false;
        if (this.hasItemLoaded()) return column.canLoad(this.loadedItem);
        return column.canUnload();
    }

    /** Original {@code getColumnAtPos}, adapted to the single-block stage-1 column. */
    public RbmkColumnEntity getColumnAtPos() {
        if (this.level == null || !this.setUpCrane) return null;
        Direction dir = this.facing();
        Direction left = dir.getCounterClockWise();
        int x = (int) Math.floor(this.centerX - dir.getStepX() * this.posFront - left.getStepX() * this.posLeft + 0.5D);
        int y = this.centerY - RBMKDials.getColumnHeight(this.level) - 1;
        int z = (int) Math.floor(this.centerZ - dir.getStepZ() * this.posFront - left.getStepZ() * this.posLeft + 0.5D);
        BlockPos pos = new BlockPos(x, y, z);
        if (!this.level.isLoaded(pos)) return null;
        return this.level.getBlockEntity(pos) instanceof RbmkColumnEntity column ? column : null;
    }

    public IRbmkLoadable getLoadableAtPos() {
        return this.getColumnAtPos() instanceof IRbmkLoadable loadable ? loadable : null;
    }

    private Direction facing() {
        return this.getBlockState().getValue(RbmkPanelBlock.FACING);
    }

    /** Original {@code setTarget}: centre is the linked column plus the column height plus one. */
    public void setTarget(int x, int y, int z) {
        this.centerX = x;
        this.centerY = y + RBMKDials.getColumnHeight(this.level) + 1;
        this.centerZ = z;

        int girderY = this.centerY + 6;
        Direction dir = this.facing().getOpposite();
        this.spanF = this.findRoomExtent(x, girderY, z, dir, 16);
        dir = dir.getClockWise();
        this.spanR = this.findRoomExtent(x, girderY, z, dir, 16);
        dir = dir.getClockWise();
        this.spanB = this.findRoomExtent(x, girderY, z, dir, 16);
        dir = dir.getClockWise();
        this.spanL = this.findRoomExtent(x, girderY, z, dir, 16);

        this.height = 7;
        this.setUpCrane = true;
        this.setChanged();
    }

    private int findRoomExtent(int x, int y, int z, Direction dir, int max) {
        for (int i = 1; i < max; i++) {
            if (!this.level.isEmptyBlock(new BlockPos(x + dir.getStepX() * i, y, z + dir.getStepZ() * i))) return i - 1;
        }
        return max;
    }

    public void cycleCraneRotation() {
        this.craneRotationOffset = (this.craneRotationOffset + 90) % 360;
        this.setChanged();
    }

    /** GUI button replacement for the original crane keybinds: 0 up, 1 down, 2 left, 3 right. */
    public void move(int direction) {
        if (!this.setUpCrane || this.isCraneLoading()) return;
        switch (direction) {
            case 0 -> {
                this.tiltFront = 30D;
                this.posFront += SPEED;
            }
            case 1 -> {
                this.tiltFront = -30D;
                this.posFront -= SPEED;
            }
            case 2 -> {
                this.tiltLeft = 30D;
                this.posLeft += SPEED;
            }
            case 3 -> {
                this.tiltLeft = -30D;
                this.posLeft -= SPEED;
            }
            default -> { }
        }
        this.posFront = Math.max(-this.spanB, Math.min(this.spanF, this.posFront));
        this.posLeft = Math.max(-this.spanR, Math.min(this.spanL, this.posLeft));
        this.setChanged();
    }

    public void requestLoad() {
        if (this.setUpCrane) this.goesDown = true;
    }

    @Override
    public boolean handleButton(Player player, int id) {
        if (id >= 0 && id <= 3) {
            this.move(id);
            return true;
        }
        if (id == 4) {
            this.requestLoad();
            return true;
        }
        if (id == 5) {
            this.cycleCraneRotation();
            return true;
        }
        return false;
    }

    @Override
    public void onPlaced() {
        this.setTarget(this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ());
    }

    @Override
    public void rotatePanel() {
        this.cycleCraneRotation();
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("crane", this.setUpCrane);
        tag.putInt("craneRotationOffset", this.craneRotationOffset);
        tag.putInt("centerX", this.centerX);
        tag.putInt("centerY", this.centerY);
        tag.putInt("centerZ", this.centerZ);
        tag.putInt("spanF", this.spanF);
        tag.putInt("spanB", this.spanB);
        tag.putInt("spanL", this.spanL);
        tag.putInt("spanR", this.spanR);
        tag.putInt("height", this.height);
        tag.putDouble("posFront", this.posFront);
        tag.putDouble("posLeft", this.posLeft);
        if (!this.loadedItem.isEmpty()) tag.put("held", this.loadedItem.save(new CompoundTag()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.setUpCrane = tag.getBoolean("crane");
        this.craneRotationOffset = tag.getInt("craneRotationOffset");
        this.centerX = tag.getInt("centerX");
        this.centerY = tag.getInt("centerY");
        this.centerZ = tag.getInt("centerZ");
        this.spanF = tag.getInt("spanF");
        this.spanB = tag.getInt("spanB");
        this.spanL = tag.getInt("spanL");
        this.spanR = tag.getInt("spanR");
        this.height = tag.getInt("height");
        this.posFront = tag.getDouble("posFront");
        this.posLeft = tag.getDouble("posLeft");
        this.loadedItem = tag.contains("held") ? ItemStack.of(tag.getCompound("held")) : ItemStack.EMPTY;
    }

    @Override
    public void receiveControl(Player player, CompoundTag data) {
        if (data.contains("crane")) this.handleButton(player, data.getInt("crane"));
    }

    @Override
    public CompoundTag clientTag() {
        CompoundTag tag = this.saveWithoutMetadata();
        tag.putDouble("syncProgress", this.progress);
        tag.putDouble("syncLoadedHeat", this.loadedHeat);
        tag.putDouble("syncLoadedEnrichment", this.loadedEnrichment);
        return tag;
    }

    @Override
    public void applyClientTag(CompoundTag tag) {
        this.load(tag);
        if (tag.contains("syncProgress")) this.progress = tag.getDouble("syncProgress");
        this.loadedHeat = tag.getDouble("syncLoadedHeat");
        this.loadedEnrichment = tag.getDouble("syncLoadedEnrichment");
    }
}
