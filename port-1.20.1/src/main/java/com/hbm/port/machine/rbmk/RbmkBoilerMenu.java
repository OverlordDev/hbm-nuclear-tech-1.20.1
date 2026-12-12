package com.hbm.port.machine.rbmk;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Port of {@code ContainerRBMKGeneric} with the boiler's five synced GUI fields and compressor button. */
public class RbmkBoilerMenu extends AbstractContainerMenu {
    public static final int BUTTON_COMPRESS = 0;
    private final ContainerData data;
    private final RbmkBoilerEntity boiler;

    public RbmkBoilerMenu(int id, Inventory inventory) {
        this(id, inventory, null, new SimpleContainerData(RbmkBoilerEntity.DATA_COUNT));
    }

    public RbmkBoilerMenu(int id, Inventory inventory, RbmkBoilerEntity boiler) {
        this(id, inventory, boiler, boiler);
    }

    private RbmkBoilerMenu(int id, Inventory inventory, RbmkBoilerEntity boiler, ContainerData data) {
        super(RbmkAuxRegistration.RBMK_BOILER_MENU.get(), id);
        checkContainerDataCount(data, RbmkBoilerEntity.DATA_COUNT);
        this.boiler = boiler;
        this.data = data;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
        addDataSlots(data);
    }

    public int feedFill() { return this.data.get(0); }
    public int feedMax() { return this.data.get(1); }
    public int steamScaled() { return this.data.get(2); }
    public int steamType() { return this.data.get(3); }
    public int heat() { return this.data.get(4); }

    @Override public boolean stillValid(Player player) {
        return this.boiler == null || this.boiler.stillValid(player);
    }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_COMPRESS || this.boiler == null) return false;
        this.boiler.cycleCompressor();
        return true;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
