package com.hbm.port.block.crane;

import com.hbm.port.block.conveyor.EntityMovingItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.tileentity.network.TileEntityCraneSplitter}.
 *
 * <p>{@link #splitStack} is the original loop verbatim: {@code remaining} starts at the active
 * side's ratio, the stack is drawn down in ratio-sized chunks and the preferred side flips every
 * time the counter is exhausted. The ratios default to 1:1 and clamp to 1..16.</p>
 */
public class CraneSplitterEntity extends CraneBlockEntity {
    public static final int MIN_RATIO = 1;
    public static final int MAX_RATIO = 16;

    /* false: left output is preferred, true: right output is preferred */
    private boolean position;
    private byte remaining; // count until position swaps

    public byte leftRatio = 1;
    public byte rightRatio = 1;

    public CraneSplitterEntity(BlockPos pos, BlockState state) {
        super(CraneRegistration.CRANE_SPLITTER_ENTITY.get(), pos, state, 0);
    }

    public boolean prefersRight() { return this.position; }
    public byte remaining() { return this.remaining; }
    public void setState(boolean position, byte remaining) { this.position = position; this.remaining = remaining; }

    /** Splits one stack according to the current ratio and internal state. */
    public ItemStack[] splitStack(ItemStack stack) {
        int left = 0;
        int right = 0;
        int count = stack.getCount();

        if (this.remaining <= 0) this.remaining = this.position ? this.rightRatio : this.leftRatio;

        while (count > 0) {
            int toExtract = Math.min(this.remaining, count);
            this.remaining -= toExtract;
            count -= toExtract;
            if (this.position) right += toExtract; else left += toExtract;
            if (this.remaining <= 0) {
                this.position = !this.position;
                this.remaining = this.position ? this.rightRatio : this.leftRatio;
            }
        }

        ItemStack leftStack = stack.copy();
        ItemStack rightStack = stack.copy();
        leftStack.setCount(left);
        rightStack.setCount(right);
        setChanged();
        return new ItemStack[]{leftStack, rightStack};
    }

    /**
     * {@code CraneSplitter.onItemEnter} for the collapsed one-block port: the left split is
     * re-spawned on this block (the original core cell) and the right split on the counter-
     * clockwise neighbour (the original dummy cell, {@code getRotation(DOWN)}), both snapped
     * with the splitter belt formula. The original tile entity has no inventory tick.
     */
    public void enterFromBelt(ItemStack stack) {
        if (this.level == null || stack.isEmpty()) return;
        if (!(getBlockState().getBlock() instanceof CraneSplitterBlock splitter)) return;
        ItemStack[] splits = splitStack(stack.copy());
        if (!splits[0].isEmpty()) {
            CraneTransfer.spawnItemAt(this.level, splitter, this.worldPosition,
                    Vec3.atCenterOf(this.worldPosition), splits[0]);
        }
        if (!splits[1].isEmpty()) {
            BlockPos dummyPos = this.worldPosition.relative(leftSide());
            // The dummy cell is a foreign block in this collapsed port, so its snap point is the
            // splitter formula evaluated at the core cell and translated by the dummy offset.
            Vec3 snap = splitter.getClosestSnappingPosition(this.level, this.worldPosition,
                    Vec3.atCenterOf(this.worldPosition));
            Vec3 dummySnap = snap.add(dummyPos.getX() - this.worldPosition.getX(), 0.0D,
                    dummyPos.getZ() - this.worldPosition.getZ());
            EntityMovingItem moving =
                    new EntityMovingItem(this.level);
            moving.setItemStack(splits[1].copy());
            moving.setPos(dummySnap.x, dummySnap.y, dummySnap.z);
            this.level.addFreshEntity(moving);
        }
        setChanged();
    }

    public Direction leftSide() {
        Direction facing = getInputSide();
        return facing.getAxis().isHorizontal() ? facing.getCounterClockWise() : Direction.WEST;
    }

    public Direction rightSide() {
        Direction facing = getInputSide();
        return facing.getAxis().isHorizontal() ? facing.getClockWise() : Direction.EAST;
    }

    /** Original {@code onScrew} by cell: the core cell edits the left ratio, the dummy the right. */
    public boolean adjustRatioCell(Level level, Player player, com.hbm.port.material.tool.special.SpecialToolType tool, boolean rightCell) {
        if (tool != com.hbm.port.material.tool.special.SpecialToolType.SCREWDRIVER) return false;
        if (level.isClientSide) return true;
        int adjust = player.isShiftKeyDown() ? -1 : 1;
        if (rightCell) {
            this.rightRatio = (byte) Mth.clamp(this.rightRatio + adjust, MIN_RATIO, MAX_RATIO);
        } else {
            this.leftRatio = (byte) Mth.clamp(this.leftRatio + adjust, MIN_RATIO, MAX_RATIO);
        }
        setChanged();
        return true;
    }

    /** The original {@code onScrew}: core (front) edits the left ratio, the dummy (back) the right. */
    public boolean adjustRatio(Level level, Player player, Direction side, com.hbm.port.material.tool.special.SpecialToolType tool) {
        if (tool != com.hbm.port.material.tool.special.SpecialToolType.SCREWDRIVER) return false;
        if (level.isClientSide) return true;
        int adjust = player.isShiftKeyDown() ? -1 : 1;
        if (side == getInputSide() || side == leftSide()) {
            this.leftRatio = (byte) Mth.clamp(this.leftRatio + adjust, MIN_RATIO, MAX_RATIO);
        } else if (side == getInputSide().getOpposite() || side == rightSide()) {
            this.rightRatio = (byte) Mth.clamp(this.rightRatio + adjust, MIN_RATIO, MAX_RATIO);
        }
        setChanged();
        return true;
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    @Override public int[] getSlotsForFace(Direction side) { return new int[0]; }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override public void dropOnBreak() { }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.position = tag.getBoolean("pos");
        this.remaining = tag.getByte("count");
        // Make sure existing conveyors are initialised with ratios
        this.leftRatio = (byte) Math.max(tag.getByte("left"), 1);
        this.rightRatio = (byte) Math.max(tag.getByte("right"), 1);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("pos", this.position);
        tag.putByte("count", this.remaining);
        tag.putByte("left", this.leftRatio);
        tag.putByte("right", this.rightRatio);
    }
}
