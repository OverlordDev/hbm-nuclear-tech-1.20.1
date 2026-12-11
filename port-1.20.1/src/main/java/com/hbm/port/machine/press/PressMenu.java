package com.hbm.port.machine.press;

import com.hbm.port.item.ItemStamp;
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
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.ForgeHooks;

/** Port of ContainerMachinePress; slot coordinates are taken from the original container. */
public class PressMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public PressMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(13), new SimpleContainerData(3), null);
    }

    public PressMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(13), new SimpleContainerData(3), buffer.readBlockPos());
    }

    public PressMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private PressMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(PressRegistration.PRESS_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof PressEntity press) target = press;
        }
        final Container resolved = target;
        this.container = resolved;
        this.data = data;
        checkContainerSize(resolved, 13);
        checkContainerDataCount(data, 3);
        addSlot(new Slot(resolved, 0, 26, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0; }
        });
        addSlot(new Slot(resolved, 1, 80, 17) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemStamp; }
        });
        addSlot(new Slot(resolved, 2, 80, 53) {
            @Override public boolean mayPlace(ItemStack stack) { return PressRecipes.hasRecipe(stack, resolved.getItem(1)); }
        });
        addSlot(new Slot(resolved, 3, 140, 35) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int i = 0; i < 9; i++) addSlot(new Slot(resolved, 4 + i, 8 + i * 18, 84));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 132 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 190));
        addDataSlots(data);
    }

    public int speed() { return data.get(0); }
    public int burnTime() { return data.get(1); }
    public int press() { return data.get(2); }
    public double renderPress() { return container instanceof PressEntity press ? press.renderPress : data.get(2); }

    @Override public boolean stillValid(Player player) {
        return container instanceof PressEntity press ? press.stillValid(player) : container.stillValid(player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index <= 12) {
            if (!moveItemStackTo(stack, 13, slots.size(), true)) return ItemStack.EMPTY;
        } else if (ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0) {
            if (!moveItemStackTo(stack, 0, 1, false) && !moveItemStackTo(stack, 4, 13, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemStamp) {
            if (!moveItemStackTo(stack, 1, 2, false) && !moveItemStackTo(stack, 4, 13, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 2, 3, false) && !moveItemStackTo(stack, 4, 13, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
