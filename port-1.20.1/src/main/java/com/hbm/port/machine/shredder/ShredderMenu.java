package com.hbm.port.machine.shredder;

import com.hbm.port.api.energy.BatterySlots;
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
 * Port of {@code ContainerMachineShredder}. All thirty machine slots and the 176 x 233 player
 * inventory layout keep the original coordinates. The original battery branch of
 * {@code transferStackInSlot} is omitted because IBatteryItem is not ported.
 */
public class ShredderMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = ShredderEntity.SLOT_COUNT;

    private final Container container;
    private final ContainerData data;

    public ShredderMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(MACHINE_SLOTS), new SimpleContainerData(ShredderEntity.DATA_COUNT));
    }

    public ShredderMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ShredderRegistration.SHREDDER_MENU.get(), id);
        checkContainerSize(container, MACHINE_SLOTS);
        checkContainerDataCount(data, ShredderEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        // Original 3 x 3 input grid at (44, 18) .. (80, 54).
        for (int i = 0; i < ShredderEntity.INPUT_SLOTS; i++) {
            int machineSlot = i;
            this.addSlot(new Slot(container, i, 44 + (i % 3) * 18, 18 + (i / 3) * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(machineSlot, stack); }
            });
        }
        // Original 3 x 6 output grid at (116, 18) .. (152, 108); SlotCraftingOutput is take-only.
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(container, ShredderEntity.SLOT_OUTPUT + row * 3 + col, 116 + col * 18, 18 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }
        this.addSlot(new Slot(container, ShredderEntity.SLOT_BLADE_LEFT, 44, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(ShredderEntity.SLOT_BLADE_LEFT, stack); }
        });
        this.addSlot(new Slot(container, ShredderEntity.SLOT_BLADE_RIGHT, 80, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(ShredderEntity.SLOT_BLADE_RIGHT, stack); }
        });
        this.addSlot(new Slot(container, ShredderEntity.SLOT_BATTERY, 8, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18 + 67));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 142 + 67));
        this.addDataSlots(data);
    }

    /** Power is a long; the menu packet writes shorts, so it uses two 15-bit words. */
    public long power() { return ShortSync.join(this.data.get(0), this.data.get(1)); }
    public int progress() { return this.data.get(2); }
    public int maxProgress() { return Math.max(this.data.get(3), 1); }
    public long maxPower() { return ShredderEntity.MAX_POWER; }
    public int rawData(int index) { return this.data.get(index); }

    public int gearLeft() { return ShredderEntity.gearOf(this.getSlot(ShredderEntity.SLOT_BLADE_LEFT).getItem()); }
    public int gearRight() { return ShredderEntity.gearOf(this.getSlot(ShredderEntity.SLOT_BLADE_RIGHT).getItem()); }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** ContainerMachineShredder.transferStackInSlot without the unported battery branch. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!this.moveItemStackTo(stack, MACHINE_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (stack.getItem() instanceof ItemBlades) {
            if (!this.moveItemStackTo(stack, ShredderEntity.SLOT_BLADE_LEFT, ShredderEntity.SLOT_BLADE_RIGHT + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, ShredderEntity.INPUT_SLOTS, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
