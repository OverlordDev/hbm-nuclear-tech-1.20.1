package com.hbm.port.machine.chemical;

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
 * Port of {@code com.hbm.inventory.container.ContainerMachineChemicalPlant}. The 22 machine slots
 * keep the original coordinates: battery (152, 81), schematic (35, 126), the two upgrades
 * (152, 108)/(152, 126), solid inputs (8/26/44, 99), solid outputs (80/98/116, 99), fluid input
 * cans (8/26/44, 54), emptied cans (8/26/44, 72), fluid output cans (80/98/116, 54) and filled cans
 * (80/98/116, 72). The player inventory uses the original 176 x 256 layout at (8, 174) and
 * (8, 232).
 *
 * <p>The original uses plain {@code Slot} objects for the twelve input/utility slots,
 * {@code SlotCraftingOutput} for the three solid outputs and {@code SlotTakeOnly} for the six
 * emptied/filled can slots, so manual placement is allowed in the former and refused in the
 * latter. The port keeps exactly that split.</p>
 *
 * <p>1.20 syncs {@link ContainerData} as shorts, so power and maxPower are split into 15-bit words
 * with {@link ShortSync}; the 24,000 mB fills and the permille progress fit a short directly.</p>
 */
public class ChemicalPlantMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public ChemicalPlantMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ChemicalPlantEntity.INVENTORY_SIZE),
                new SimpleContainerData(ChemicalPlantEntity.DATA_COUNT), null);
    }

    public ChemicalPlantMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(ChemicalPlantEntity.INVENTORY_SIZE),
                new SimpleContainerData(ChemicalPlantEntity.DATA_COUNT), buffer.readBlockPos());
    }

    public ChemicalPlantMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private ChemicalPlantMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof ChemicalPlantEntity chemicalPlant) target = chemicalPlant;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, ChemicalPlantEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, ChemicalPlantEntity.DATA_COUNT);

        addSlot(new Slot(target, ChemicalPlantEntity.SLOT_BATTERY, 152, 81));
        addSlot(new Slot(target, ChemicalPlantEntity.SLOT_BLUEPRINT, 35, 126));
        addSlot(new Slot(target, ChemicalPlantEntity.SLOT_UPGRADE_SPEED, 152, 108));
        addSlot(new Slot(target, ChemicalPlantEntity.SLOT_UPGRADE_POWER, 152, 126));
        addRow(target, ChemicalPlantEntity.SLOT_ITEM_INPUT, 8, 99, false);
        addRow(target, ChemicalPlantEntity.SLOT_ITEM_OUTPUT, 80, 99, true);
        addRow(target, ChemicalPlantEntity.SLOT_FLUID_INPUT, 8, 54, false);
        addRow(target, ChemicalPlantEntity.SLOT_FLUID_INPUT_OUT, 8, 72, true);
        addRow(target, ChemicalPlantEntity.SLOT_FLUID_OUTPUT, 80, 54, false);
        addRow(target, ChemicalPlantEntity.SLOT_FLUID_OUTPUT_OUT, 80, 72, true);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 174 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 232));
        addDataSlots(data);
    }

    /** One horizontal row of three slots, the original {@code addSlots(..., 1, 3)} layout. */
    private void addRow(Container container, int from, int x, int y, boolean takeOnly) {
        for (int col = 0; col < 3; col++) {
            int slot = from + col;
            int slotX = x + col * 18;
            if (takeOnly) {
                addSlot(new Slot(container, slot, slotX, y) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            } else {
                addSlot(new Slot(container, slot, slotX, y));
            }
        }
    }

    public long power() { return ShortSync.join(this.data.get(ChemicalPlantEntity.DATA_POWER_LOW), this.data.get(ChemicalPlantEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return ShortSync.join(this.data.get(ChemicalPlantEntity.DATA_MAX_POWER_LOW), this.data.get(ChemicalPlantEntity.DATA_MAX_POWER_HIGH)); }
    public int tankFill(int tank) { return this.data.get(ChemicalPlantEntity.DATA_TANK_FILL + tank); }
    public int tankCapacity(int tank) { return ChemicalPlantEntity.TANK_CAPACITY; }
    public int tankTypeId(int tank) { return this.data.get(ChemicalPlantEntity.DATA_TANK_TYPE + tank); }
    public int progressPermille() { return this.data.get(ChemicalPlantEntity.DATA_PROGRESS); }
    public boolean didProcess() { return this.data.get(ChemicalPlantEntity.DATA_DID_PROCESS) != 0; }
    public int recipeIndex() { return this.data.get(ChemicalPlantEntity.DATA_RECIPE_INDEX); }
    public int availableCount() { return this.data.get(ChemicalPlantEntity.DATA_AVAILABLE_COUNT); }
    public boolean restricted() { return this.data.get(ChemicalPlantEntity.DATA_RESTRICTED) != 0; }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof ChemicalPlantEntity chemicalPlant ? chemicalPlant.stillValid(player) : this.container.stillValid(player);
    }

    /** {@code transferStackInSlot}: machine slots out, blueprints/upgrades/solid inputs back in. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < ChemicalPlantEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, ChemicalPlantEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof BlueprintItem) {
            if (!this.moveItemStackTo(stack, ChemicalPlantEntity.SLOT_BLUEPRINT, ChemicalPlantEntity.SLOT_BLUEPRINT + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, ChemicalPlantEntity.SLOT_UPGRADE_SPEED, ChemicalPlantEntity.SLOT_UPGRADE_POWER + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, ChemicalPlantEntity.SLOT_ITEM_INPUT, ChemicalPlantEntity.SLOT_ITEM_INPUT + 3, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** Recipe selector button: 0 = next, 1 = previous, sent as a vanilla container button click. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (this.container instanceof ChemicalPlantEntity chemicalPlant) chemicalPlant.cycleRecipe(id == 0 ? 1 : -1);
        return true;
    }
}
