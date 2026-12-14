package com.hbm.port.machine.ammopress;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Port of {@code ContainerAutocrafter}; all slot coordinates are the original ones. */
public class AutocrafterMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public AutocrafterMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(AutocrafterEntity.SLOT_COUNT), new SimpleContainerData(4), null);
    }

    public AutocrafterMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, new SimpleContainer(AutocrafterEntity.SLOT_COUNT), new SimpleContainerData(4), buffer.readBlockPos());
    }

    public AutocrafterMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data, null);
    }

    private AutocrafterMenu(int id, Inventory inventory, Container fallback, ContainerData data, @Nullable BlockPos pos) {
        super(AmmoPressRegistration.AUTOCRAFTER_MENU.get(), id);
        Container target = fallback;
        if (pos != null && inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof AutocrafterEntity crafter) target = crafter;
        }
        this.container = target;
        this.data = data;
        checkContainerSize(target, AutocrafterEntity.SLOT_COUNT);
        checkContainerDataCount(data, 4);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new TemplateSlot(target, row * 3 + column, 44 + column * 18, 22 + row * 18, false));
            }
        }
        addSlot(new TemplateSlot(target, AutocrafterEntity.PREVIEW_SLOT, 116, 40, true) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new Slot(target, AutocrafterEntity.RECIPE_SLOT + row * 3 + column, 44 + column * 18, 86 + row * 18));
            }
        }
        addSlot(new Slot(target, AutocrafterEntity.OUTPUT_SLOT, 116, 104) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        addSlot(new Slot(target, AutocrafterEntity.BATTERY_SLOT, 17, 99));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 158 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 216));
        addDataSlots(data);
    }

    public int power() { return (data.get(1) & 0xFFFF) << 16 | data.get(0) & 0xFFFF; }
    public int recipeIndex() { return data.get(2); }
    public int recipeCount() { return data.get(3); }

    public AutocrafterEntity crafter() { return container instanceof AutocrafterEntity entity ? entity : null; }

    @Override public boolean stillValid(Player player) {
        return container instanceof AutocrafterEntity crafter ? crafter.stillValid(player) : container.stillValid(player);
    }

    @Override public void clicked(int slotId, int button, ClickType type, Player player) {
        if (type == ClickType.PICKUP && slotId >= 0 && slotId <= AutocrafterEntity.PREVIEW_SLOT && container instanceof AutocrafterEntity crafter) {
            if (slotId == AutocrafterEntity.PREVIEW_SLOT) {
                if (button == 1 && !crafter.getItem(AutocrafterEntity.PREVIEW_SLOT).isEmpty()) crafter.nextTemplate();
                return;
            }
            if (button == 1) {
                crafter.nextMode(slotId);
                return;
            }
            ItemStack carried = getCarried().copy();
            if (!carried.isEmpty()) carried.setCount(1);
            crafter.setItem(slotId, carried);
            crafter.templateChanged(slotId);
            return;
        }
        super.clicked(slotId, button, type, player);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index >= AutocrafterEntity.RECIPE_SLOT && index <= AutocrafterEntity.BATTERY_SLOT) {
            if (!moveItemStackTo(stack, 21, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    /** Ghost slot of the original {@code SlotPattern}: storing a copy, no pickup, size 1 unless the preview. */
    private static class TemplateSlot extends Slot {
        private final boolean allowStackSize;

        TemplateSlot(Container container, int slot, int x, int y, boolean allowStackSize) {
            super(container, slot, x, y);
            this.allowStackSize = allowStackSize;
        }

        @Override public boolean mayPickup(Player player) { return false; }
        @Override public int getMaxStackSize() { return allowStackSize ? 64 : 1; }

        @Override public void set(ItemStack stack) {
            if (!stack.isEmpty()) {
                stack = stack.copy();
                if (!allowStackSize) stack.setCount(1);
            }
            container.setItem(getContainerSlot(), stack);
            setChanged();
        }
    }
}
