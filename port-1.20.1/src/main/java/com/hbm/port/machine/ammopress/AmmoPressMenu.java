package com.hbm.port.machine.ammopress;

import com.hbm.port.machine.ammopress.AmmoPressRecipes.Recipe;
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

/** Port of {@code ContainerMachineAmmoPress}; every slot coordinate is the original one. */
public class AmmoPressMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public AmmoPressMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(AmmoPressEntity.SLOT_COUNT), new SimpleContainerData(1), null);
    }

    public AmmoPressMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(AmmoPressEntity.SLOT_COUNT), new SimpleContainerData(1), buffer.readBlockPos());
    }

    public AmmoPressMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private AmmoPressMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(AmmoPressRegistration.AMMO_PRESS_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof AmmoPressEntity press) target = press;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, AmmoPressEntity.SLOT_COUNT);
        checkContainerDataCount(data, 1);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new Slot(target, row * 3 + column, 116 + column * 18, 18 + row * 18));
            }
        }
        addSlot(new Slot(target, AmmoPressEntity.OUTPUT_SLOT, 134, 72) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 118 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 176));
        addDataSlots(data);
    }

    public int selectedRecipe() { return data.get(0); }

    @Override public boolean stillValid(Player player) {
        return container instanceof AmmoPressEntity press ? press.stillValid(player) : container.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (container instanceof AmmoPressEntity press) {
            press.selectRecipe(id);
            return true;
        }
        return false;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index <= 9) {
            if (!moveItemStackTo(stack, 10, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            Recipe recipe = AmmoPressRecipes.get(selectedRecipe());
            if (recipe == null) return ItemStack.EMPTY;
            boolean moved = false;
            for (int i = 0; i < AmmoPressRecipes.INPUT_SLOTS; i++) {
                if (recipe.ingredient(i) == null || !recipe.ingredient(i).matches(stack)) continue;
                if (moveItemStackTo(stack, i, i + 1, false)) {
                    moved = true;
                    break;
                }
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
