package com.hbm.port.machine.diesel;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
 * Port of {@code com.hbm.inventory.container.ContainerMachineDiesel}. The machine slots keep the
 * original coordinates: fuel container in (17, 17), emptied container out (17, 53), battery
 * (141, 71) and fluid identifier (35, 71). Player inventory uses the original 176 x 203 layout at
 * (8, 121) and (8, 179).
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 50,000 HE and 16,000 mB values are split
 * into low/high 16-bit words instead of being truncated. The single {@link #BUTTON_TOGGLE} replaces
 * the original {@code NBTControlPacket} {@code turnOn} payload: the server menu forwards it to
 * {@link DieselEntity#handleButton(int)}, which flips the same {@code isOn} boolean as
 * {@code receiveControl}.</p>
 *
 * <p>The battery slot rejects everything because the port has no {@code IBatteryItem} API; the
 * original slot accepted those items and charged them from the internal buffer. The output slot is
 * take-only, exactly like the original {@code SlotTakeOnly}.</p>
 */
public class DieselMenu extends AbstractContainerMenu {
    public static final int BUTTON_TOGGLE = 0;

    private final Container container;
    private final ContainerData data;

    public DieselMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(DieselEntity.INVENTORY_SIZE), new SimpleContainerData(DieselEntity.DATA_COUNT));
    }

    public DieselMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(DieselRegistration.MACHINE_DIESEL_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, DieselEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, DieselEntity.DATA_COUNT);

        addSlot(new Slot(container, DieselEntity.SLOT_FUEL_IN, 17, 17));
        addSlot(new Slot(container, DieselEntity.SLOT_FUEL_OUT, 17, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(container, DieselEntity.SLOT_BATTERY, 141, 71) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });
        addSlot(new Slot(container, DieselEntity.SLOT_FLUID_ID, 35, 71) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 121 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 179));
        addDataSlots(data);
    }

    public long power() {
        return ((long) data.get(DieselEntity.DATA_POWER_HIGH) << 16) | (data.get(DieselEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public long powerCap() {
        return ((long) data.get(DieselEntity.DATA_POWER_CAP_HIGH) << 16) | (data.get(DieselEntity.DATA_POWER_CAP_LOW) & 0xFFFFL);
    }

    public int tankFill() {
        return (data.get(DieselEntity.DATA_FILL_HIGH) << 16) | (data.get(DieselEntity.DATA_FILL_LOW) & 0xFFFF);
    }

    public int tankCapacity() {
        return this.container instanceof DieselEntity diesel ? diesel.tank.getMaxFill() : DieselEntity.fuelCap;
    }
    public int tankTypeId() { return data.get(DieselEntity.DATA_TANK_TYPE); }
    public boolean isOn() { return data.get(DieselEntity.DATA_IS_ON) != 0; }
    public boolean wasOn() { return data.get(DieselEntity.DATA_WAS_ON) != 0; }
    public boolean hasAcceptableFuel() { return data.get(DieselEntity.DATA_ACCEPTABLE_FUEL) != 0; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof DieselEntity diesel ? diesel.stillValid(player) : this.container.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof DieselEntity diesel) || !diesel.stillValid(player)) return false;
        return diesel.handleButton(id);
    }

    /** {@code ContainerMachineDiesel.transferStackInSlot}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < DieselEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, DieselEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, DieselEntity.SLOT_FLUID_ID, DieselEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, DieselEntity.SLOT_FUEL_IN, DieselEntity.SLOT_FUEL_IN + 1, false)
                && !this.moveItemStackTo(stack, DieselEntity.SLOT_BATTERY, DieselEntity.SLOT_BATTERY + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
