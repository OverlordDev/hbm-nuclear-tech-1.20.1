package com.hbm.port.block.crane;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.network.TileEntityCraneInserter} (21 slots).
 *
 * <p>Every tick, while unpowered, the first non-empty buffer stack is inserted whole into the
 * container on the output face. If that changes nothing, the original retries with single items so
 * containers with a per-slot stack limit of one still accept them. {@code destroyer} keeps its
 * meaning for items entering from a box: with the flag on (the default) overflow is voided, with it
 * off the remainder is dropped.</p>
 */
public class CraneInserterEntity extends CraneBlockEntity implements MenuProvider {
    public static final int INVENTORY_SIZE = 21;
    public static final int DATA_DESTROYER = 0;
    public static final int DATA_COUNT = 1;

    public boolean destroyer = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) { return index == DATA_DESTROYER ? (destroyer ? 1 : 0) : 0; }
        @Override public void set(int index, int value) { if (index == DATA_DESTROYER) destroyer = value != 0; }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public CraneInserterEntity(BlockPos pos, BlockState state) {
        super(CraneRegistration.CRANE_INSERTER_ENTITY.get(), pos, state, INVENTORY_SIZE);
    }

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.craneInserter"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new CraneInserterMenu(id, inventory, this, this.data);
    }

    @Override public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.level.hasNeighborSignal(this.worldPosition)) return;
        Direction outputSide = getOutputSide();
        Container target = CraneTransfer.containerAt(this.level, this.worldPosition, outputSide);
        if (target != null) insertTick(target, outputSide.getOpposite());
    }

    /** One {@code updateEntity} pass against an explicit target; public for the contract tests. */
    public boolean insertTick(Container target, Direction side) {
        boolean didSomething = false;
        for (int i = 0; i < this.items.size(); i++) {
            ItemStack stack = this.items.get(i);
            if (stack.isEmpty()) continue;
            ItemStack remainder = CraneTransfer.insert(target, side, stack.copy());
            if (remainder.isEmpty() || remainder.getCount() != stack.getCount()) {
                this.items.set(i, remainder);
                setChanged();
                didSomething = true;
                break;
            }
        }
        if (!didSomething) {
            for (int i = 0; i < this.items.size(); i++) {
                ItemStack stack = this.items.get(i);
                if (stack.isEmpty()) continue;
                ItemStack single = stack.copy();
                single.setCount(1);
                ItemStack remainder = CraneTransfer.insert(target, side, single.copy());
                if (remainder.isEmpty() || remainder.getCount() != 1) {
                    removeItem(i, 1);
                    didSomething = true;
                    break;
                }
            }
        }
        return didSomething;
    }

    /** {@code CraneInserter.onItemEnter}: target first, then the buffer, then destroy/drop. */
    public void enterItemStack(ItemStack stack) {
        if (stack.isEmpty()) return;
        acceptPackage(List.of(stack));
    }

    /** {@code CraneInserter.onPackageEnter}: target first, then the buffer, then destroy/drop. */
    public void acceptPackage(List<ItemStack> stacks) {
        Direction outputSide = getOutputSide();
        Container target = this.level == null ? null : CraneTransfer.containerAt(this.level, this.worldPosition, outputSide);
        for (ItemStack stack : stacks) {
            ItemStack remaining = stack.copy();
            if (target != null && this.level != null && !this.level.hasNeighborSignal(this.worldPosition)) {
                remaining = CraneTransfer.insert(target, outputSide.getOpposite(), remaining);
            }
            if (!remaining.isEmpty()) remaining = CraneTransfer.insert(this, null, remaining);
            if (!remaining.isEmpty() && !this.destroyer && this.level != null) {
                CraneTransfer.dropAt(this.level, this.worldPosition, null, remaining);
            }
        }
        setChanged();
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot >= 0 && slot < INVENTORY_SIZE; }

    @Override public int[] getSlotsForFace(Direction side) {
        int[] all = new int[INVENTORY_SIZE];
        for (int i = 0; i < all.length; i++) all[i] = i;
        return all;
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.destroyer = tag.getBoolean("destroyer");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("destroyer", this.destroyer);
    }
}
