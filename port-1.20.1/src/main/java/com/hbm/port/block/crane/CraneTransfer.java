package com.hbm.port.block.crane;

import com.hbm.port.block.conveyor.EntityMovingItem;
import com.hbm.port.block.conveyor.EntityMovingPackage;
import com.hbm.port.block.conveyor.IConveyorBelt;
import com.hbm.port.block.conveyor.IEnterableBlock;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Item movement shared by the crane slice. The inventory algorithms are the original
 * {@code CraneInserter.addToInventory} and {@code InventoryUtil.tryAddItemToInventory} (the
 * ranged variant), and the belt endpoints spawn real {@link EntityMovingItem} /
 * {@link EntityMovingPackage} entities snapped onto the neighbouring belt, exactly like the
 * original {@code sendItem}/{@code sendOnRoute} helpers - including the extractor's extra
 * {@link IEnterableBlock} hand-off when the belt block itself is enterable.
 */
public final class CraneTransfer {
    private CraneTransfer() { }

    /** {@code ISidedInventory.getAccessibleSlotsFromSide}, but always returning a copy. */
    public static int[] slots(Container container, @Nullable Direction side) {
        if (container instanceof WorldlyContainer sided && side != null) return sided.getSlotsForFace(side);
        int size = container.getContainerSize();
        int[] all = new int[size];
        for (int i = 0; i < size; i++) all[i] = i;
        return all;
    }

    /**
     * The original {@code InventoryUtil.masquerade}: a vanilla furnace is always drained through its
     * output slot 2, no matter which side the crane sits on.
     */
    public static int[] masquerade(Container container, @Nullable Direction side) {
        if (container instanceof AbstractFurnaceBlockEntity) return new int[]{2};
        return slots(container, side);
    }

