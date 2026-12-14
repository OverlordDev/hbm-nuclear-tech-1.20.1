package com.hbm.port.machine.cyclotron;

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
 * Port of {@code com.hbm.inventory.container.ContainerMachinePUREX}. The 13 machine slots keep the
 * original coordinates: battery (152, 81), blueprint (35, 126), upgrades (152, 108)/(152, 126),
 * the three item inputs at (8/26/44, 90) and the six item outputs at the original
 * {@code addOutputSlots(..., 7, 80, 36, 3, 2)} grid (80/98, 36/54/72). The player inventory uses
 * the original 176 x 256 layout at (8, 174) and (8, 232).
 *
 * <p>{@code SlotNonRetarded} maps to a plain {@link Slot}, the six {@code SlotCraftingOutput}
 * entries to take-only slots. 1.20 syncs {@link ContainerData} as shorts, so power and maxPower are
 * split into 15-bit words.</p>
 */
public class PurexMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = PurexEntity.INVENTORY_SIZE;

    private final Container container;
    private final ContainerData data;

    public PurexMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(MACHINE_SLOTS), new SimpleContainerData(PurexEntity.DATA_COUNT));
    }

    public PurexMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(CyclotronRegistration.MACHINE_PUREX_MENU.get(), id);
        checkContainerSize(container, MACHINE_SLOTS);
        checkContainerDataCount(data, PurexEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        addSlot(new Slot(container, PurexEntity.SLOT_BATTERY, 152, 81) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(PurexEntity.SLOT_BATTERY, stack); }
        });
        addSlot(new Slot(container, PurexEntity.SLOT_BLUEPRINT, 35, 126) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(PurexEntity.SLOT_BLUEPRINT, stack); }
        });
        for (int i = 0; i < 2; i++) {
            int slot = PurexEntity.SLOT_UPGRADE_SPEED + i;
            addSlot(new Slot(container, slot, 152, 108 + i * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(slot, stack); }
            });
        }
        for (int col = 0; col < 3; col++) {
            int slot = PurexEntity.SLOT_ITEM_INPUT + col;
            addSlot(new Slot(container, slot, 8 + col * 18, 90) {
                @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(slot, stack); }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                addSlot(new Slot(container, PurexEntity.SLOT_ITEM_OUTPUT + col + row * 2, 80 + col * 18, 36 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 174 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 232));
        addDataSlots(data);
    }

    public long power() { return ShortSync.join(data.get(PurexEntity.DATA_POWER_LOW), data.get(PurexEntity.DATA_POWER_HIGH)); }
    public long maxPower() { return ShortSync.join(data.get(PurexEntity.DATA_MAX_POWER_LOW), data.get(PurexEntity.DATA_MAX_POWER_HIGH)); }
    public int tankFill(int tank) { return data.get(PurexEntity.DATA_TANK_FILL + tank); }
    public int tankTypeId(int tank) { return data.get(PurexEntity.DATA_TANK_TYPE + tank); }
    public int tankCapacity(int tank) { return PurexEntity.TANK_CAPACITY; }
    public int progressPermille() { return data.get(PurexEntity.DATA_PROGRESS); }
    public boolean didProcess() { return data.get(PurexEntity.DATA_DID_PROCESS) != 0; }
    public int recipeIndex() { return data.get(PurexEntity.DATA_RECIPE_INDEX); }
    public int availableCount() { return data.get(PurexEntity.DATA_AVAILABLE_COUNT); }
    public boolean restricted() { return data.get(PurexEntity.DATA_RESTRICTED) != 0; }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    /** {@code transferStackInSlot}: machine slots out, battery/blueprint/upgrades/inputs back in. */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, MACHINE_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof BlueprintItem) {
            if (!moveItemStackTo(stack, PurexEntity.SLOT_BLUEPRINT, PurexEntity.SLOT_BLUEPRINT + 1, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof MachineUpgradeItem) {
            if (!moveItemStackTo(stack, PurexEntity.SLOT_UPGRADE_SPEED, PurexEntity.SLOT_UPGRADE_POWER + 1, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, PurexEntity.SLOT_ITEM_INPUT, PurexEntity.SLOT_ITEM_INPUT + 3, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** Recipe selector button: 0 = next, 1 = previous, sent as a vanilla container button click. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (this.container instanceof PurexEntity purex) purex.cycleRecipe(id == 0 ? 1 : -1);
        return true;
    }
}
