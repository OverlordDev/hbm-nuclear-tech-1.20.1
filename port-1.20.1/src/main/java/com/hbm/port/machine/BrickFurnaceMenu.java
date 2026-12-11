package com.hbm.port.machine;

import com.hbm.port.HbmPort;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;

public class BrickFurnaceMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public BrickFurnaceMenu(int id, Inventory inventory) { this(id, inventory, new SimpleContainer(4), new SimpleContainerData(3)); }
    public BrickFurnaceMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(HbmPort.BRICK_FURNACE_MENU.get(), id);
        checkContainerSize(container, 4); checkContainerDataCount(data, 3);
        this.container = container; this.data = data;
        addSlot(new Slot(container, 0, 62, 35));
        addSlot(new Slot(container, 1, 35, 17) { @Override public boolean mayPlace(ItemStack stack) { return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0; } });
        addSlot(new FurnaceResultSlot(inventory.player, container, 2, 116, 35) {
            @Override public void onTake(Player player, ItemStack stack) {
                if (container instanceof BrickFurnaceEntity furnace) furnace.awardExperience(player);
                super.onTake(player, stack);
            }
        });
        addSlot(new Slot(container, 3, 35, 53) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(data);
    }
    public int burnTime() { return data.get(0); }
    public int maxBurnTime() { return data.get(1); }
    public int progress() { return data.get(2); }
    @Override public boolean stillValid(Player player) { return container.stillValid(player); }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 4) {
            if (!moveItemStackTo(stack, 4, slots.size(), true)) return ItemStack.EMPTY;
            if (index == 2) slot.onQuickCraft(stack, original);
        } else if (ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0) {
            if (!moveItemStackTo(stack, 1, 2, false) && !moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
