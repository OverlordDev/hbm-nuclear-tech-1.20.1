package com.hbm.port.machine.powergen;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Combustible;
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
 * Port of {@code com.hbm.inventory.container.ContainerCombustionEngine}. The five machine slots
 * keep the original coordinates: fluid container in/out at (17, 17)/(17, 53), the piston set at
 * (88, 71), the battery at (143, 71) and the fluid identifier at (35, 71). The player inventory is
 * the original 176 x 203 layout at (8, 121) and (8, 179).
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so the 2,500,000 HE and 24,000 mB values are split
 * into low/high 16-bit words instead of being truncated.</p>
 *
 * <p>The two button channels replace the original {@code NBTControlPacket} payloads: id 0 is the
 * {@code "turnOn"} toggle, ids 1..31 set the throttle ({@code "setting"}) to {@code id - 1}. The
 * server menu forwards them to {@link CombustionEngineEntity#handleButton(int)}.</p>
 */
public class CombustionEngineMenu extends AbstractContainerMenu {
    public static final int BUTTON_TOGGLE = 0;
    public static final int BUTTON_THROTTLE_BASE = 1;

    private final Container container;
    private final ContainerData data;

    public CombustionEngineMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(CombustionEngineEntity.INVENTORY_SIZE),
                new SimpleContainerData(CombustionEngineEntity.DATA_COUNT));
    }

    public CombustionEngineMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, CombustionEngineEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, CombustionEngineEntity.DATA_COUNT);

        addSlot(new Slot(container, CombustionEngineEntity.SLOT_FLUID_IN, 17, 17));
        addSlot(new Slot(container, CombustionEngineEntity.SLOT_FLUID_OUT, 17, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(container, CombustionEngineEntity.SLOT_PISTON, 88, 71));
        addSlot(new Slot(container, CombustionEngineEntity.SLOT_BATTERY, 143, 71));
        addSlot(new Slot(container, CombustionEngineEntity.SLOT_FLUID_ID, 35, 71));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 121 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 179));
        addDataSlots(data);
    }

    public long power() {
        return ((long) data.get(CombustionEngineEntity.DATA_POWER_HIGH) << 16)
                | (data.get(CombustionEngineEntity.DATA_POWER_LOW) & 0xFFFFL);
    }

    public int tankFill() {
        return (data.get(CombustionEngineEntity.DATA_FILL_HIGH) << 16)
                | (data.get(CombustionEngineEntity.DATA_FILL_LOW) & 0xFFFF);
    }

    public int tankCapacity() { return CombustionEngineEntity.TANK_CAPACITY; }
    public int tankTypeId() { return data.get(CombustionEngineEntity.DATA_TANK_TYPE); }
    public boolean isOn() { return data.get(CombustionEngineEntity.DATA_IS_ON) != 0; }
    public int setting() { return data.get(CombustionEngineEntity.DATA_SETTING); }
    public int tenth() { return data.get(CombustionEngineEntity.DATA_TENTH); }

    /** {@code slots[2].getItemDamage()} of the original GUI, or -1 when no piston is inserted. */
    public int piston() { return data.get(CombustionEngineEntity.DATA_PISTON); }

    /** {@code FT_Combustible.getCombustionEnergy()} of the synced tank type, 0 when not a fuel. */
    public long energyOfTank() {
        FT_Combustible trait = HbmFluids.fromId(this.tankTypeId()).getTrait(FT_Combustible.class);
        return trait == null ? 0L : trait.getCombustionEnergy();
    }

    /** The synced piston's efficiency for the synced fuel grade, 0 when either is missing. */
    public double pistonEfficiency() {
        int index = this.piston();
        FT_Combustible trait = HbmFluids.fromId(this.tankTypeId()).getTrait(FT_Combustible.class);
        if (index < 0 || index >= ItemPistonSet.PistonType.values().length || trait == null) return 0.0D;
        return ItemPistonSet.PistonType.values()[index].efficiency(trait.getGrade());
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof CombustionEngineEntity engine ? engine.stillValid(player) : this.container.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof CombustionEngineEntity engine) || !engine.stillValid(player)) return false;
        return engine.handleButton(id);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < CombustionEngineEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, CombustionEngineEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemPistonSet) {
            if (!this.moveItemStackTo(stack, CombustionEngineEntity.SLOT_PISTON, CombustionEngineEntity.SLOT_PISTON + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, CombustionEngineEntity.SLOT_FLUID_ID, CombustionEngineEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, CombustionEngineEntity.SLOT_FLUID_IN, CombustionEngineEntity.SLOT_FLUID_IN + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
