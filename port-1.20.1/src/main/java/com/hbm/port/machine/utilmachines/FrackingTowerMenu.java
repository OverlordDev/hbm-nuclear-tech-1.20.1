package com.hbm.port.machine.utilmachines;

import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineOilWell}, shared by the pumpjack and the
 * fracking tower in the original. The seven reachable machine slots keep the original coordinates:
 * battery (8, 58), oil container in/out (94, 22)/(94, 58), gas container in/out (130, 22)/(130, 58)
 * and the two upgrade slots (156, 36)/(156, 54). Player inventory is the original 184 x 190 layout
 * at (12, 108) and (12, 166).
 *
 * <p>{@code super(8)} gives the machine eight slots; the eighth upgrade slot is not part of the
 * original container and stays unreachable, exactly as in 1.7.10. Shift clicking sends upgrades to
 * slots 5..6 and everything else into the battery/container inputs, like the original.</p>
 */
public class FrackingTowerMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public FrackingTowerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(FrackingTowerEntity.INVENTORY_SIZE),
                new SimpleContainerData(FrackingTowerEntity.DATA_COUNT), null);
    }

    public FrackingTowerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(FrackingTowerEntity.INVENTORY_SIZE),
                new SimpleContainerData(FrackingTowerEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public FrackingTowerMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private FrackingTowerMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(UtilMachinesRegistration.MACHINE_FRACKING_TOWER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof FrackingTowerEntity tower) target = tower;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, FrackingTowerEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, FrackingTowerEntity.DATA_COUNT);

        addSlot(new Slot(target, FrackingTowerEntity.SLOT_BATTERY, 8, 58));
        addSlot(new Slot(target, FrackingTowerEntity.SLOT_OIL_IN, 94, 22));
        addSlot(takeOnly(target, FrackingTowerEntity.SLOT_OIL_OUT, 94, 58));
        addSlot(new Slot(target, FrackingTowerEntity.SLOT_GAS_IN, 130, 22));
        addSlot(takeOnly(target, FrackingTowerEntity.SLOT_GAS_OUT, 130, 58));
        addSlot(new Slot(target, FrackingTowerEntity.SLOT_UPGRADE_A, 156, 36));
        addSlot(new Slot(target, FrackingTowerEntity.SLOT_UPGRADE_A + 1, 156, 54));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 12 + col * 18, 108 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 12 + col * 18, 166));
        addDataSlots(data);
    }

    private static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    public long power() { return ShortSync.join(data.get(FrackingTowerEntity.DATA_POWER_LOW), data.get(FrackingTowerEntity.DATA_POWER_HIGH)); }
    public int oilFill() { return ShortSync.join(data.get(FrackingTowerEntity.DATA_OIL_LOW), data.get(FrackingTowerEntity.DATA_OIL_HIGH)); }
    public int gasFill() { return ShortSync.join(data.get(FrackingTowerEntity.DATA_GAS_LOW), data.get(FrackingTowerEntity.DATA_GAS_HIGH)); }
    public int solutionFill() { return ShortSync.join(data.get(FrackingTowerEntity.DATA_SOLUTION_LOW), data.get(FrackingTowerEntity.DATA_SOLUTION_HIGH)); }
    public int tankCapacity() { return FrackingTowerEntity.TANK_CAPACITY; }
    public int indicator() { return data.get(FrackingTowerEntity.DATA_INDICATOR); }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof FrackingTowerEntity tower ? tower.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot} of {@code ContainerMachineOilWell}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < 7) {
            if (!this.moveItemStackTo(stack, 7, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, FrackingTowerEntity.SLOT_UPGRADE_A, FrackingTowerEntity.SLOT_UPGRADE_A + 2, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 0, 2, false)) {
            if (!this.moveItemStackTo(stack, 3, 4, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
