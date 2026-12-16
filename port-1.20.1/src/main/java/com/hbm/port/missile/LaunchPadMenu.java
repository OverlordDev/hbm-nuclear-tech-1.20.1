package com.hbm.port.missile;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.fluid.HbmFluids;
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
 * Port of {@code ContainerLaunchPadLarge} with the original slot coordinates: missile (26, 36),
 * designator (26, 72), battery (107, 90), fuel in (125, 90), fuel out (125, 108), oxidizer in
 * (143, 90) and oxidizer out (143, 108); the player inventory starts at y 154/212.
 *
 * <p>The designator and battery slots are kept for layout fidelity but reject items, because
 * {@code IDesignatorItem} and {@code IBatteryItem} are not ported. The target coordinate pair is
 * the port's replacement for the designator's target data and is synced through the data slots.</p>
 */
public class LaunchPadMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public LaunchPadMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(LaunchPadEntity.SLOT_COUNT), new SimpleContainerData(LaunchPadEntity.DATA_COUNT));
    }

    public LaunchPadMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(MissileRegistration.LAUNCH_PAD_MENU.get(), id);
        checkContainerSize(container, LaunchPadEntity.SLOT_COUNT);
        checkContainerDataCount(data, LaunchPadEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, LaunchPadEntity.SLOT_MISSILE, 26, 36) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof MissileItem item && item.missileType.launchable();
            }
        });
        addSlot(new Slot(container, LaunchPadEntity.SLOT_DESIGNATOR, 26, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof Designator; }
        });
        addSlot(new Slot(container, LaunchPadEntity.SLOT_BATTERY, 107, 90) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });
        addSlot(new Slot(container, LaunchPadEntity.SLOT_FUEL_IN, 125, 90) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(LaunchPadEntity.SLOT_FUEL_IN, stack); }
        });
        addSlot(new Slot(container, LaunchPadEntity.SLOT_FUEL_OUT, 125, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(container, LaunchPadEntity.SLOT_OXIDIZER_IN, 143, 90) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(LaunchPadEntity.SLOT_OXIDIZER_IN, stack); }
        });
        addSlot(new Slot(container, LaunchPadEntity.SLOT_OXIDIZER_OUT, 143, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 154 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 212));
        addDataSlots(data);
    }

    public int state() { return this.data.get(0); }
    public int delay() { return this.data.get(1); }
    public int targetX() { return coordinate(2, 3); }
    public int targetZ() { return coordinate(4, 5); }
    public long power() { return ShortSync.join(this.data.get(6), this.data.get(7)); }
    public int fuelFill() { return this.data.get(8); }
    public int oxidizerFill() { return this.data.get(9); }
    public int fuelTypeId() { return this.data.get(10); }
    public int oxidizerTypeId() { return this.data.get(11); }
    public int fuelCapacity() { return LaunchPadEntity.TANK_CAPACITY; }
    public int oxidizerCapacity() { return LaunchPadEntity.TANK_CAPACITY; }
    public long maxPower() { return LaunchPadEntity.MAX_POWER; }
    public Container padContainer() { return this.container; }

    /** {@link ShortSync} carries 30 bits; sign-extend bit 29 for negative coordinates. */
    private int coordinate(int low, int high) {
        int value = ShortSync.join(this.data.get(low), this.data.get(high));
        return (value & 0x20000000) != 0 ? value | 0xC0000000 : value;
    }

    public int fuelState() {
        ItemStack stack = this.container.getItem(LaunchPadEntity.SLOT_MISSILE);
        if (!(stack.getItem() instanceof MissileItem item)) return 0;
        if (item.profile.fuel() == MissileItem.MissileFuel.SOLID) return 0;
        return this.fuelFill() >= item.profile.fuelCap() ? 1 : -1;
    }

    public int oxidizerState() {
        ItemStack stack = this.container.getItem(LaunchPadEntity.SLOT_MISSILE);
        if (!(stack.getItem() instanceof MissileItem item)) return 0;
        if (item.profile.fuel() == MissileItem.MissileFuel.SOLID) return 0;
        return this.oxidizerFill() >= item.profile.fuelCap() ? 1 : -1;
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < LaunchPadEntity.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, LaunchPadEntity.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MissileItem) {
            if (!this.moveItemStackTo(stack, LaunchPadEntity.SLOT_MISSILE, LaunchPadEntity.SLOT_MISSILE + 1, false)) return ItemStack.EMPTY;
        } else if (this.container.canPlaceItem(LaunchPadEntity.SLOT_FUEL_IN, stack)) {
            if (!this.moveItemStackTo(stack, LaunchPadEntity.SLOT_FUEL_IN, LaunchPadEntity.SLOT_FUEL_IN + 1, false)
                    && !this.moveItemStackTo(stack, LaunchPadEntity.SLOT_OXIDIZER_IN, LaunchPadEntity.SLOT_OXIDIZER_IN + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    public int fuelColor() { return HbmFluids.fromId(this.fuelTypeId()).getColor(); }
    public int oxidizerColor() { return HbmFluids.fromId(this.oxidizerTypeId()).getColor(); }
}
