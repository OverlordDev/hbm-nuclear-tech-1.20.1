package com.hbm.port.entity.train;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerTrainCargoTramTrailer}: 5x9 cargo slots, player inventory below. */
public class TrainCargoTramTrailerMenu extends AbstractContainerMenu {
    public final TrainCargoTramTrailer train;

    public TrainCargoTramTrailerMenu(int id, Inventory inventory) {
        this(id, inventory, new TrainCargoTramTrailer(inventory.player.level()));
    }

    public TrainCargoTramTrailerMenu(int id, Inventory inventory, TrainCargoTramTrailer train) {
        super(TrainRegistration.CARGO_TRAM_TRAILER_MENU.get(), id);
        this.train = train;
        for (int i = 0; i < 5; i++) {
            for (int j = 0; j < 9; j++) addSlot(new Slot(train, i * 9 + j, 8 + j * 18, 18 + i * 18));
        }
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) addSlot(new Slot(inventory, j + i * 9 + 9, 8 + j * 18, 140 + i * 18));
        }
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 198));
    }

    public static TrainCargoTramTrailerMenu fromEntity(int id, Inventory inventory, int entityId) {
        if (inventory.player.level().getEntity(entityId) instanceof TrainCargoTramTrailer trailer) {
            return new TrainCargoTramTrailerMenu(id, inventory, trailer);
        }
        TrainCargoTramTrailerMenu menu = new TrainCargoTramTrailerMenu(id, inventory);
        menu.train.clearContent();
        return menu;
    }

    @Override
    public boolean stillValid(Player player) {
        return train.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < train.getContainerSize()) {
            if (!moveItemStackTo(stack, train.getContainerSize(), slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 45, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
