package com.hbm.port.machine.electricfurnace;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ContainerElectricFurnace} with the original slot coordinates. The battery and
 * upgrade slots reject everything because IBatteryItem and the machine upgrade system are not
 * ported; the original battery slot itself also only accepted IBatteryItem in automation.
 */
public class ElectricFurnaceMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 6;
    private final Container container;
    private final ContainerData data;

    public ElectricFurnaceMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(4), new SimpleContainerData(DATA_COUNT)); }

    public ElectricFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ElectricFurnaceRegistration.ELECTRIC_FURNACE_MENU.get(), id);
        checkContainerSize(container, 4);
        checkContainerDataCount(data, DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, ElectricFurnaceEntity.SLOT_BATTERY, 152, 54) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });
        addSlot(new Slot(container, ElectricFurnaceEntity.SLOT_INPUT, 20, 35));
        addSlot(new FurnaceResultSlot(inventory.player, container, ElectricFurnaceEntity.SLOT_OUTPUT, 80, 35));
        addSlot(new Slot(container, ElectricFurnaceEntity.SLOT_UPGRADE, 111, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
        addDataSlots(data);
    }

    /** Power is a long, so it is split into two 15-bit words by {@link ShortSync}. */
    public long power() { return ShortSync.join(data.get(0), data.get(1)); }
    public int progress() { return data.get(2); }
    public int maxProgress() { return Math.max(data.get(3), 1); }
    public int consumption() { return data.get(4); }
    public boolean lit() { return data.get(5) != 0; }
    public long maxPower() { return ElectricFurnaceEntity.MAX_POWER; }
    public int rawData(int index) { return data.get(index); }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    /** ContainerElectricFurnace.transferStackInSlot: machine slots out, everything else into the input. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 4) {
            if (!moveItemStackTo(stack, 4, slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!moveItemStackTo(stack, ElectricFurnaceEntity.SLOT_UPGRADE, ElectricFurnaceEntity.SLOT_UPGRADE + 1, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, ElectricFurnaceEntity.SLOT_INPUT, ElectricFurnaceEntity.SLOT_INPUT + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
