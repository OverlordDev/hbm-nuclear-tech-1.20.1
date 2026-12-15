package com.hbm.port.block.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Slice-local test block for the {@link IEnterableBlock} hand-off.
 *
 * <p>The original consumer of the interface is {@code CraneInserter}: it accepts an item entering
 * from its facing side and inserts it into the container behind it. The crane blocks belong to a
 * different slice, so this block stands in with the same acceptance rule and the original
 * {@code CraneInserter.addToInventory} algorithm, which lets the conveyor insertion path be tested
 * end to end. It has no item form and no loot table.</p>
 */
public class ConveyorTestEnterableBlock extends Block implements IEnterableBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public ConveyorTestEnterableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** {@code CraneInserter.canItemEnter}: the entry side has to be the block's orientation. */
    @Override
    public boolean canItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        return dir == level.getBlockState(pos).getValue(FACING);
    }

    /** {@code CraneInserter.onItemEnter} without the filter slots: insert behind, drop the rest. */
    @Override
    public void onItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        if (entity == null || entity.getItemStack().isEmpty()) return;

        ItemStack toAdd = entity.getItemStack().copy();
        BlockPos target = pos.relative(level.getBlockState(pos).getValue(FACING).getOpposite());

        if (level.getBlockEntity(target) instanceof Container container) {
            toAdd = insert(container, toAdd);
        }
        if (!toAdd.isEmpty()) Block.popResource(level, pos, toAdd);
    }

    /** {@code CraneInserter.canPackageEnter}: packages are accepted from every side. */
    @Override
    public boolean canPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) {
        return true;
    }

    /** {@code CraneInserter.onPackageEnter} without the buffer slots: every stack behind, remainder dropped. */
    @Override
    public void onPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) {
        if (entity == null) return;

        BlockPos target = pos.relative(level.getBlockState(pos).getValue(FACING).getOpposite());
        for (ItemStack stack : entity.getItemStacks()) {
            if (stack.isEmpty()) continue;
            ItemStack remainder = stack.copy();
            if (level.getBlockEntity(target) instanceof Container container) {
                remainder = insert(container, remainder);
            }
            if (!remainder.isEmpty()) Block.popResource(level, pos, remainder);
        }
    }

    /** {@code CraneInserter.addToInventory}, the unsided two pass variant. */
    public static ItemStack insert(Container inventory, ItemStack toAdd) {
        int limit = inventory.getMaxStackSize();

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty() || !ItemStack.isSameItemSameTags(stack, toAdd)) continue;

            int stackLimit = Math.min(stack.getMaxStackSize(), limit);
            if (stack.getCount() >= stackLimit || !inventory.canPlaceItem(i, toAdd)) continue;

            int amount = Math.min(toAdd.getCount(), stackLimit - stack.getCount());
            stack.grow(amount);
            toAdd.shrink(amount);
            inventory.setChanged();

            if (toAdd.isEmpty()) return ItemStack.EMPTY;
        }

        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() || !inventory.canPlaceItem(i, toAdd)) continue;

            int amount = Math.min(toAdd.getCount(), limit);
            ItemStack newStack = toAdd.copy();
            newStack.setCount(amount);
            inventory.setItem(i, newStack);
            toAdd.shrink(amount);
            inventory.setChanged();

            if (toAdd.isEmpty()) return ItemStack.EMPTY;
        }

        return toAdd;
    }
}
