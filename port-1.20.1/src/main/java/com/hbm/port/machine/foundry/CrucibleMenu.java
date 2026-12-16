package com.hbm.port.machine.foundry;

import com.hbm.port.machine.ShortSync;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerCrucible}: nine one-item input slots, player inventory, data gauges. */
public class CrucibleMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public CrucibleMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(10), new SimpleContainerData(CrucibleEntity.DATA_COUNT));
    }

    public CrucibleMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(FoundryRegistration.CRUCIBLE_MENU, id);
        checkContainerSize(container, 10);
        checkContainerDataCount(data, CrucibleEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new Slot(container, column + row * 3 + 1, 107 + column * 18, 18 + row * 18));
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 132 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 190));
        }
        addDataSlots(data);
    }

    public int progress() { return data.get(0); }
    public int heat() { return data.get(1); }
    public int recipeIndex() { return data.get(2); }
    public int recipeTotal() { return data.get(3); }
    public int wasteTotal() { return data.get(4); }
    public int recipeMaterialId() { return data.get(5); }
    public int wasteMaterialId() { return data.get(6); }

    /** Full synced {@code recipeStack}, in the original list order. */
    public List<MoltenStack> recipeStacks() {
        return decodeStacks(CrucibleEntity.DATA_RECIPE_STACKS);
    }

    /** Full synced {@code wasteStack}, in the original list order. */
    public List<MoltenStack> wasteStacks() {
        return decodeStacks(CrucibleEntity.DATA_WASTE_STACKS);
    }

    private List<MoltenStack> decodeStacks(int base) {
        List<MoltenStack> stacks = new ArrayList<>();
        for (int i = 0; i < CrucibleEntity.MAX_SYNCED_STACKS; i++) {
            int offset = base + i * CrucibleEntity.DATA_STACK_STRIDE;
            int raw = data.get(offset);
            if (raw <= 0) break;
            MoltenMaterial material = MoltenMaterials.byId(raw - 1);
            if (material == null) continue;
            int amount = ShortSync.join(data.get(offset + 1), data.get(offset + 2));
            stacks.add(new MoltenStack(material, amount));
        }
        return stacks;
    }

    public CrucibleRecipe recipe() { return CrucibleRecipes.byIndex(recipeIndex()); }

    public int materialColor(int id) {
        MoltenMaterial material = MoltenMaterials.byId(id - 1);
        return material == null ? 0x554940 : material.moltenColor();
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && container instanceof CrucibleEntity crucible) {
            crucible.cycleRecipe();
            return true;
        }
        return false;
    }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 9) {
            if (!moveItemStackTo(stack, 9, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 9, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
