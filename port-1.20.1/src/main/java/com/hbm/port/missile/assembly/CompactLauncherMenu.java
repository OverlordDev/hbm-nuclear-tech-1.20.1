package com.hbm.port.missile.assembly;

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
 * Port of {@code com.hbm.inventory.container.ContainerCompactLauncher} with the original
 * coordinates: missile 26,36; designator 26,72; fuel/oxidizer in 116,72 and 134,72; solid fuel
 * 152,90; battery 116,108; fuel/oxidizer out 116,90 and 134,90; player inventory at 8,140 and the
 * hotbar at 198. The original {@code transferStackInSlot} ranges are kept: machine slots 0..7 to the
 * player, everything else into 0..7.
 *
 * <p>The original GUI read the tile entity fields directly; the port mirrors the twelve gauge
 * values through {@link ContainerData} (see {@link CompactLauncherEntity}). On the client the
 * constructor takes {@link SimpleContainerData} like every other ported menu.</p>
 */
public class CompactLauncherMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public CompactLauncherMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CompactLauncherEntity.SLOT_COUNT),
                new SimpleContainerData(CompactLauncherEntity.DATA_COUNT));
    }

    public CompactLauncherMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(CompactLauncherRegistration.COMPACT_LAUNCHER_MENU.get(), id);
        checkContainerSize(container, CompactLauncherEntity.SLOT_COUNT);
        checkContainerDataCount(data, CompactLauncherEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, CompactLauncherEntity.SLOT_MISSILE, 26, 36));
        addSlot(new Slot(container, CompactLauncherEntity.SLOT_DESIGNATOR, 26, 72));
        addSlot(new Slot(container, CompactLauncherEntity.SLOT_FUEL_IN, 116, 72));
        addSlot(new Slot(container, CompactLauncherEntity.SLOT_OXIDIZER_IN, 134, 72));
        addSlot(new Slot(container, CompactLauncherEntity.SLOT_SOLID, 152, 90));
        addSlot(new Slot(container, CompactLauncherEntity.SLOT_BATTERY, 116, 108));
        addSlot(new Slot(container, CompactLauncherEntity.SLOT_FUEL_OUT, 116, 90));
        addSlot(new Slot(container, CompactLauncherEntity.SLOT_OXIDIZER_OUT, 134, 90));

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

    public boolean missileValid() { return this.data.get(0) == 1; }
    public boolean designatorReady() { return this.data.get(1) == 1; }
    /** Original {@code solidState}/{@code liquidState}/{@code oxidizerState}: -1, 0 or 1. */
    public int solidState() { return this.data.get(2) - 1; }
    public int liquidState() { return this.data.get(3) - 1; }
    public int oxidizerState() { return this.data.get(4) - 1; }
    public long power() { return ShortSync.join(this.data.get(5), this.data.get(6)); }
    public long maxPower() { return CompactLauncherEntity.MAX_POWER; }
    public int solid() { return ShortSync.join(this.data.get(7), this.data.get(8)); }
    public int maxSolid() { return CompactLauncherEntity.MAX_SOLID; }
    public int fuelFill() { return ShortSync.join(this.data.get(9), this.data.get(10)); }
    public int fuelCapacity() { return CompactLauncherEntity.TANK_CAPACITY; }
    public int fuelTypeId() { return this.data.get(11); }
    public int fuelColor() { return HbmFluids.fromId(this.data.get(11)).getColor(); }
    public int oxidizerFill() { return ShortSync.join(this.data.get(12), this.data.get(13)); }
    public int oxidizerTypeId() { return this.data.get(14); }
    public int oxidizerColor() { return HbmFluids.fromId(this.data.get(14)).getColor(); }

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
}
