package com.hbm.port.machine.ashpit;

import com.hbm.port.machine.oven.OvenRegistration;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerAshpit}: five take-only output slots and the player inventory. */
public class AshpitMenu extends AbstractContainerMenu {
    private final Container container;

    public AshpitMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(AshpitEntity.SLOT_COUNT));
    }

    public AshpitMenu(int id, Inventory inventory, Container container) {
        super(OvenRegistration.ASHPIT_MENU.get(), id);
        checkContainerSize(container, AshpitEntity.SLOT_COUNT);
        this.container = container;

        if (container instanceof AshpitEntity ashpit) ashpit.openInventory();

        for (int i = 0; i < AshpitEntity.SLOT_COUNT; i++) {
            addSlot(new Slot(container, i, 44 + i * 18, 27) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 86 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 144));
    }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override public void removed(Player player) {
        super.removed(player);
        if (container instanceof AshpitEntity ashpit) ashpit.closeInventory();
    }

    /** ContainerAshpit only moves output slots into the player inventory; player slots shift-click nowhere. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || index > 4) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (!moveItemStackTo(stack, 5, slots.size(), true)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
