package com.hbm.port.machine.turbinereformer;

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
 * Port of {@code com.hbm.inventory.container.ContainerMachineLargeTurbine}. The seven machine slots
 * keep the original coordinates: fluid ID (8, 17), empty canister out (8, 53), input canister in
 * (44, 17), emptied input canister (44, 53), battery (98, 53), output canister in (152, 17) and
 * filled output canister (152, 53). The player inventory uses the original 176 x 168 layout at
 * (8, 84) and (8, 142).
 *
 * <p>{@code SlotTakeOnly} maps to the four take-only slots; the original's plain slots stay plain.
 * 1.20 syncs {@link ContainerData} as shorts, so the 100,000,000 HE buffer and the two tank fills
 * are split into low/high 16-bit words.</p>
 */
public class LargeTurbineMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public LargeTurbineMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(LargeTurbineEntity.INVENTORY_SIZE),
                new SimpleContainerData(LargeTurbineEntity.DATA_COUNT), null);
    }

    public LargeTurbineMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(LargeTurbineEntity.INVENTORY_SIZE),
                new SimpleContainerData(LargeTurbineEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public LargeTurbineMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private LargeTurbineMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(TurbineReformerRegistration.MACHINE_LARGE_TURBINE_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof LargeTurbineEntity turbine) target = turbine;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, LargeTurbineEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, LargeTurbineEntity.DATA_COUNT);

        addSlot(new Slot(target, LargeTurbineEntity.SLOT_FLUID_ID, 8, 17));
        addSlot(takeOnly(target, LargeTurbineEntity.SLOT_INPUT_CAN_OUT, 8, 53));
        addSlot(new Slot(target, LargeTurbineEntity.SLOT_INPUT_CAN_IN, 44, 17));
        addSlot(takeOnly(target, LargeTurbineEntity.SLOT_INPUT_CAN_EMPTY, 44, 53));
        addSlot(new Slot(target, LargeTurbineEntity.SLOT_BATTERY, 98, 53));
        addSlot(new Slot(target, LargeTurbineEntity.SLOT_OUTPUT_CAN_IN, 152, 17));
        addSlot(takeOnly(target, LargeTurbineEntity.SLOT_OUTPUT_CAN_OUT, 152, 53));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    private static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    public long power() {
        return ((long) data.get(LargeTurbineEntity.DATA_POWER_HIGH) << 16) | (data.get(LargeTurbineEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public long maxPower() {
        return LargeTurbineEntity.MAX_POWER;
    }

    public int tankFill(int tank) {
        int low = data.get(LargeTurbineEntity.DATA_TANK_FILL + tank * 2);
        int high = data.get(LargeTurbineEntity.DATA_TANK_FILL + tank * 2 + 1);
        return (high << 16) | (low & 0xFFFF);
    }

    public int tankCapacity(int tank) {
        return tank == 0 ? LargeTurbineEntity.INPUT_CAPACITY : LargeTurbineEntity.OUTPUT_CAPACITY;
    }

    public int tankTypeId(int tank) {
        return data.get(LargeTurbineEntity.DATA_TANK_TYPE + tank);
    }

    public boolean isOperational() {
        return data.get(LargeTurbineEntity.DATA_OPERATIONAL) != 0;
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof LargeTurbineEntity turbine ? turbine.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots to the player inventory, then battery/input/output. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < LargeTurbineEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, LargeTurbineEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, LargeTurbineEntity.SLOT_BATTERY, LargeTurbineEntity.SLOT_BATTERY + 1, false)
                && !this.moveItemStackTo(stack, LargeTurbineEntity.SLOT_INPUT_CAN_IN, LargeTurbineEntity.SLOT_INPUT_CAN_IN + 1, false)
                && !this.moveItemStackTo(stack, LargeTurbineEntity.SLOT_OUTPUT_CAN_IN, LargeTurbineEntity.SLOT_OUTPUT_CAN_IN + 1, false)
                && !this.moveItemStackTo(stack, LargeTurbineEntity.SLOT_FLUID_ID, LargeTurbineEntity.SLOT_FLUID_ID + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