    /** {@code CraneInserter.addToInventory}: fill matching stacks first, then empty slots. */
    public static ItemStack insert(Container container, @Nullable Direction side, ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        int limit = container.getMaxStackSize();
        int[] slots = masquerade(container, side);
        ItemStack moving = stack.copy();

        for (int index : slots) {
            ItemStack existing = container.getItem(index);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, moving)) continue;
            if (!canPlace(container, index, moving, side)) continue;
            int stackLimit = Math.min(existing.getMaxStackSize(), limit);
            if (existing.getCount() >= stackLimit) continue;
            int amount = Math.min(moving.getCount(), stackLimit - existing.getCount());
            existing.grow(amount);
            moving.shrink(amount);
            container.setChanged();
            if (moving.isEmpty()) return ItemStack.EMPTY;
        }

        for (int index : slots) {
            if (!container.getItem(index).isEmpty()) continue;
            if (!canPlace(container, index, moving, side)) continue;
            int amount = Math.min(moving.getCount(), limit);
            ItemStack placed = moving.copy();
            placed.setCount(amount);
            container.setItem(index, placed);
            moving.shrink(amount);
            container.setChanged();
            if (moving.isEmpty()) return ItemStack.EMPTY;
        }

        return moving;
    }

    /**
     * {@code InventoryUtil.tryAddItemToInventory(inv, start, end, stack)}: fill matching stacks in
     * the range (up to each stack's own maximum, no slot-validity or sided checks), then put the
     * whole remainder into the first empty slot of the range.
     */
    public static ItemStack insertRange(Container container, int start, int endInclusive, ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack moving = stack.copy();

        for (int i = start; i <= endInclusive; i++) {
            ItemStack existing = container.getItem(i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameTags(existing, moving)) continue;
            int transfer = Math.min(moving.getCount(), existing.getMaxStackSize() - existing.getCount());
            if (transfer <= 0) continue;
            existing.grow(transfer);
            moving.shrink(transfer);
            container.setChanged();
            if (moving.isEmpty()) return ItemStack.EMPTY;
        }

        for (int i = start; i <= endInclusive; i++) {
            if (container.getItem(i).isEmpty()) {
                container.setItem(i, moving.copy());
                container.setChanged();
                return ItemStack.EMPTY;
            }
        }

        return moving;
    }

    private static boolean canPlace(Container container, int index, ItemStack stack, @Nullable Direction side) {
        if (!container.canPlaceItem(index, stack)) return false;
        return !(container instanceof WorldlyContainer sided) || side == null
                || sided.canPlaceItemThroughFace(index, stack, side);
    }

    public static boolean canTake(Container container, int index, ItemStack stack, @Nullable Direction side) {
        return !(container instanceof WorldlyContainer sided) || side == null
                || sided.canTakeItemThroughFace(index, stack, side);
    }

    @Nullable
    public static Container containerAt(Level level, BlockPos pos, Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(pos.relative(side));
        return blockEntity instanceof Container container ? container : null;
    }

    /** Vanilla {@code calcRedstoneFromInventory}: the comparator signal of a container's fill. */
    public static int redstoneFromInventory(Container container) {
        float fill = 0.0F;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty()) {
                fill += (float) stack.getCount() / (float) Math.min(container.getMaxStackSize(), stack.getMaxStackSize());
            }
        }
        fill /= (float) container.getContainerSize();
        return (int) (fill * 14.0F) + (fill > 0.0F ? 1 : 0);
    }

    public static void dropAt(Level level, BlockPos pos, @Nullable Direction side, ItemStack stack) {
        if (stack.isEmpty()) return;
        BlockPos target = side == null ? pos : pos.relative(side);
        Containers.dropItemStack(level, target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D, stack.copy());
    }

    /** The {@code IConveyorBelt} on one face of {@code from}, or null when there is none. */
    @Nullable
    public static IConveyorBelt beltAt(Level level, BlockPos from, Direction side) {
        BlockPos target = from.relative(side);
        return level.getBlockState(target).getBlock() instanceof IConveyorBelt belt ? belt : null;
    }

    /**
     * Spawns a moving item on the belt on {@code side} of {@code from}: the original
     * {@code from + 0.5 + side * 0.55} position snapped onto the belt line.
     */
    public static EntityMovingItem spawnItemOnBelt(Level level, BlockPos from, Direction side,
            IConveyorBelt belt, ItemStack stack) {
        BlockPos target = from.relative(side);
        Vec3 pos = Vec3.atCenterOf(from).add(side.getStepX() * 0.55D, side.getStepY() * 0.55D, side.getStepZ() * 0.55D);
        Vec3 snap = belt.getClosestSnappingPosition(level, target, pos);
        EntityMovingItem moving = new EntityMovingItem(level);
        moving.setItemStack(stack.copy());
        moving.setPos(snap.x, snap.y, snap.z);
        level.addFreshEntity(moving);
        return moving;
    }

    /**
     * The extractor's {@code sendItem}: spawn on the belt, then hand the item straight to the
     * belt block when it is also an {@link IEnterableBlock} that accepts it from this side.
     */
    public static EntityMovingItem sendItemOnBelt(Level level, BlockPos from, Direction side,
            IConveyorBelt belt, ItemStack stack) {
        EntityMovingItem moving = spawnItemOnBelt(level, from, side, belt, stack);
        if (belt instanceof IEnterableBlock enterable) {
            BlockPos target = from.relative(side);
            if (enterable.canItemEnter(level, target, side.getOpposite(), moving)) {
                enterable.onItemEnter(level, target, side.getOpposite(), moving);
                moving.discard();
            }
        }
        return moving;
    }

    /** Spawns a moving package on the belt on {@code side} of {@code from}, snapped like {@link #spawnItemOnBelt}. */
    public static EntityMovingPackage spawnPackageOnBelt(Level level, BlockPos from, Direction side,
            IConveyorBelt belt, ItemStack[] stacks) {
        BlockPos target = from.relative(side);
        Vec3 pos = Vec3.atCenterOf(from).add(side.getStepX() * 0.55D, side.getStepY() * 0.55D, side.getStepZ() * 0.55D);
        Vec3 snap = belt.getClosestSnappingPosition(level, target, pos);
        EntityMovingPackage moving = new EntityMovingPackage(level);
        moving.setItemStacks(stacks);
        moving.setPos(snap.x, snap.y, snap.z);
        level.addFreshEntity(moving);
        return moving;
    }

    /** Spawns a moving item snapped onto an arbitrary belt cell (splitter/partitioner self-spawn). */
    public static EntityMovingItem spawnItemAt(Level level, IConveyorBelt belt, BlockPos pos, Vec3 at, ItemStack stack) {
        Vec3 snap = belt.getClosestSnappingPosition(level, pos, at);
        EntityMovingItem moving = new EntityMovingItem(level);
        moving.setItemStack(stack.copy());
        moving.setPos(snap.x, snap.y, snap.z);
        level.addFreshEntity(moving);
        return moving;
    }

    /** Drops a stack beside {@code from} toward {@code side} at the original 0.55 offset. */
    public static void dropTowards(Level level, BlockPos from, Direction side, ItemStack stack) {
        if (stack.isEmpty()) return;
        Vec3 at = Vec3.atCenterOf(from).add(side.getStepX() * 0.55D, side.getStepY() * 0.55D, side.getStepZ() * 0.55D);
        Containers.dropItemStack(level, at.x, at.y, at.z, stack.copy());
    }
}
