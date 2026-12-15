package com.hbm.port.machine.assembly;

import com.hbm.port.machine.ShortSync;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerMachineAssemblyMachine} with the original slot coordinates. */
public class AssemblyMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public AssemblyMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(AssemblyEntity.SLOT_COUNT), new SimpleContainerData(AssemblyEntity.DATA_COUNT)); }

    public AssemblyMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(AssemblyRegistration.ASSEMBLY_MENU.get(), id);
        checkContainerSize(container, AssemblyEntity.SLOT_COUNT);
        checkContainerDataCount(data, AssemblyEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        // Battery (inert), schematic, two upgrades.
        addSlot(new Slot(container, AssemblyEntity.SLOT_BATTERY, 152, 81));
        addSlot(new Slot(container, AssemblyEntity.SLOT_BLUEPRINT, 35, 126) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(AssemblyEntity.SLOT_BLUEPRINT, stack); }
        });
        addSlot(new Slot(container, AssemblyEntity.SLOT_UPGRADE, 152, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(AssemblyEntity.SLOT_UPGRADE, stack); }
        });
        addSlot(new Slot(container, AssemblyEntity.SLOT_UPGRADE + 1, 152, 126) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(AssemblyEntity.SLOT_UPGRADE + 1, stack); }
        });
        // Twelve recipe inputs: 3 columns x 4 rows, original addSlots(assembler, 4, 8, 18, 4, 3).
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 3; column++) {
                int slot = AssemblyEntity.SLOT_INPUT + column + row * 3;
                addSlot(new Slot(container, slot, 8 + column * 18, 18 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(slot, stack); }
                });
            }
        }
        // Output, originally SlotCraftingOutput at 98,45.
        addSlot(new Slot(container, AssemblyEntity.SLOT_OUTPUT, 98, 45) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 174 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 232));
        addDataSlots(data);
    }

    /** Power and maxPower are longs split into two 15-bit words by {@link ShortSync}. */
    public long power() { return ShortSync.join(data.get(0), data.get(1)); }
    public long maxPower() { return ShortSync.join(data.get(4), data.get(5)); }
    public int progressPermille() { return data.get(2); }
    public boolean didProcess() { return data.get(3) != 0; }
    public int recipeIndex() { return data.get(6); }
    public int availableCount() { return data.get(7); }
    public int inputTankFill() { return data.get(AssemblyEntity.DATA_INPUT_FILL); }
    public int inputTankTypeId() { return data.get(AssemblyEntity.DATA_INPUT_TYPE); }
    public int outputTankFill() { return data.get(AssemblyEntity.DATA_OUTPUT_FILL); }
    public int outputTankTypeId() { return data.get(AssemblyEntity.DATA_OUTPUT_TYPE); }
    public int rawData(int index) { return data.get(index); }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    /** Original ContainerMachineAssemblyMachine.transferStackInSlot. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < AssemblyEntity.SLOT_COUNT) {
            if (!moveItemStackTo(stack, AssemblyEntity.SLOT_COUNT, slots.size(), true)) return ItemStack.EMPTY;
            slot.onQuickCraft(stack, original);
        } else if (stack.getItem() instanceof BlueprintItem) {
            if (!moveItemStackTo(stack, AssemblyEntity.SLOT_BLUEPRINT, AssemblyEntity.SLOT_BLUEPRINT + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!moveItemStackTo(stack, AssemblyEntity.SLOT_UPGRADE, AssemblyEntity.SLOT_UPGRADE + 2, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, AssemblyEntity.SLOT_INPUT, AssemblyEntity.SLOT_OUTPUT, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** Recipe selector button: 0 = next, 1 = previous, sent as a vanilla container button click. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (container instanceof AssemblyEntity entity) entity.cycleRecipe(id == 0 ? 1 : -1);
        return true;
    }
}
