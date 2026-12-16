package com.hbm.port.machine.satellite;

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

/**
 * Port of {@code com.hbm.inventory.container.ContainerSatDock}: fifteen take-only cargo slots at
 * (71 + 18i, 18/36/54), the ID chip slot at (26, 36); the player inventory starts at y 104/162 and
 * the panel is 176 x 186.
 */
public class SatDockMenu extends AbstractContainerMenu {
    private final Container container;
    @Nullable private final BlockPos pos;

    public SatDockMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SatDockEntity.SLOT_COUNT), new SimpleContainerData(SatDockEntity.DATA_COUNT));
    }

    /** Client constructor: the block position written by {@code NetworkHooks.openScreen}. */
    public SatDockMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    private SatDockMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, resolveContainer(inventory, pos), resolveData(inventory, pos), pos);
    }

    private static Container resolveContainer(Inventory inventory, BlockPos pos) {
        if (inventory.player.level() != null && inventory.player.level().getBlockEntity(pos) instanceof SatDockEntity dock) {
            return dock;
        }
        return new SimpleContainer(SatDockEntity.SLOT_COUNT);
    }

    private static ContainerData resolveData(Inventory inventory, BlockPos pos) {
        if (inventory.player.level() != null && inventory.player.level().getBlockEntity(pos) instanceof SatDockEntity dock) {
            return dock.data();
        }
        return new SimpleContainerData(SatDockEntity.DATA_COUNT);
    }

    public SatDockMenu(int id, Inventory inventory, Container container, ContainerData data) {
        this(id, inventory, container, data,
                container instanceof SatDockEntity dock ? dock.getBlockPos() : null);
    }

    private SatDockMenu(int id, Inventory inventory, Container container, ContainerData data, @Nullable BlockPos pos) {
        super(SatelliteRegistration.SAT_DOCK_MENU.get(), id);
        checkContainerSize(container, SatDockEntity.SLOT_COUNT);
        checkContainerDataCount(data, SatDockEntity.DATA_COUNT);
        this.container = container;
        this.pos = pos;

        for (int i = 0; i < SatDockEntity.STORAGE_SLOTS; i++) {
            int column = i % 5;
            int row = i / 5;
            addSlot(new Slot(container, i, 71 + column * 18, 18 + row * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        addSlot(new Slot(container, SatDockEntity.SLOT_CHIP, 26, 36) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(SatDockEntity.SLOT_CHIP, stack); }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
        addDataSlots(data);
    }

    public Container dockContainer() { return this.container; }

    /** Dock position for the terminal packet, or null for the plain test constructor. */
    @Nullable public BlockPos dockPos() { return this.pos; }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < SatDockEntity.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, SatDockEntity.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.is(SatelliteRegistration.SAT_CHIP.get())) {
            if (!this.moveItemStackTo(stack, SatDockEntity.SLOT_CHIP, SatDockEntity.SLOT_CHIP + 1, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
