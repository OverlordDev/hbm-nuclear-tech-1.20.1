package com.hbm.port.block.crane;

import com.hbm.port.machine.oreproc.CrystallizerRecipe;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code CranePartitioner.TileEntityCranePartitioner}: two 45-slot queues.
 *
 * <p>Slots 0..44 hold crystallizer inputs and are drained in ascending stack size (the original
 * {@code stackSizeComparator}), each stack leaving in batches of
 * {@code CrystallizerRecipes.getAmount(stack)} until less than one batch remains. Slots 45..89 are
 * the declog queue and are only extractable through the sided inventory. Invalid stacks in the
 * first queue are ejected as one full stack, exactly the original {@code amount == 0} branch. The
 * original spawned {@code EntityMovingItem}s on top of the block; the port sends the batch to the
 * container on the facing side and drops it there when there is none.</p>
 */
public class CranePartitionerEntity extends CraneBlockEntity {
    public static final int SLOT_COUNT = 45;
    public static final int INVENTORY_SIZE = SLOT_COUNT * 2;

    public static final Comparator<ItemStack> STACK_SIZE_COMPARATOR =
            (first, second) -> (int) Math.signum(first.getCount() - second.getCount());

    public CranePartitionerEntity(BlockPos pos, BlockState state) {
        super(CraneRegistration.CRANE_PARTITIONER_ENTITY.get(), pos, state, INVENTORY_SIZE);
    }

    @Override public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!this.items.get(i).isEmpty()) stacks.add(this.items.get(i));
        }
        stacks.sort(STACK_SIZE_COMPARATOR);
        boolean changed = false;
        Direction outputSide = getInputSide();

        for (ItemStack stack : stacks) {
            int amount = itemAmount(stack);
            if (amount == 0) amount = stack.getCount(); // eject full stack if invalid type somehow ended up in the queue
            while (stack.getCount() >= amount) {
                ItemStack entityStack = stack.copy();
                entityStack.setCount(amount);
                stack.shrink(amount);
                CraneTransfer.deliverPackage(this.level, this.worldPosition, outputSide, List.of(entityStack));
                changed = true;
            }
        }

        for (int i = 0; i < SLOT_COUNT; i++) {
            if (!this.items.get(i).isEmpty() && this.items.get(i).getCount() <= 0) {
                this.items.set(i, ItemStack.EMPTY);
                changed = true;
            }
        }
        if (changed) setChanged();
    }

    /** {@code CrystallizerRecipes.getAmount}: the batch size of the matching crystallizer entry, 0 if none. */
    public int itemAmount(ItemStack stack) {
        if (this.level == null || stack.isEmpty()) return 0;
        for (CrystallizerRecipe recipe : this.level.getRecipeManager().getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get())) {
            if (recipe.input().test(stack)) return recipe.itemAmount();
        }
        return 0;
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= 0 && slot < SLOT_COUNT && itemAmount(stack) >= 1;
    }

    @Override public int[] getSlotsForFace(Direction side) {
        int[] all = new int[INVENTORY_SIZE];
        for (int i = 0; i < all.length; i++) all[i] = i;
        return all;
    }

    /** {@code canExtractItem}: only the declog queue is pullable. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot >= SLOT_COUNT; }

    @Override public void dropOnBreak() { dropRange(0, INVENTORY_SIZE); }
}
