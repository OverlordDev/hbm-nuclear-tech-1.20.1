package com.hbm.port.missile;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ContainerLaunchPadRusted} with the original slot coordinates: released missile
 * (26, 72), launch code (116, 45), launch key (134, 45), designator (26, 99); the player inventory
 * starts at y 154/212 and the panel is 176 x 236.
 *
 * <p>The original used {@code SlotCraftingOutput} for slot 0, so the released missile can be taken
 * but not inserted; a plain slot with {@code mayPlace == false} has the same effect. The shift
 * click rules copy {@code transferStackInSlot}: pads slots move out, the code and key go to their
 * own slot and designators to slot 3.</p>
 */
public class LaunchPadRustedMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public LaunchPadRustedMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(LaunchPadRustedEntity.SLOT_COUNT),
                new SimpleContainerData(LaunchPadRustedEntity.DATA_COUNT));
    }

    public LaunchPadRustedMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(Missile3Registration.LAUNCH_PAD_RUSTED_MENU.get(), id);
        checkContainerSize(container, LaunchPadRustedEntity.SLOT_COUNT);
        checkContainerDataCount(data, LaunchPadRustedEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, LaunchPadRustedEntity.SLOT_RELEASED, 26, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(container, LaunchPadRustedEntity.SLOT_CODE, 116, 45) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(LaunchPadRustedEntity.SLOT_CODE, stack); }
        });
        addSlot(new Slot(container, LaunchPadRustedEntity.SLOT_KEY, 134, 45) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(LaunchPadRustedEntity.SLOT_KEY, stack); }
        });
        addSlot(new Slot(container, LaunchPadRustedEntity.SLOT_DESIGNATOR, 26, 99) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(LaunchPadRustedEntity.SLOT_DESIGNATOR, stack); }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 154 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 212));
        addDataSlots(data);
    }

    public boolean missileLoaded() { return this.data.get(0) != 0; }
    public boolean hasCode() { return this.container.getItem(LaunchPadRustedEntity.SLOT_CODE).is(Missile3Registration.LAUNCH_CODE.get()); }
    public boolean hasKey() { return this.container.getItem(LaunchPadRustedEntity.SLOT_KEY).is(Missile3Registration.LAUNCH_KEY.get()); }
    public Container padContainer() { return this.container; }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < LaunchPadRustedEntity.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, LaunchPadRustedEntity.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof Designator) {
            if (!this.moveItemStackTo(stack, LaunchPadRustedEntity.SLOT_DESIGNATOR, LaunchPadRustedEntity.SLOT_DESIGNATOR + 1, false)) return ItemStack.EMPTY;
        } else if (stack.is(Missile3Registration.LAUNCH_CODE.get())) {
            if (!this.moveItemStackTo(stack, LaunchPadRustedEntity.SLOT_CODE, LaunchPadRustedEntity.SLOT_CODE + 1, false)) return ItemStack.EMPTY;
        } else if (stack.is(Missile3Registration.LAUNCH_KEY.get())) {
            if (!this.moveItemStackTo(stack, LaunchPadRustedEntity.SLOT_KEY, LaunchPadRustedEntity.SLOT_KEY + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
