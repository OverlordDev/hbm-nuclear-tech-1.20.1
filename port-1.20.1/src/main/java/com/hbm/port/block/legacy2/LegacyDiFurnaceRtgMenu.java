package com.hbm.port.block.legacy2;

import com.hbm.port.machine.slopperradiolysis.RtgPelletItem;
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

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineDiFurnaceRTG}: slots 0/1 inputs at
 * (80,18) and (80,54), slot 2 result-only output at (134,36), six pellet slots 3..8 at (22,18),
 * (40,18), (22,36), (40,36), (22,54), (40,54), player inventory at (8,84) and hotbar at (8,142)
 * in a 176 x 166 panel. Right-clicking an empty slot 0/1 cycles that input's accepted side.
 * Shift-click routes RTG pellets to slots 3..8 and everything else to slots 0..3.
 */
public class LegacyDiFurnaceRtgMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public LegacyDiFurnaceRtgMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(9), new SimpleContainerData(4));
    }

    public LegacyDiFurnaceRtgMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(Legacy2Registration.DIFURNACE_RTG_MENU.get(), id);
        checkContainerSize(container, 9);
        checkContainerDataCount(data, 4);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, 0, 80, 18));
        addSlot(new Slot(container, 1, 80, 54));
        addSlot(new Slot(container, 2, 134, 36) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        int[][] pelletPos = {{22, 18}, {40, 18}, {22, 36}, {40, 36}, {22, 54}, {40, 54}};
        for (int i = 0; i < pelletPos.length; i++) addSlot(new Slot(container, 3 + i, pelletPos[i][0], pelletPos[i][1]));
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    public int progress() { return data.get(0); }
    public int power() { return data.get(1); }
    public int sideUpper() { return data.get(2); }
    public int sideLower() { return data.get(3); }

    @Override public void clicked(int slotId, int button, ClickType type, Player player) {
        if (slotId >= 0 && slotId < 2 && button == 1 && type == ClickType.PICKUP) {
            Slot slot = slots.get(slotId);
            if (!slot.hasItem() && getCarried().isEmpty()) {
                if (!player.level().isClientSide && container instanceof LegacyDiFurnaceRtgEntity furnace) furnace.cycleSide(slotId);
                return;
            }
        }
        super.clicked(slotId, button, type, player);
    }

    @Override public boolean stillValid(Player player) { return container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index <= 8) moved = moveItemStackTo(stack, 9, slots.size(), true);
        else if (stack.getItem() instanceof RtgPelletItem) moved = moveItemStackTo(stack, 3, 9, false);
        else moved = moveItemStackTo(stack, 0, 3, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }
}
