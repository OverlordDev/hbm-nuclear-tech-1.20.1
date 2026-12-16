package com.hbm.port.missile.assembly;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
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
 * Port of {@code com.hbm.inventory.container.ContainerLaunchTable} with the original coordinates:
 * missile 26,36; designator 26,72; fuel/oxidizer in 116,72 and 134,72; solid fuel 152,90; battery
 * 116,108; fuel/oxidizer out 116,90 and 134,90; player inventory at 8,140 and the hotbar at
 * 198. The original {@code transferStackInSlot} ranges are kept: machine slots 0..7 to the player,
 * everything else into 0..7.
 *
 * <p>The original GUI read the tile entity fields directly and the pad size buttons sent
 * {@code AuxButtonPacket(..., PartSize.ordinal(), 0)}; the port sends the same part size ordinal
 * through {@link #clickMenuButton} and mirrors the eight gauge values through {@link ContainerData}.
 * On the client the constructor takes {@link SimpleContainerData} like every other ported menu.</p>
 */
public class LaunchTableMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public LaunchTableMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(LaunchTableEntity.SLOT_COUNT), new SimpleContainerData(LaunchTableEntity.DATA_COUNT));
    }

    public LaunchTableMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(LaunchTableRegistration.LAUNCH_TABLE_MENU.get(), id);
        checkContainerSize(container, LaunchTableEntity.SLOT_COUNT);
        checkContainerDataCount(data, LaunchTableEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, LaunchTableEntity.SLOT_MISSILE, 26, 36));
        addSlot(new Slot(container, LaunchTableEntity.SLOT_DESIGNATOR, 26, 72));
        addSlot(new Slot(container, LaunchTableEntity.SLOT_FUEL_IN, 116, 72));
        addSlot(new Slot(container, LaunchTableEntity.SLOT_OXIDIZER_IN, 134, 72));
        addSlot(new Slot(container, LaunchTableEntity.SLOT_SOLID, 152, 90));
        addSlot(new Slot(container, LaunchTableEntity.SLOT_BATTERY, 116, 108));
        addSlot(new Slot(container, LaunchTableEntity.SLOT_FUEL_OUT, 116, 90));
        addSlot(new Slot(container, LaunchTableEntity.SLOT_OXIDIZER_OUT, 134, 90));

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 140 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 198));
        }
        addDataSlots(data);
    }

    public ContainerData data() { return this.data; }

    public PartSize padSize() {
        int ordinal = this.data.get(0);
        PartSize[] values = PartSize.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : PartSize.SIZE_10;
    }

    public boolean missileValid() { return this.data.get(1) == 1; }
    public boolean designatorReady() { return this.data.get(2) == 1; }
    /** Original {@code solidState}/{@code liquidState}/{@code oxidizerState}: -1, 0 or 1. */
    public int solidState() { return this.data.get(3) - 1; }
    public int liquidState() { return this.data.get(4) - 1; }
    public int oxidizerState() { return this.data.get(5) - 1; }
    public long power() { return ShortSync.join(this.data.get(6), this.data.get(7)); }
    public long maxPower() { return LaunchTableEntity.MAX_POWER; }
    public int solid() { return ShortSync.join(this.data.get(8), this.data.get(9)); }
    public int maxSolid() { return LaunchTableEntity.MAX_SOLID; }
    public int fuelFill() { return ShortSync.join(this.data.get(10), this.data.get(11)); }
    public int fuelCapacity() { return LaunchTableEntity.TANK_CAPACITY; }
    public int fuelTypeId() { return this.data.get(12); }
    public int fuelColor() { return HbmFluids.fromId(this.data.get(12)).getColor(); }
    public int oxidizerFill() { return ShortSync.join(this.data.get(13), this.data.get(14)); }
    public int oxidizerTypeId() { return this.data.get(15); }
    public int oxidizerColor() { return HbmFluids.fromId(this.data.get(15)).getColor(); }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** Original {@code transferStackInSlot}. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index <= 7) {
            if (!moveItemStackTo(stack, 8, this.slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (!moveItemStackTo(stack, 0, 8, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** Original {@code AuxButtonPacket} id 0: {@code launcher.padSize = PartSize.values()[value]}. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id < PartSize.values().length && this.container instanceof LaunchTableEntity table) {
            table.setPadSize(PartSize.values()[id]);
        }
        return true;
    }
}
