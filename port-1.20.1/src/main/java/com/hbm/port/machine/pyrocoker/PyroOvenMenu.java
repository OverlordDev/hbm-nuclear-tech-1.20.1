package com.hbm.port.machine.pyrocoker;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.ArrayList;
import java.util.List;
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
 * Port of {@code com.hbm.inventory.container.ContainerPyroOven}. The six machine slots keep the
 * original coordinates: battery (152, 72), input (35, 45), output (89, 45), fluid ID (8, 72) and
 * the two upgrades (71, 72)/(89, 72). The player inventory uses the original 176 x 204 layout at
 * (8, 122) and (8, 180).
 *
 * <p>The original uses a plain {@code Slot} for everything except the output, which is a
 * {@code SlotCraftingOutput}; the port keeps the take-only slot for that one. The battery slot is
 * present but inert (no {@code IBatteryItem} API in the port), so shift-clicking does not route
 * batteries into it.</p>
 */
public class PyroOvenMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public PyroOvenMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(PyroOvenEntity.INVENTORY_SIZE),
                new SimpleContainerData(PyroOvenEntity.DATA_COUNT), null);
    }

    public PyroOvenMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(PyroOvenEntity.INVENTORY_SIZE),
                new SimpleContainerData(PyroOvenEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public PyroOvenMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private PyroOvenMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(PyroCokerRegistration.MACHINE_PYROOVEN_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof PyroOvenEntity oven) target = oven;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, PyroOvenEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, PyroOvenEntity.DATA_COUNT);

        addSlot(new Slot(target, PyroOvenEntity.SLOT_BATTERY, 152, 72));
        addSlot(new Slot(target, PyroOvenEntity.SLOT_INPUT, 35, 45));
        addSlot(takeOnly(target, PyroOvenEntity.SLOT_OUTPUT, 89, 45));
        addSlot(new Slot(target, PyroOvenEntity.SLOT_FLUID_ID, 8, 72));
        addSlot(new Slot(target, PyroOvenEntity.SLOT_UPGRADE_A, 71, 72));
        addSlot(new Slot(target, PyroOvenEntity.SLOT_UPGRADE_B, 89, 72));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    /** {@code SlotCraftingOutput}: the output slot refuses placement. */
    private static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    public long power() {
        return ShortSync.join(data.get(PyroOvenEntity.DATA_POWER_LOW), data.get(PyroOvenEntity.DATA_POWER_HIGH));
    }

    public long maxPower() { return PyroOvenEntity.MAX_POWER; }

    /** {@code progress} in per-mille; the GUI scales it to the 27 px bar. */
    public int progress() { return data.get(PyroOvenEntity.DATA_PROGRESS); }
    public boolean isProgressing() { return data.get(PyroOvenEntity.DATA_PROGRESSING) != 0; }
    public boolean isVenting() { return data.get(PyroOvenEntity.DATA_VENTING) != 0; }

    public int tankFill(int tank) {
        int base = tank == 0 ? PyroOvenEntity.DATA_IN_FILL_LOW : PyroOvenEntity.DATA_OUT_FILL_LOW;
        return ShortSync.join(data.get(base), data.get(base + 1));
    }

    public int tankCapacity(int tank) { return PyroOvenEntity.TANK_CAPACITY; }

    public int tankTypeId(int tank) {
        return data.get(tank == 0 ? PyroOvenEntity.DATA_IN_TYPE : PyroOvenEntity.DATA_OUT_TYPE);
    }
    /** Synced {@code GuiInfoContainer.getUpgradeInfo} lines for the (108, 76) info panel. */
    public List<String> upgradeInfoLines() {
        UpgradeType[] types = UpgradeType.values();
        int[] levels = new int[types.length];
        for (int i = 0; i < types.length; i++) levels[i] = this.data.get(PyroOvenEntity.DATA_UPGRADE_BASE + i);
        return IUpgradeInfoProvider.getUpgradeInfo(levels);
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof PyroOvenEntity oven ? oven.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots out, identifier/upgrade/input back in. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < PyroOvenEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, PyroOvenEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, PyroOvenEntity.SLOT_FLUID_ID, PyroOvenEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, PyroOvenEntity.SLOT_UPGRADE_A, PyroOvenEntity.SLOT_UPGRADE_B + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, PyroOvenEntity.SLOT_INPUT, PyroOvenEntity.SLOT_INPUT + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
