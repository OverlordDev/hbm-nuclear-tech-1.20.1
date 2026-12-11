package com.hbm.port.machine.electrolyser;

import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
 * Port of {@code com.hbm.inventory.container.ContainerElectrolyserFluid}. The fourteen machine
 * slots keep the original coordinates: battery (186, 109), upgrades (186, 140)/(186, 158), fluid
 * identifier in/out (6, 18)/(6, 54), water in/out (24, 18)/(24, 54), hydrogen out (78, 18)/
 * (78, 54), oxygen out (134, 18)/(134, 54) and the three by-products (154, 18/36/54). The
 * player inventory uses the original 210 x 204 layout at (8, 122) and (8, 180).
 *
 * <p>The original uses plain {@code Slot} objects for the seven input/utility slots and
 * {@code SlotTakeOnly} for the seven output slots, so manual placement is allowed in the former
 * and refused in the latter while {@code isItemValidForSlot} only gates automation. The port
 * keeps that split.</p>
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 20,000,000 HE power and the 40,000 HE
 * maximum usage are split into 15-bit words with {@link ShortSync}; the 16,000 mB fills and the
 * sub-1,000 progress values fit a short directly.</p>
 */
public class ElectrolyserMenu extends AbstractContainerMenu {
    /** The fourteen machine slots of the original fluid container. */
    public static final int MACHINE_SLOTS = 14;

    private final Container container;
    private final ContainerData data;

    public ElectrolyserMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ElectrolyserEntity.INVENTORY_SIZE),
                new SimpleContainerData(ElectrolyserEntity.DATA_COUNT));
    }

    public ElectrolyserMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    private ElectrolyserMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, resolve(inventory, pos), new SimpleContainerData(ElectrolyserEntity.DATA_COUNT));
    }

    public ElectrolyserMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ElectrolyserRegistration.MACHINE_ELECTROLYSER_MENU.get(), id);
        checkContainerSize(container, ElectrolyserEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, ElectrolyserEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, ElectrolyserEntity.SLOT_BATTERY, 186, 109));
        addSlot(new Slot(container, ElectrolyserEntity.SLOT_UPGRADE_SPEED, 186, 140));
        addSlot(new Slot(container, ElectrolyserEntity.SLOT_UPGRADE_POWER, 186, 158));
        addSlot(new Slot(container, ElectrolyserEntity.SLOT_FLUID_ID_IN, 6, 18));
        addSlot(takeOnly(container, ElectrolyserEntity.SLOT_FLUID_ID_OUT, 6, 54));
        addSlot(new Slot(container, ElectrolyserEntity.SLOT_WATER_IN, 24, 18));
        addSlot(takeOnly(container, ElectrolyserEntity.SLOT_WATER_OUT, 24, 54));
        addSlot(new Slot(container, ElectrolyserEntity.SLOT_HYDROGEN_IN, 78, 18));
        addSlot(takeOnly(container, ElectrolyserEntity.SLOT_HYDROGEN_OUT, 78, 54));
        addSlot(new Slot(container, ElectrolyserEntity.SLOT_OXYGEN_IN, 134, 18));
        addSlot(takeOnly(container, ElectrolyserEntity.SLOT_OXYGEN_OUT, 134, 54));
        addSlot(takeOnly(container, ElectrolyserEntity.SLOT_BYPRODUCT_1, 154, 18));
        addSlot(takeOnly(container, ElectrolyserEntity.SLOT_BYPRODUCT_2, 154, 36));
        addSlot(takeOnly(container, ElectrolyserEntity.SLOT_BYPRODUCT_3, 154, 54));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    /** {@code SlotTakeOnly}: the seven output slots refuse placement. */
    private static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    /** Client-side menu lookup through the block position carried by {@code NetworkHooks}. */
    private static Container resolve(Inventory inventory, BlockPos pos) {
        if (inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof ElectrolyserEntity electrolyser) return electrolyser;
        }
        return new SimpleContainer(ElectrolyserEntity.INVENTORY_SIZE);
    }

    public long power() {
        return ShortSync.join(this.data.get(ElectrolyserEntity.DATA_POWER_LOW), this.data.get(ElectrolyserEntity.DATA_POWER_HIGH));
    }

    public long maxPower() { return ElectrolyserEntity.MAX_POWER; }

    public int tankFill(int tank) { return this.data.get(ElectrolyserEntity.DATA_TANK_FILL + tank); }
    public int tankCapacity(int tank) { return ElectrolyserEntity.TANK_CAPACITY; }
    public int tankTypeId(int tank) { return this.data.get(ElectrolyserEntity.DATA_TANK_TYPE + tank); }
    public int progressFluid() { return this.data.get(ElectrolyserEntity.DATA_PROGRESS_FLUID); }
    public int processFluidTime() { return Math.max(1, this.data.get(ElectrolyserEntity.DATA_DURATION_FLUID)); }
    public int usageFluid() {
        return ShortSync.join(this.data.get(ElectrolyserEntity.DATA_USAGE_LOW), this.data.get(ElectrolyserEntity.DATA_USAGE_HIGH));
    }
    public boolean powerOk() { return this.data.get(ElectrolyserEntity.DATA_POWER_OK) != 0; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof ElectrolyserEntity electrolyser ? electrolyser.stillValid(player) : this.container.stillValid(player);
    }

    /**
     * {@code ContainerElectrolyserFluid.transferStackInSlot}: machine slots out, upgrades into
     * 1..3 and identifiers into 3..4. The original also routed {@code IBatteryItem} into slot 0;
     * that API is not ported, so no item takes the battery route.
     */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!this.moveItemStackTo(stack, MACHINE_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, ElectrolyserEntity.SLOT_UPGRADE_SPEED, ElectrolyserEntity.SLOT_UPGRADE_POWER + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, ElectrolyserEntity.SLOT_FLUID_ID_IN, ElectrolyserEntity.SLOT_FLUID_ID_IN + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
