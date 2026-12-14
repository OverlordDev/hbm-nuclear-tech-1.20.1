package com.hbm.port.block.crane;

import java.util.List;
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

/**
 * Item movement shared by the crane slice. The 1.7.10 cranes moved stacks with
 * {@code InventoryUtil.tryAddItemToInventory}, {@code CraneInserter.addToInventory} and belts
 * ({@code EntityMovingItem}/{@code EntityMovingPackage}). The port has no conveyor network, so the
 * belt endpoints are replaced by the adjacent {@link Container}; the two inventory algorithms are
 * kept verbatim.
 */
public final class CraneTransfer {
    private CraneTransfer() { }

    /** A block entity that accepts a whole boxer package at once. */
    public interface PackageReceiver {
        void acceptPackage(List<ItemStack> stacks);
    }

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
        int[] slots = slots(container, side);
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

    public static boolean canDeliver(Level level, BlockPos pos, Direction side) {
        BlockEntity blockEntity = level.getBlockEntity(pos.relative(side));
        return blockEntity instanceof Container || blockEntity instanceof PackageReceiver;
    }

    public static void dropAt(Level level, BlockPos pos, @Nullable Direction side, ItemStack stack) {
        if (stack.isEmpty()) return;
        BlockPos target = side == null ? pos : pos.relative(side);
        Containers.dropItemStack(level, target.getX() + 0.5D, target.getY() + 0.5D, target.getZ() + 0.5D, stack.copy());
    }

    /** One side's worth of a boxer package: a real receiver takes it whole, otherwise items are inserted. */
    public static void deliverPackage(Level level, BlockPos pos, Direction side, List<ItemStack> stacks) {
        BlockEntity blockEntity = level.getBlockEntity(pos.relative(side));
        if (blockEntity instanceof PackageReceiver receiver) {
            receiver.acceptPackage(stacks.stream().map(ItemStack::copy).toList());
            return;
        }
        if (blockEntity instanceof Container container) {
            for (ItemStack stack : stacks) {
                ItemStack remainder = insert(container, side.getOpposite(), stack.copy());
                dropAt(level, pos, side, remainder);
            }
            return;
        }
        for (ItemStack stack : stacks) dropAt(level, pos, side, stack);
    }
}
