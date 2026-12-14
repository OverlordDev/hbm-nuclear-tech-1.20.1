package com.hbm.port.machine.keyforgemisc;

import com.hbm.port.machine.ShortSync;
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
 * Port of {@code com.hbm.inventory.container.ContainerMachineRTG}. The fifteen pellet slots are a
 * 5 x 3 grid at (16, 18) with 18-pixel steps, the player inventory starts at (8, 106) and the
 * hotbar at (8, 164) on the original 176 x 188 background.
 *
 * <p>The synced values are the 100,000 HE buffer split into two 15-bit words and the heat bar. The
 * original container pushed the heat through a progress-bar update; here it rides in the
 * {@link ContainerData} together with the buffer.</p>
 */
public class RtgMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public RtgMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RtgEntity.SLOT_COUNT), new SimpleContainerData(RtgEntity.DATA_COUNT));
    }

    public RtgMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(KeyForgeMiscRegistration.MACHINE_RTG_MENU.get(), id);
        checkContainerSize(container, RtgEntity.SLOT_COUNT);
        checkContainerDataCount(data, RtgEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 5; column++) {
                this.addSlot(new Slot(container, column + row * 5, 16 + column * 18, 18 + row * 18));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 106 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) this.addSlot(new Slot(inventory, column, 8 + column * 18, 164));

        this.addDataSlots(data);
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code ContainerMachineRTG.transferStackInSlot}: pellets out, the player fills the 15 slots. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= 14) {
            if (!this.moveItemStackTo(stack, 15, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, 15, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    public long power() {
        return ShortSync.join(this.data.get(RtgEntity.DATA_POWER_LOW), this.data.get(RtgEntity.DATA_POWER_HIGH));
    }
    public int heat() { return this.data.get(RtgEntity.DATA_HEAT); }
}
