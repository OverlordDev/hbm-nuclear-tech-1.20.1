package com.hbm.port.machine.woodburner;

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

/** Port of {@code ContainerMachineWoodBurner}: six machine slots at the original coordinates. */
public class WoodBurnerMenu extends AbstractContainerMenu {
    public static final int BUTTON_TOGGLE = 0;
    protected final Container container;
    private final ContainerData data;

    public WoodBurnerMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(WoodBurnerEntity.SLOT_COUNT), new SimpleContainerData(7)); }

    public WoodBurnerMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(WoodBurnerRegistration.WOOD_BURNER_MENU.get(), id);
        checkContainerSize(container, WoodBurnerEntity.SLOT_COUNT);
        checkContainerDataCount(data, 7);
        this.container = container;
        this.data = data;

        if (container instanceof WoodBurnerEntity burner) burner.openInventory();

        addSlot(new Slot(container, WoodBurnerEntity.SLOT_FUEL, 26, 18) {
            @Override public boolean mayPlace(ItemStack stack) { return WoodBurnerEntity.BURN_MODULE.getBurnTime(stack) > 0; }
        });
        addSlot(takeOnly(container, WoodBurnerEntity.SLOT_ASH, 26, 54));
        addSlot(inert(container, WoodBurnerEntity.SLOT_FLUID_ID, 98, 54));
        addSlot(inert(container, WoodBurnerEntity.SLOT_FLUID_CONTAINER, 98, 18));
        addSlot(takeOnly(container, WoodBurnerEntity.SLOT_FLUID_OUTPUT, 98, 36));
        addSlot(new Slot(container, WoodBurnerEntity.SLOT_BATTERY, 143, 54) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
        addDataSlots(data);
    }

    private static Slot takeOnly(Container container, int index, int x, int y) {
        return new Slot(container, index, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    /** Fluid ID, fluid container, fluid output and battery are not implemented yet; they reject insertion. */
    private static Slot inert(Container container, int index, int x, int y) {
        return new Slot(container, index, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    public int power() { return ShortSync.join(data.get(0), data.get(1)); }
    public int burnTime() { return ShortSync.join(data.get(2), data.get(3)); }
    public int maxBurnTime() { return ShortSync.join(data.get(4), data.get(5)); }
    public boolean isOn() { return data.get(6) != 0; }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override public void removed(Player player) {
        super.removed(player);
        if (container instanceof WoodBurnerEntity burner) burner.closeInventory();
    }

    /** The ON/OFF button of GUIMachineWoodBurner, sent as a container button click. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_TOGGLE || !(container instanceof WoodBurnerEntity burner)) return false;
        burner.toggle();
        return true;
    }

    /** Same ranges as ContainerMachineWoodBurner.transferStackInSlot; the inert slots cannot receive. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < WoodBurnerEntity.SLOT_COUNT) {
            if (!moveItemStackTo(stack, WoodBurnerEntity.SLOT_COUNT, slots.size(), true)) return ItemStack.EMPTY;
        } else if (BatterySlots.isBatteryItem(stack)) {
            if (!moveItemStackTo(stack, WoodBurnerEntity.SLOT_BATTERY, WoodBurnerEntity.SLOT_BATTERY + 1, false)) return ItemStack.EMPTY;
        } else if (WoodBurnerEntity.BURN_MODULE.getBurnTime(stack) > 0) {
            if (!moveItemStackTo(stack, WoodBurnerEntity.SLOT_FUEL, WoodBurnerEntity.SLOT_FUEL + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
