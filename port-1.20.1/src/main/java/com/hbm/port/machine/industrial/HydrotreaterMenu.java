package com.hbm.port.machine.industrial;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
 * Port of {@code com.hbm.inventory.container.ContainerMachineHydrotreater}. The eleven machine
 * slots keep the original coordinates: battery (17, 90), oil canister in/out (35, 90)/(35, 108),
 * the two deprecated hydrogen canister slots (53, 90)/(53, 108), desulfated oil in/out
 * (125, 90)/(125, 108), sour gas in/out (143, 90)/(143, 108), the fluid identifier (17, 108) and
 * the catalyst (89, 36). The player inventory uses the original 176 x 238 layout at (8, 156) and
 * (8, 214).
 *
 * <p>The original uses plain {@code Slot} objects for the input/utility slots,
 * {@code SlotTakeOnly} for the three output slots and {@code SlotDeprecated} for the two hydrogen
 * canister slots. The port keeps exactly that split: plain slots, no placement in the take-only
 * ones, and inactive slots for the deprecated pair (they can hold legacy items but cannot be
 * interacted with).</p>
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 1,000,000 HE and 64,000/24,000 mB values
 * are split into low/high 16-bit words instead of being truncated.</p>
 */
public class HydrotreaterMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public HydrotreaterMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(HydrotreaterEntity.INVENTORY_SIZE),
                new SimpleContainerData(HydrotreaterEntity.DATA_COUNT), null);
    }

    public HydrotreaterMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(HydrotreaterEntity.INVENTORY_SIZE),
                new SimpleContainerData(HydrotreaterEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public HydrotreaterMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private HydrotreaterMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(IndustrialRegistration.MACHINE_HYDROTREATER_MENU, id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof HydrotreaterEntity hydrotreater) target = hydrotreater;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, HydrotreaterEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, HydrotreaterEntity.DATA_COUNT);

        addSlot(new Slot(target, HydrotreaterEntity.SLOT_BATTERY, 17, 90));
        addSlot(new Slot(target, HydrotreaterEntity.SLOT_INPUT_CAN_IN, 35, 90));
        addSlot(takeOnly(target, HydrotreaterEntity.SLOT_INPUT_CAN_OUT, 35, 108));
        addSlot(deprecated(target, HydrotreaterEntity.SLOT_HYDROGEN_CAN_IN, 53, 90));
        addSlot(deprecated(target, HydrotreaterEntity.SLOT_HYDROGEN_CAN_OUT, 53, 108));
        addSlot(new Slot(target, HydrotreaterEntity.SLOT_OUTPUT_CAN_IN, 125, 90));
        addSlot(takeOnly(target, HydrotreaterEntity.SLOT_OUTPUT_CAN_OUT, 125, 108));
        addSlot(new Slot(target, HydrotreaterEntity.SLOT_SOURGAS_CAN_IN, 143, 90));
        addSlot(takeOnly(target, HydrotreaterEntity.SLOT_SOURGAS_CAN_OUT, 143, 108));
        addSlot(new Slot(target, HydrotreaterEntity.SLOT_FLUID_ID, 17, 108));
        addSlot(new Slot(target, HydrotreaterEntity.SLOT_CATALYST, 89, 36));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 156 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 214));
        addDataSlots(data);
    }

    /** {@code SlotTakeOnly}: the three output slots refuse placement. */
    private static Slot takeOnly(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        };
    }

    /** {@code SlotDeprecated}: legacy items stay but the slot cannot be interacted with. */
    private static Slot deprecated(Container container, int slot, int x, int y) {
        return new Slot(container, slot, x, y) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean isActive() { return false; }
        };
    }

    public long power() {
        return ((long) data.get(HydrotreaterEntity.DATA_POWER_HIGH) << 16) | (data.get(HydrotreaterEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public long maxPower() { return HydrotreaterEntity.MAX_POWER; }

    public int tankFill(int tank) {
        int low = data.get(HydrotreaterEntity.DATA_TANK_FILL + tank * 2);
        int high = data.get(HydrotreaterEntity.DATA_TANK_FILL + tank * 2 + 1);
        return (high << 16) | (low & 0xFFFF);
    }

    public int tankCapacity(int tank) {
        if (tank == 0) return HydrotreaterEntity.INPUT_CAPACITY;
        if (tank == 1) return HydrotreaterEntity.HYDROGEN_CAPACITY;
        return HydrotreaterEntity.OUTPUT_CAPACITY;
    }

    public int tankTypeId(int tank) { return data.get(HydrotreaterEntity.DATA_TANK_TYPE + tank); }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof HydrotreaterEntity hydrotreater ? hydrotreater.stillValid(player)
                : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots to the player inventory and back into 0/1/3/5/7/9/10. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < HydrotreaterEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, HydrotreaterEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof IBatteryItem) {
            if (!this.moveItemStackTo(stack, HydrotreaterEntity.SLOT_BATTERY, HydrotreaterEntity.SLOT_BATTERY + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, HydrotreaterEntity.SLOT_FLUID_ID, HydrotreaterEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (stack.is(IndustrialRegistration.catalyticConverter())) {
            if (!this.moveItemStackTo(stack, HydrotreaterEntity.SLOT_CATALYST, HydrotreaterEntity.SLOT_CATALYST + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, HydrotreaterEntity.SLOT_INPUT_CAN_IN, HydrotreaterEntity.SLOT_INPUT_CAN_IN + 1, false)
                && !this.moveItemStackTo(stack, HydrotreaterEntity.SLOT_HYDROGEN_CAN_IN, HydrotreaterEntity.SLOT_HYDROGEN_CAN_IN + 1, false)
                && !this.moveItemStackTo(stack, HydrotreaterEntity.SLOT_OUTPUT_CAN_IN, HydrotreaterEntity.SLOT_OUTPUT_CAN_IN + 1, false)
                && !this.moveItemStackTo(stack, HydrotreaterEntity.SLOT_SOURGAS_CAN_IN, HydrotreaterEntity.SLOT_SOURGAS_CAN_IN + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
