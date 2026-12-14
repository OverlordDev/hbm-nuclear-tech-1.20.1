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
 * Port of {@code com.hbm.inventory.container.ContainerMicrowave}. The input sits at (80, 35), the
 * output at (140, 35) and the battery at (8, 53); the player inventory starts at (8, 84) and the
 * hotbar at (8, 142) on the original 176 x 168 background.
 *
 * <p>The two GUI buttons are menu buttons 0 (speed up) and 1 (speed down), which the original sent
 * as {@code AuxButtonPacket}s; {@link #clickMenuButton} forwards them to
 * {@link MicrowaveEntity#handleButtonPacket}. The synced values are the 50,000 HE buffer split into
 * two 15-bit words, the progress counter and the speed.</p>
 */
public class MicrowaveMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public MicrowaveMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(MicrowaveEntity.SLOT_COUNT), new SimpleContainerData(MicrowaveEntity.DATA_COUNT));
    }

    public MicrowaveMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(KeyForgeMiscRegistration.MACHINE_MICROWAVE_MENU.get(), id);
        checkContainerSize(container, MicrowaveEntity.SLOT_COUNT);
        checkContainerDataCount(data, MicrowaveEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, MicrowaveEntity.SLOT_INPUT, 80, 35));
        this.addSlot(new Slot(container, MicrowaveEntity.SLOT_OUTPUT, 140, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        this.addSlot(new Slot(container, MicrowaveEntity.SLOT_BATTERY, 8, 53));

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) this.addSlot(new Slot(inventory, column, 8 + column * 18, 142));

        this.addDataSlots(data);
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code ContainerMicrowave.transferStackInSlot}: machine slots out, player into input or battery. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= 2) {
            if (!this.moveItemStackTo(stack, 3, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, 1, true) && !this.moveItemStackTo(stack, 2, 3, true)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** {@code TileEntityMicrowave.handleButtonPacket} routed through menu button clicks. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (this.container instanceof MicrowaveEntity microwave && (id == 0 || id == 1)) {
            microwave.handleButtonPacket(id, 0);
            return true;
        }
        return false;
    }

    public long power() {
        return ShortSync.join(this.data.get(MicrowaveEntity.DATA_POWER_LOW), this.data.get(MicrowaveEntity.DATA_POWER_HIGH));
    }
    public int time() { return this.data.get(MicrowaveEntity.DATA_TIME); }
    public int speed() { return this.data.get(MicrowaveEntity.DATA_SPEED); }
}
