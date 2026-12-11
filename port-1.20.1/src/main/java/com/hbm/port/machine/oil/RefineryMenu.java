package com.hbm.port.machine.oil;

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
 * Port of {@code com.hbm.inventory.container.ContainerMachineRefinery}. The thirteen machine slots
 * keep the original coordinates: battery (158, 108), input canister in/out (12, 90)/(12, 108),
 * heavy oil (64, 90)/(64, 108), naphtha (82, 90)/(82, 108), light oil (100, 90)/(100, 108),
 * petroleum (118, 90)/(118, 108), sulfur out (38, 90) and the fluid ID slot (38, 108). The player
 * inventory uses the original 182 x 240 layout at (11, 158) and (11, 216).
 *
 * <p>The original container uses plain {@code Slot} objects for the seven input/utility slots and
 * {@code SlotTakeOnly} for the six output slots, so manual placement is allowed in the former and
 * refused in the latter, while {@code isItemValidForSlot} only gates automation. The port keeps
 * exactly that split: plain slots and no placement in the take-only ones.</p>
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 1,000 HE and 64,000/24,000 mB values are
 * split into low/high 16-bit words instead of being truncated.</p>
 */
public class RefineryMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public RefineryMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(RefineryEntity.INVENTORY_SIZE),
                new SimpleContainerData(RefineryEntity.DATA_COUNT), null);
    }

    public RefineryMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(RefineryEntity.INVENTORY_SIZE),
                new SimpleContainerData(RefineryEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public RefineryMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private RefineryMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(RefineryRegistration.MACHINE_REFINERY_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof RefineryEntity refinery) target = refinery;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, RefineryEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, RefineryEntity.DATA_COUNT);

        addSlot(new Slot(target, RefineryEntity.SLOT_BATTERY, 158, 108));
        addSlot(new Slot(target, RefineryEntity.SLOT_INPUT_CAN_IN, 12, 90));
        addSlot(takeOnly(target, RefineryEntity.SLOT_INPUT_CAN_OUT, 12, 108));
        addSlot(new Slot(target, RefineryEntity.SLOT_HEAVY_IN, 64, 90));
        addSlot(takeOnly(target, RefineryEntity.SLOT_HEAVY_OUT, 64, 108));
        addSlot(new Slot(target, RefineryEntity.SLOT_NAPHTHA_IN, 82, 90));
        addSlot(takeOnly(target, RefineryEntity.SLOT_NAPHTHA_OUT, 82, 108));
        addSlot(new Slot(target, RefineryEntity.SLOT_LIGHT_IN, 100, 90));
        addSlot(takeOnly(target, RefineryEntity.SLOT_LIGHT_OUT, 100, 108));
        addSlot(new Slot(target, RefineryEntity.SLOT_PETROLEUM_IN, 118, 90));
        addSlot(takeOnly(target, RefineryEntity.SLOT_PETROLEUM_OUT, 118, 108));
        addSlot(takeOnly(target, RefineryEntity.SLOT_SULFUR_OUT, 38, 90));
        addSlot(new Slot(target, RefineryEntity.SLOT_FLUID_ID, 38, 108));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 11 + col * 18, 158 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 11 + col * 18, 216));
        addDataSlots(data);
    }

    /** {@code SlotTakeOnly}: the six output slots refuse placement. */
    private static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    public long power() {
        return ((long) data.get(RefineryEntity.DATA_POWER_HIGH) << 16) | (data.get(RefineryEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public long maxPower() { return RefineryEntity.MAX_POWER; }

    public int tankFill(int tank) {
        int low = data.get(RefineryEntity.DATA_TANK_FILL + tank * 2);
        int high = data.get(RefineryEntity.DATA_TANK_FILL + tank * 2 + 1);
        return (high << 16) | (low & 0xFFFF);
    }

    public int tankCapacity(int tank) {
        return tank == 0 ? RefineryEntity.INPUT_TANK_CAPACITY : RefineryEntity.OUTPUT_TANK_CAPACITY;
    }

    public int tankTypeId(int tank) { return data.get(RefineryEntity.DATA_TANK_TYPE + tank); }

    public boolean isOn() { return data.get(RefineryEntity.DATA_IS_ON) != 0; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof RefineryEntity refinery ? refinery.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots to the player inventory and back into 0/1/3/5/7/9. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < RefineryEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, RefineryEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, RefineryEntity.SLOT_BATTERY, RefineryEntity.SLOT_BATTERY + 1, false)
                && !this.moveItemStackTo(stack, RefineryEntity.SLOT_INPUT_CAN_IN, RefineryEntity.SLOT_INPUT_CAN_IN + 1, false)
                && !this.moveItemStackTo(stack, RefineryEntity.SLOT_HEAVY_IN, RefineryEntity.SLOT_HEAVY_IN + 1, false)
                && !this.moveItemStackTo(stack, RefineryEntity.SLOT_NAPHTHA_IN, RefineryEntity.SLOT_NAPHTHA_IN + 1, false)
                && !this.moveItemStackTo(stack, RefineryEntity.SLOT_LIGHT_IN, RefineryEntity.SLOT_LIGHT_IN + 1, false)
                && !this.moveItemStackTo(stack, RefineryEntity.SLOT_PETROLEUM_IN, RefineryEntity.SLOT_PETROLEUM_IN + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
