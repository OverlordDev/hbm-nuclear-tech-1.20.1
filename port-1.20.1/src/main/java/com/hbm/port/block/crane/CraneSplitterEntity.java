package com.hbm.port.block.crane;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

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

    @Override public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        Direction inputSide = getInputSide();
        Container source = CraneTransfer.containerAt(this.level, this.worldPosition, inputSide.getOpposite());
        if (source == null) return;

        for (int index : CraneTransfer.slots(source, inputSide)) {
            ItemStack stack = source.getItem(index);
            if (stack.isEmpty() || !CraneTransfer.canTake(source, index, stack, inputSide)) continue;
            ItemStack input = stack.copy();
            source.removeItem(index, input.getCount());
            ItemStack[] splits = splitStack(input);
            deliver(splits[0], leftSide());
            deliver(splits[1], rightSide());
            break;
        }
    }

    public Direction leftSide() {
        Direction facing = getInputSide();
        return facing.getAxis().isHorizontal() ? facing.getCounterClockWise() : Direction.WEST;
    }

    public Direction rightSide() {
        Direction facing = getInputSide();
        return facing.getAxis().isHorizontal() ? facing.getClockWise() : Direction.EAST;
    }

    private void deliver(ItemStack stack, Direction side) {
        if (stack.isEmpty()) return;
        CraneTransfer.deliverPackage(this.level, this.worldPosition, side, java.util.List.of(stack.copy()));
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
