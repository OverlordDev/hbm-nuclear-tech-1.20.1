package com.hbm.port.entity.train;

import com.hbm.port.api.energy.IBatteryItem;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerTrainCargoTram}: 4x7 cargo slots, charge slot 28 at (152,72), player inventory below. */
public class TrainCargoTramMenu extends AbstractContainerMenu {
    public final TrainCargoTram train;

    public TrainCargoTramMenu(int id, Inventory inventory) {
        this(id, inventory, new TrainCargoTram(inventory.player.level()));
    }

    public TrainCargoTramMenu(int id, Inventory inventory, TrainCargoTram train) {
        super(TrainRegistration.CARGO_TRAM_MENU.get(), id);
        this.train = train;
        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 7; j++) addSlot(new Slot(train, i * 7 + j, 8 + j * 18, 18 + i * 18));
        }
        addSlot(new Slot(train, 28, 152, 72));
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) addSlot(new Slot(inventory, j + i * 9 + 9, 8 + j * 18, 122 + i * 18));
        }
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 180));
    }

    public static TrainCargoTramMenu fromEntity(int id, Inventory inventory, int entityId) {
        if (inventory.player.level().getEntity(entityId) instanceof TrainCargoTram tram) {
            return new TrainCargoTramMenu(id, inventory, tram);
        }
        TrainCargoTramMenu menu = new TrainCargoTramMenu(id, inventory);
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
        } else if (stack.getItem() instanceof IBatteryItem) {
            if (!moveItemStackTo(stack, 28, 29, false)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(stack, 0, 28, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
