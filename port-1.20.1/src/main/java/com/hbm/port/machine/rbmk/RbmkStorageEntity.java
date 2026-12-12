package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.rbmk.TileEntityRBMKStorage}: 12 fuel-rod slots that
 * compact upwards every 10 ticks. The autoloader interface uses slot 11 for loading and slot 0 for
 * unloading, exactly like the original.
 */
public class RbmkStorageEntity extends RbmkSlottedEntity implements IRbmkLoadable, MenuProvider {
    public static final int SLOT_COUNT = 12;

    public RbmkStorageEntity(BlockPos pos, BlockState state) {
        super(RbmkAuxRegistration.RBMK_STORAGE_ENTITY.get(), pos, state, SLOT_COUNT);
    }

    @Override
    public void tickColumn() {
        if (this.level instanceof ServerLevel server && server.getGameTime() % 10L == 0L) this.compact();
        super.tickColumn();
    }

    /** {@code TileEntityRBMKStorage.updateEntity}: bubble every rod towards slot 0. */
    public void compact() {
        for (int i = 0; i < this.items.size() - 1; i++) {
            if (this.items.get(i).isEmpty() && !this.items.get(i + 1).isEmpty()) {
                this.items.set(i, this.items.get(i + 1));
                this.items.set(i + 1, ItemStack.EMPTY);
                this.setChanged();
            }
        }
    }

    @Override public RbmkColumnType getConsoleType() { return RbmkColumnType.STORAGE; }

    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return stack.getItem() instanceof RbmkFuelRodItem;
    }

    @Override public boolean canExtractItem(int slot, ItemStack stack) { return true; }
    @Override public boolean canLoad(ItemStack toLoad) { return this.items.get(11).isEmpty(); }
    @Override public void load(ItemStack toLoad) { this.items.set(11, toLoad.copy()); this.setChanged(); }
    @Override public boolean canUnload() { return !this.items.get(0).isEmpty(); }
    @Override public ItemStack provideNext() { return this.items.get(0); }
    @Override public void unload() { this.items.set(0, ItemStack.EMPTY); this.setChanged(); }

    @Override public Component getDisplayName() { return Component.translatable("container.rbmkStorage"); }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RbmkStorageMenu(id, inventory, this);
    }
}
