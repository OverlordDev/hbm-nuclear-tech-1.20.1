package com.hbm.port.machine.oreproc;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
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

/** Port of {@code ContainerCrystallizer} with the original slot coordinates. */
public class CrystallizerMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public CrystallizerMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CrystallizerEntity.INVENTORY_SIZE),
                new SimpleContainerData(CrystallizerEntity.DATA_COUNT));
    }

    public CrystallizerMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(OreProcRegistration.CRYSTALLIZER_MENU.get(), id);
        checkContainerSize(container, CrystallizerEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, CrystallizerEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, CrystallizerEntity.SLOT_INPUT, 62, 45) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(CrystallizerEntity.SLOT_INPUT, stack); }
        });
        addSlot(new Slot(container, CrystallizerEntity.SLOT_BATTERY, 152, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return BatterySlots.isBatteryItem(stack); }
        });
        addSlot(new Slot(container, CrystallizerEntity.SLOT_OUTPUT, 113, 45) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(container, CrystallizerEntity.SLOT_FLUID_IN, 17, 18));
        addSlot(new Slot(container, CrystallizerEntity.SLOT_FLUID_OUT, 17, 54) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(container, CrystallizerEntity.SLOT_UPGRADE_A, 80, 18) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });
        addSlot(new Slot(container, CrystallizerEntity.SLOT_UPGRADE_B, 98, 18) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });
        addSlot(new Slot(container, CrystallizerEntity.SLOT_FLUID_ID, 35, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 122 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 180));
        addDataSlots(data);
    }

    public long power() { return ShortSync.join(data.get(CrystallizerEntity.DATA_POWER_LOW), data.get(CrystallizerEntity.DATA_POWER_HIGH)); }
    public int progress() { return data.get(CrystallizerEntity.DATA_PROGRESS); }
    public int duration() { return Math.max(data.get(CrystallizerEntity.DATA_DURATION), 1); }
    public int tankFill() { return data.get(CrystallizerEntity.DATA_TANK_FILL); }
    public HbmFluid tankType() { return HbmFluids.fromId(data.get(CrystallizerEntity.DATA_TANK_TYPE)); }
    public boolean isOn() { return data.get(CrystallizerEntity.DATA_ON) != 0; }
    public long maxPower() { return CrystallizerEntity.MAX_POWER; }
    public int tankCapacity() { return CrystallizerEntity.TANK_CAPACITY; }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code ContainerCrystallizer.transferStackInSlot}. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < CrystallizerEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, CrystallizerEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, CrystallizerEntity.SLOT_FLUID_ID, CrystallizerEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, CrystallizerEntity.SLOT_UPGRADE_A, CrystallizerEntity.SLOT_UPGRADE_B + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, CrystallizerEntity.SLOT_INPUT, CrystallizerEntity.SLOT_INPUT + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
