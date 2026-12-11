package com.hbm.port.machine.anvil;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.container.ContainerAnvil}. Slot coordinates, the
 * 8-slot hidden input buffer, output pickup consumption and shift-transfer behavior
 * are taken from the original. The tier is server-authoritative and is written into
 * the menu-open packet.
 */
public class AnvilMenu extends AbstractContainerMenu {
    public final int tier;
    public final Container input;
    public final Container output;

    public AnvilMenu(int id, Inventory inventory) {
        this(id, inventory, 1);
    }

    public AnvilMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, inventory, data.readVarInt());
    }

    public AnvilMenu(int id, Inventory inventory, int tier) {
        super(AnvilRegistration.ANVIL_MENU.get(), id);
        this.tier = tier;
        this.input = new SimpleContainer(8) {
            @Override public void setChanged() {
                super.setChanged();
                AnvilMenu.this.updateSmithing();
            }
        };
        this.output = new SimpleContainer(1);

        this.addSlot(new SmithingSlot(this.input, 0, 17, 27));
        this.addSlot(new SmithingSlot(this.input, 1, 53, 27));
        this.addSlot(new Slot(this.output, 0, 89, 27) {
            @Override public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override public void onTake(Player player, ItemStack stack) {
                super.onTake(player, stack);
                AnvilMenu.this.consumeSmithing();
            }
        });

        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 9; j++) {
                this.addSlot(new Slot(inventory, j + i * 9 + 9, 8 + j * 18, 84 + i * 18 + 56));
            }
        }
        for (int i = 0; i < 9; i++) {
            this.addSlot(new Slot(inventory, i, 8 + i * 18, 142 + 56));
        }

        this.updateSmithing();
    }

    @Override public boolean stillValid(Player player) {
        return true;
    }

    @Override public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == this.input) this.updateSmithing();
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);

        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();

            if (index == 2) {
                if (!this.moveItemStackTo(stack, 3, this.slots.size(), true)) return ItemStack.EMPTY;
                slot.onQuickCraft(stack, result);
            } else if (index <= 1) {
                if (!this.moveItemStackTo(stack, 3, this.slots.size(), true)) return ItemStack.EMPTY;
                slot.onTake(player, stack);
            } else {
                if (!this.moveItemStackTo(stack, 0, 2, false)) return ItemStack.EMPTY;
            }

            if (stack.isEmpty()) {
                slot.set(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }

            slot.onTake(player, stack);
        }

        return result;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide) {
            for (int i = 0; i < this.input.getContainerSize(); i++) {
                ItemStack stack = this.input.removeItemNoUpdate(i);
                if (!stack.isEmpty()) player.drop(stack, false);
            }
        }
    }

    /** Called when the output slot is picked up, exactly like ContainerAnvil's output slot. */
    public void consumeSmithing() {
        ItemStack left = this.input.getItem(0);
        ItemStack right = this.input.getItem(1);
        if (left.isEmpty() || right.isEmpty()) return;

        for (AnvilSmithingRecipe recipe : AnvilRecipes.getSmithing()) {
            int mirrored = recipe.matchesInt(left, right);
            if (mirrored != -1) {
                this.input.removeItem(0, recipe.amountConsumed(0, mirrored == 1));
                this.input.removeItem(1, recipe.amountConsumed(1, mirrored == 1));
                this.updateSmithing();
                return;
            }
        }
    }

    public void updateSmithing() {
        ItemStack left = this.input.getItem(0);
        ItemStack right = this.input.getItem(1);

        if (left.isEmpty() || right.isEmpty()) {
            this.output.setItem(0, ItemStack.EMPTY);
            return;
        }

        for (AnvilSmithingRecipe recipe : AnvilRecipes.getSmithing()) {
            if (recipe.matches(left, right) && recipe.tier <= this.tier) {
                this.output.setItem(0, recipe.getOutput(left, right));
                return;
            }
        }

        this.output.setItem(0, ItemStack.EMPTY);
    }

    /** Original ContainerAnvil.SmithingSlot. */
    public class SmithingSlot extends Slot {
        public SmithingSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override public void onTake(Player player, ItemStack stack) {
            super.onTake(player, stack);
            AnvilMenu.this.updateSmithing();
        }
    }
}
