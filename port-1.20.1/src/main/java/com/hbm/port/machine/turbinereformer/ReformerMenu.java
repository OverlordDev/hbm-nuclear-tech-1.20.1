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
 * Port of {@code com.hbm.inventory.container.ContainerMachineCatalyticReformer}. The eleven machine
 * slots keep the original coordinates: battery (17, 90), input canister in/out (35, 90)/(35, 108),
 * reformate (107, 90)/(107, 108), gas (125, 90)/(125, 108), hydrogen (143, 90)/(143, 108), fluid ID
 * (17, 108) and the catalyst (71, 36). The player inventory uses the original 176 x 238 layout at
 * (8, 156) and (8, 214).
 *
 * <p>The four output slots are the original {@code SlotTakeOnly}; the seven utility slots stay
 * plain. 1.20 syncs {@link ContainerData} as shorts, so the 1,000,000 HE buffer and the tank fills
 * are split into low/high 16-bit words.</p>
 */
public class ReformerMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public ReformerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ReformerEntity.INVENTORY_SIZE),
                new SimpleContainerData(ReformerEntity.DATA_COUNT), null);
    }

    public ReformerMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(ReformerEntity.INVENTORY_SIZE),
                new SimpleContainerData(ReformerEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public ReformerMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private ReformerMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof ReformerEntity reformer) target = reformer;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, ReformerEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, ReformerEntity.DATA_COUNT);

        addSlot(new Slot(target, ReformerEntity.SLOT_BATTERY, 17, 90));
        addSlot(new Slot(target, ReformerEntity.SLOT_INPUT_CAN_IN, 35, 90));
        addSlot(takeOnly(target, ReformerEntity.SLOT_INPUT_CAN_OUT, 35, 108));
        addSlot(new Slot(target, ReformerEntity.SLOT_REFORMATE_IN, 107, 90));
        addSlot(takeOnly(target, ReformerEntity.SLOT_REFORMATE_OUT, 107, 108));
        addSlot(new Slot(target, ReformerEntity.SLOT_GAS_IN, 125, 90));
        addSlot(takeOnly(target, ReformerEntity.SLOT_GAS_OUT, 125, 108));
        addSlot(new Slot(target, ReformerEntity.SLOT_HYDROGEN_IN, 143, 90));
        addSlot(takeOnly(target, ReformerEntity.SLOT_HYDROGEN_OUT, 143, 108));
        addSlot(new Slot(target, ReformerEntity.SLOT_FLUID_ID, 17, 108));
        addSlot(new Slot(target, ReformerEntity.SLOT_CATALYST, 71, 36));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 156 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 214));
        addDataSlots(data);
    }

    private static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    public long power() {
        return ((long) data.get(ReformerEntity.DATA_POWER_HIGH) << 16) | (data.get(ReformerEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public long maxPower() {
        return ReformerEntity.MAX_POWER;
    }

    public int tankFill(int tank) {
        int low = data.get(ReformerEntity.DATA_TANK_FILL + tank * 2);
        int high = data.get(ReformerEntity.DATA_TANK_FILL + tank * 2 + 1);
        return (high << 16) | (low & 0xFFFF);
    }

    public int tankCapacity(int tank) {
        return tank == 0 ? ReformerEntity.INPUT_CAPACITY : ReformerEntity.OUTPUT_CAPACITY;
    }

    public int tankTypeId(int tank) {
        return data.get(ReformerEntity.DATA_TANK_TYPE + tank);
    }

    public boolean isActive() {
        return data.get(ReformerEntity.DATA_ACTIVE) != 0;
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof ReformerEntity reformer ? reformer.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots to the player inventory, then battery/input/catalyst. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < ReformerEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, ReformerEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, ReformerEntity.SLOT_BATTERY, ReformerEntity.SLOT_BATTERY + 1, false)
                && !this.moveItemStackTo(stack, ReformerEntity.SLOT_CATALYST, ReformerEntity.SLOT_CATALYST + 1, false)
                && !this.moveItemStackTo(stack, ReformerEntity.SLOT_FLUID_ID, ReformerEntity.SLOT_FLUID_ID + 1, false)
                && !this.moveItemStackTo(stack, ReformerEntity.SLOT_INPUT_CAN_IN, ReformerEntity.SLOT_INPUT_CAN_IN + 1, false)
                && !this.moveItemStackTo(stack, ReformerEntity.SLOT_REFORMATE_IN, ReformerEntity.SLOT_REFORMATE_IN + 1, false)
                && !this.moveItemStackTo(stack, ReformerEntity.SLOT_GAS_IN, ReformerEntity.SLOT_GAS_IN + 1, false)
                && !this.moveItemStackTo(stack, ReformerEntity.SLOT_HYDROGEN_IN, ReformerEntity.SLOT_HYDROGEN_IN + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
