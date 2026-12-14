package com.hbm.port.machine.annihilator;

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
 * Port of {@code com.hbm.inventory.container.ContainerForceField}: battery (26, 53), range upgrade
 * (89, 35), health upgrade (107, 35), the 176 x 168 player inventory at (8, 84) and the hotbar at
 * (8, 142).
 *
 * <p>The original used plain slots, so manual placement ignores {@code isItemValidForSlot}; that
 * quirk is kept (only automation and shift-click consult {@code canPlaceItem}). The 18 x 18 on/off
 * button is the original {@code AuxButtonPacket} id 0.</p>
 */
public class ForceFieldMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = ForceFieldEntity.INVENTORY_SIZE;
    public static final int BUTTON_TOGGLE = 0;

    private final Container container;
    private final ContainerData data;

    /** Client factory: the block position arrives in the open-screen extra data. */
    public ForceFieldMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, resolve(inventory, buffer.readBlockPos()), new SimpleContainerData(ForceFieldEntity.DATA_COUNT));
    }

    /** Server constructor. */
    public ForceFieldMenu(int id, Inventory inventory, ForceFieldEntity forceField, ContainerData data) {
        this(id, inventory, (Container) forceField, data);
    }

    private ForceFieldMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(AnnihilatorRegistration.FORCE_FIELD_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, MACHINE_SLOTS);
        checkContainerDataCount(data, ForceFieldEntity.DATA_COUNT);

        this.addSlot(new Slot(container, ForceFieldEntity.SLOT_BATTERY, 26, 53));
        this.addSlot(new Slot(container, ForceFieldEntity.SLOT_RANGE_UPGRADE, 89, 35));
        this.addSlot(new Slot(container, ForceFieldEntity.SLOT_HEALTH_UPGRADE, 107, 35));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        this.addDataSlots(data);
    }

    private static Container resolve(Inventory inventory, BlockPos pos) {
        if (inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof ForceFieldEntity forceField) return forceField;
        }
        return new SimpleContainer(MACHINE_SLOTS);
    }

    public long power() { return (this.data.get(ForceFieldEntity.DATA_POWER_LOW) & 0x7FFFL) | ((long) (this.data.get(ForceFieldEntity.DATA_POWER_HIGH) & 0x7FFF) << 15); }
    public long maxPower() { return ForceFieldEntity.MAX_POWER; }
    public int health() { return this.data.get(ForceFieldEntity.DATA_HEALTH); }
    public int maxHealth() { return this.data.get(ForceFieldEntity.DATA_MAX_HEALTH); }
    public boolean isOn() { return this.data.get(ForceFieldEntity.DATA_ON) != 0; }
    public int color() { return this.data.get(ForceFieldEntity.DATA_COLOR); }
    public int cooldown() { return this.data.get(ForceFieldEntity.DATA_COOLDOWN); }
    public int radius() { return this.data.get(ForceFieldEntity.DATA_RADIUS); }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code AuxButtonPacket} handler for the on/off button. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_TOGGLE) return false;
        if (this.container instanceof ForceFieldEntity forceField) {
            forceField.isOn = !forceField.isOn;
            forceField.setChanged();
            return true;
        }
        return false;
    }

    /** {@code transferStackInSlot}: machine contents out, player items into 1..2 first, then slot 0. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!this.moveItemStackTo(stack, MACHINE_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 1, 3, false)) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Nullable public ForceFieldEntity forceField() {
        return this.container instanceof ForceFieldEntity forceField ? forceField : null;
    }
}
