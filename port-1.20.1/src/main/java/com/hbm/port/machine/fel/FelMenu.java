package com.hbm.port.machine.fel;

import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.silex.SilexRegistration;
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
 * Port of {@code com.hbm.inventory.container.ContainerFEL}: the battery slot at (182, 144), the
 * laser crystal at (141, 23), the player rows at (8, 83) and the hotbar at (8, 141) in a 203 x 169
 * GUI. Both machine slots are plain slots like the original; only hoppers are refused.
 *
 * <p>{@code IBatteryItem} is not ported, so the battery slot is inert and the original shift-click
 * branch for batteries collapses into the crystal branch, which is where the original sent every
 * non-battery item anyway.</p>
 */
public class FelMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public FelMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(FelEntity.INVENTORY_SIZE),
                new SimpleContainerData(FelEntity.DATA_COUNT));
    }

    public FelMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(SilexRegistration.MACHINE_FEL_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, FelEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, FelEntity.DATA_COUNT);

        addSlot(new Slot(container, FelEntity.SLOT_BATTERY, 182, 144));
        addSlot(new Slot(container, FelEntity.SLOT_CRYSTAL, 141, 23));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 83 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 141));
        addDataSlots(data);
    }

    public long power() { return ShortSync.join(data.get(FelEntity.DATA_POWER_LOW), data.get(FelEntity.DATA_POWER_HIGH)); }
    public FelWavelength mode() { return FelWavelength.values()[Math.floorMod(data.get(FelEntity.DATA_MODE), FelWavelength.values().length)]; }
    public boolean isOn() { return data.get(FelEntity.DATA_ON) != 0; }
    public boolean missingValidSilex() { return data.get(FelEntity.DATA_MISSING_SILEX) != 0; }
    public int distance() { return data.get(FelEntity.DATA_DISTANCE); }
    public long maxPower() { return FelEntity.MAX_POWER; }
    public int powerRequirement() { return this.mode().powerRequirement(); }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code AuxButtonPacket(..., 0, 2)}: the on/off button. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id != 2 || !(this.container instanceof FelEntity fel)) return false;
        fel.toggle();
        return true;
    }

    /** {@code ContainerFEL.transferStackInSlot}: machine slots to the player, everything else to slot 1. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= FelEntity.SLOT_CRYSTAL) {
            if (!this.moveItemStackTo(stack, FelEntity.SLOT_CRYSTAL + 1, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, FelEntity.SLOT_CRYSTAL, FelEntity.SLOT_CRYSTAL + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
