package com.hbm.port.machine.reactorlegacy;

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

/**
 * Port of {@code com.hbm.inventory.container.ContainerReactorResearch}: the twelve rod slots keep
 * the original coordinates, the player rows are at {@code (8, 140 + 18 * row)} and the hotbar at
 * (8, 198). The control-rod apply button is the original NBT control payload encoded as the
 * percentage (0-100) in the menu button id.
 */
public class ResearchReactorMenu extends AbstractContainerMenu {
    private static final int[] ROD_X = {95, 131, 77, 113, 149, 95, 131, 77, 113, 149, 95, 131};
    private static final int[] ROD_Y = {22, 22, 40, 40, 40, 58, 58, 76, 76, 76, 94, 94};

    private final Container container;
    private final ContainerData data;

    public ResearchReactorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ResearchReactorEntity.INVENTORY_SIZE),
                new SimpleContainerData(ResearchReactorEntity.DATA_COUNT));
    }

    public ResearchReactorMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_MENU.get(), id);
        this.container = container;
        this.data = data;
        checkContainerSize(container, ResearchReactorEntity.INVENTORY_SIZE);
        checkContainerDataCount(data, ResearchReactorEntity.DATA_COUNT);

        for (int i = 0; i < ResearchReactorEntity.ROD_SLOTS; i++) addSlot(new Slot(container, i, ROD_X[i], ROD_Y[i]));

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 140 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 198));
        addDataSlots(data);
    }

    public int heat() { return ShortSync.join(this.data.get(ResearchReactorEntity.DATA_HEAT_LOW),
            this.data.get(ResearchReactorEntity.DATA_HEAT_HIGH)); }

    public int water() { return this.data.get(ResearchReactorEntity.DATA_WATER); }

    public double level() { return this.data.get(ResearchReactorEntity.DATA_LEVEL) / 10000D; }

    public double targetLevel() { return this.data.get(ResearchReactorEntity.DATA_TARGET_LEVEL) / 10000D; }

    public int flux() { return ShortSync.join(this.data.get(ResearchReactorEntity.DATA_FLUX_LOW),
            this.data.get(ResearchReactorEntity.DATA_FLUX_HIGH)); }

    /** {@code getDisplayData()[1]}: {@code heat * 0.00002 * 980 + 20}. */
    public int temperatureCelsius() {
        return (int) Math.round(this.heat() * 0.00002D * 980D + 20D);
    }

    @Override public boolean stillValid(Player player) {
        return this.container instanceof ResearchReactorEntity reactor ? reactor.stillValid(player)
                : this.container.stillValid(player);
    }

    /** {@code receiveControl}: the button id is the requested percentage. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > 100) return false;
        if (!(this.container instanceof ResearchReactorEntity reactor)) return false;
        return reactor.handleButton(player, id);
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        ItemStack original = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) return original;

        ItemStack stack = slot.getItem();
        original = stack.copy();

        // Original: if(index <= 12) merge into 13..size, else plate fuel into 0..12.
        if (index <= 12) {
            if (!this.moveItemStackTo(stack, 13, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof PlateFuelItem) {
            if (!this.moveItemStackTo(stack, 0, 12, true)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
