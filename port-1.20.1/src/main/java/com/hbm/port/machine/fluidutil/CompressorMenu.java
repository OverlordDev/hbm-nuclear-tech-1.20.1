package com.hbm.port.machine.fluidutil;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
 * Port of {@code com.hbm.inventory.container.ContainerCompressor}. The four machine slots keep the
 * original coordinates: fluid identifier (17, 72), battery (152, 72), upgrade A (52, 72) and
 * upgrade B (70, 72); the player rows stay at (8, 122) and (8, 180) in the original 176 x 204
 * layout.
 *
 * <p>The original {@code NBTControlPacket} carrying {@code compression} is replaced by the menu
 * button channel: {@link #clickMenuButton(Player, int)} forwards ids 0..4 to
 * {@link CompressorEntity#setCompression(int)}, exactly the five buttons drawn by the GUI.</p>
 */
public class CompressorMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public CompressorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CompressorEntity.INVENTORY_SIZE),
                new SimpleContainerData(CompressorEntity.DATA_COUNT));
    }

    public CompressorMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(FluidUtilRegistration.COMPRESSOR_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, CompressorEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, CompressorEntity.DATA_COUNT);

        addSlot(new Slot(container, CompressorEntity.SLOT_FLUID_ID, 17, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });
        addSlot(new Slot(container, CompressorEntity.SLOT_BATTERY, 152, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });
        addSlot(new Slot(container, CompressorEntity.SLOT_UPGRADE_A, 52, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });
        addSlot(new Slot(container, CompressorEntity.SLOT_UPGRADE_B, 70, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    public long power() {
        return ShortSync.join(this.data.get(CompressorEntity.DATA_POWER_LOW), this.data.get(CompressorEntity.DATA_POWER_HIGH));
    }

    public int progress() { return this.data.get(CompressorEntity.DATA_PROGRESS); }
    public int processTime() { return Math.max(this.data.get(CompressorEntity.DATA_PROCESS_TIME), 1); }
    public int powerRequirement() { return this.data.get(CompressorEntity.DATA_POWER_REQUIREMENT); }
    public int tankFill(int index) { return this.data.get(index == 0 ? CompressorEntity.DATA_TANK_0_FILL : CompressorEntity.DATA_TANK_1_FILL); }
    public int tankTypeId(int index) { return this.data.get(index == 0 ? CompressorEntity.DATA_TANK_0_TYPE : CompressorEntity.DATA_TANK_1_TYPE); }
    public int tankPressure(int index) { return this.data.get(index == 0 ? CompressorEntity.DATA_TANK_0_PRESSURE : CompressorEntity.DATA_TANK_1_PRESSURE); }
    public boolean isOn() { return this.data.get(CompressorEntity.DATA_IS_ON) != 0; }
    public long maxPower() { return CompressorEntity.MAX_POWER; }
    public int tankCapacity() { return CompressorEntity.TANK_CAPACITY; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof CompressorEntity compressor ? compressor.stillValid(player) : this.container.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof CompressorEntity compressor) || !compressor.stillValid(player)) return false;
        return compressor.setCompression(id);
    }

    /** {@code ContainerCompressor.transferStackInSlot}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < CompressorEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, CompressorEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, CompressorEntity.SLOT_FLUID_ID, CompressorEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, CompressorEntity.SLOT_UPGRADE_A, CompressorEntity.SLOT_UPGRADE_B + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
