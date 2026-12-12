package com.hbm.port.machine.radutil;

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
 * Port of {@code com.hbm.inventory.container.ContainerMachineRadGen}: twelve input slots at
 * (8 + column * 18, 17 + row * 18), twelve output slots at (116 + column * 18, 17 + row * 18),
 * player inventory at y 102 and the hotbar at y 160, exactly the original coordinates.
 */
public class RadGenMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public RadGenMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RadGenEntity.SLOT_COUNT), new SimpleContainerData(RadGenEntity.DATA_COUNT));
    }

    public RadGenMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(RadUtilRegistration.RADGEN_MENU.get(), id);
        checkContainerSize(container, RadGenEntity.SLOT_COUNT);
        checkContainerDataCount(data, RadGenEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(container, col + row * 3, 8 + col * 18, 17 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        return container.canPlaceItem(this.getSlotIndex(), stack);
                    }
                });
            }
        }
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(container, col + row * 3 + RadGenEntity.INPUT_SLOTS, 116 + col * 18, 17 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 102 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 160));

        addDataSlots(data);
    }

    public int progress(int slot) { return ShortSync.join(data.get(RadGenEntity.DATA_PROGRESS_LOW + slot), data.get(RadGenEntity.DATA_PROGRESS_HIGH + slot)); }
    public int maxProgress(int slot) { return ShortSync.join(data.get(RadGenEntity.DATA_MAX_LOW + slot), data.get(RadGenEntity.DATA_MAX_HIGH + slot)); }
    public int production(int slot) { return data.get(RadGenEntity.DATA_PRODUCTION + slot); }
    public int power() { return ShortSync.join(data.get(RadGenEntity.DATA_POWER_LOW), data.get(RadGenEntity.DATA_POWER_HIGH)); }
    public boolean isOn() { return data.get(RadGenEntity.DATA_ON) != 0; }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    /** {@code ContainerMachineRadGen.transferStackInSlot}: machine slots to the player, player to inputs. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < RadGenEntity.SLOT_COUNT) {
            if (!moveItemStackTo(stack, RadGenEntity.SLOT_COUNT, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, RadGenEntity.INPUT_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
