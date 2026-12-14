package com.hbm.port.machine.chemfactory;

import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.BlueprintItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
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
 * Port of {@code com.hbm.inventory.container.ContainerMachineChemicalFactory}. The 32 machine slots
 * keep the original 248 x 216 coordinates: battery (224, 88), the three upgrades in a column at
 * (206, 125/143/161), and per module the template at (93, 20 + i * 22), the three solid inputs in a
 * row at (10/26/42, 20 + i * 22) and the three solid outputs in a row at (139/155/171,
 * 20 + i * 22). The player inventory uses the original offsets (26, 134) and (26, 192).
 *
 * <p>The original uses {@code SlotCraftingOutput} for the twelve solid output slots, so they refuse
 * manual placement; the port keeps that with anonymous take-only slots.</p>
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so power and maxPower are split into 15-bit words
 * with {@link ShortSync}; the 24,000 mB fills and the permille progress fit a short directly.</p>
 */
public class ChemFactoryMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public ChemFactoryMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ChemFactoryEntity.INVENTORY_SIZE),
                new SimpleContainerData(ChemFactoryEntity.DATA_COUNT), null);
    }

    public ChemFactoryMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(ChemFactoryEntity.INVENTORY_SIZE),
                new SimpleContainerData(ChemFactoryEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public ChemFactoryMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private ChemFactoryMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(ChemFactoryRegistration.menu(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof ChemFactoryEntity factory) target = factory;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, ChemFactoryEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, ChemFactoryEntity.DATA_COUNT);

        addSlot(new Slot(target, ChemFactoryEntity.SLOT_BATTERY, 224, 88));
        for (int i = 0; i < 3; i++) {
            addSlot(new Slot(target, ChemFactoryEntity.SLOT_UPGRADE_SPEED + i, 206, 125 + i * 18));
        }
        for (int module = 0; module < ChemFactoryEntity.MODULES; module++) {
            int base = ChemFactoryEntity.SLOT_BLUEPRINT + module * ChemFactoryEntity.SLOTS_PER_MODULE;
            addSlot(new Slot(target, base, 93, 20 + module * 22));
            for (int i = 0; i < 3; i++) addSlot(new Slot(target, base + 1 + i, 10 + i * 16, 20 + module * 22));
            for (int i = 0; i < 3; i++) {
                addSlot(new Slot(target, base + 4 + i, 139 + i * 16, 20 + module * 22) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 26 + col * 18, 134 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 26 + col * 18, 192));
        addDataSlots(data);
    }

    public long power() { return ShortSync.join(this.data.get(ChemFactoryEntity.DATA_POWER_LOW), this.data.get(ChemFactoryEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return ShortSync.join(this.data.get(ChemFactoryEntity.DATA_MAX_POWER_LOW), this.data.get(ChemFactoryEntity.DATA_MAX_POWER_HIGH)); }
    public int tankFill(int tank) { return this.data.get(ChemFactoryEntity.DATA_INPUT_FILL + tank); }
    public int tankTypeId(int tank) { return this.data.get(ChemFactoryEntity.DATA_INPUT_TYPE + tank); }
    public int tankCapacity(int tank) { return tank < ChemFactoryEntity.TANK_COUNT * 2 ? ChemFactoryEntity.TANK_CAPACITY : ChemFactoryEntity.COOLANT_CAPACITY; }
    public int progressPermille(int module) { return this.data.get(ChemFactoryEntity.DATA_PROGRESS + module); }
    public int recipeIndex(int module) { return this.data.get(ChemFactoryEntity.DATA_RECIPE_INDEX + module); }
    public boolean didProcess(int module) { return this.data.get(ChemFactoryEntity.DATA_DID_PROCESS + module) != 0; }
    public boolean restricted() { return this.data.get(ChemFactoryEntity.DATA_RESTRICTED) != 0; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof ChemFactoryEntity factory ? factory.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots out, blueprints/upgrades/solid inputs back in. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < ChemFactoryEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, ChemFactoryEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof BlueprintItem) {
            boolean moved = false;
            for (int module = 0; module < ChemFactoryEntity.MODULES && !moved; module++) {
                int blueprint = ChemFactoryEntity.SLOT_BLUEPRINT + module * ChemFactoryEntity.SLOTS_PER_MODULE;
                moved = this.moveItemStackTo(stack, blueprint, blueprint + 1, false);
            }
            if (!moved) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, ChemFactoryEntity.SLOT_UPGRADE_SPEED, ChemFactoryEntity.SLOT_UPGRADE_OVERDRIVE + 1, false)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            for (int module = 0; module < ChemFactoryEntity.MODULES && !moved; module++) {
                int input = ChemFactoryEntity.SLOT_ITEM_INPUT + module * ChemFactoryEntity.SLOTS_PER_MODULE;
                moved = this.moveItemStackTo(stack, input, input + 3, false);
            }
            if (!moved) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** Recipe selector buttons: 0..3 select the next recipe of a module, 4..7 the previous one. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (this.container instanceof ChemFactoryEntity factory && id >= 0 && id < ChemFactoryEntity.MODULES * 2) {
            if (id < ChemFactoryEntity.MODULES) factory.cycleRecipe(id, 1);
            else factory.cycleRecipe(id - ChemFactoryEntity.MODULES, -1);
        }
        return true;
    }
}
