package com.hbm.port.machine.orbusprecass;

import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.BlueprintItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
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
 * Port of {@code ContainerMachinePrecAss}: 22 machine slots and the 176 x 256 player layout.
 *
 * <p>Original coordinates: battery (152, 81), blueprint (35, 126), upgrades (152, 108)/(152, 126),
 * the 3 x 3 input grid at (8, 27) and the 3 x 3 output grid at (80, 27); the player inventory sits
 * at (8, 174) and the hotbar at (8, 232). Inputs are plain slots like the original
 * {@code SlotNonRetarded}, outputs are take-only like {@code SlotCraftingOutput}.</p>
 */
public class PrecAssMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public PrecAssMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(PrecAssEntity.INVENTORY_SIZE), new SimpleContainerData(PrecAssEntity.DATA_COUNT));
    }

    public PrecAssMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(OrbusPrecassRegistration.PRECASS_MENU.get(), id);
        checkContainerSize(container, PrecAssEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, PrecAssEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, PrecAssEntity.SLOT_BATTERY, 152, 81));
        this.addSlot(new Slot(container, PrecAssEntity.SLOT_BLUEPRINT, 35, 126) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof BlueprintItem; }
        });
        this.addSlot(new Slot(container, PrecAssEntity.SLOT_UPGRADE_SPEED, 152, 108) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });
        this.addSlot(new Slot(container, PrecAssEntity.SLOT_UPGRADE_POWER, 152, 126) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof MachineUpgradeItem; }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(container, PrecAssEntity.SLOT_ITEM_INPUT + col + row * 3, 8 + col * 18, 27 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                this.addSlot(new Slot(container, PrecAssEntity.SLOT_ITEM_OUTPUT + col + row * 3, 80 + col * 18, 27 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 174 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 232));
        this.addDataSlots(data);
    }

    public long power() { return ShortSync.join(this.data.get(PrecAssEntity.DATA_POWER_LOW), this.data.get(PrecAssEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return ShortSync.join(this.data.get(PrecAssEntity.DATA_MAX_POWER_LOW), this.data.get(PrecAssEntity.DATA_MAX_POWER_HIGH)); }
    public int progressPermille() { return this.data.get(PrecAssEntity.DATA_PROGRESS); }
    public boolean didProcess() { return this.data.get(PrecAssEntity.DATA_DID_PROCESS) != 0; }
    public int recipeIndex() { return this.data.get(PrecAssEntity.DATA_RECIPE_INDEX); }
    public int availableCount() { return this.data.get(PrecAssEntity.DATA_AVAILABLE_COUNT); }
    public boolean restricted() { return this.data.get(PrecAssEntity.DATA_RESTRICTED) != 0; }
    public int inputFill() { return this.data.get(PrecAssEntity.DATA_INPUT_FILL); }
    public int inputTypeId() { return this.data.get(PrecAssEntity.DATA_INPUT_TYPE); }
    public int outputFill() { return this.data.get(PrecAssEntity.DATA_OUTPUT_FILL); }
    public int outputTypeId() { return this.data.get(PrecAssEntity.DATA_OUTPUT_TYPE); }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code transferStackInSlot}: machine slots out, blueprints/upgrades/recipe inputs back in. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();

        if (index < PrecAssEntity.INVENTORY_SIZE) {
            if (!this.moveItemStackTo(stack, PrecAssEntity.INVENTORY_SIZE, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof BlueprintItem) {
            if (!this.moveItemStackTo(stack, PrecAssEntity.SLOT_BLUEPRINT, PrecAssEntity.SLOT_BLUEPRINT + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!this.moveItemStackTo(stack, PrecAssEntity.SLOT_UPGRADE_SPEED, PrecAssEntity.SLOT_UPGRADE_POWER + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, PrecAssEntity.SLOT_ITEM_INPUT, PrecAssEntity.SLOT_ITEM_INPUT + PrecAssEntity.INPUT_COUNT, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** Recipe selector button: 0 = next, 1 = previous, sent as a vanilla container button click. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (this.container instanceof PrecAssEntity precAss) precAss.cycleRecipe(id == 0 ? 1 : -1);
        return true;
    }
}
