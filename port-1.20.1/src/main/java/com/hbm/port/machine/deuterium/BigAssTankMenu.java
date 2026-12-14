package com.hbm.port.machine.deuterium;

import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
 * Port of {@code ContainerBarrel} as used by the big tank: the six original slots at (8, 17),
 * (8, 53), (35, 17), (35, 53), (125, 17) and (125, 53), plus the 176 x 166 player inventory layout.
 *
 * <p>The fill and the 16,000,000 mB capacity do not fit the short {@code ContainerData} wire type,
 * so both are split into low/high 16-bit words. The mode button keeps the original
 * {@code GUIBarrel} behaviour: button 0 cycles the four modes, and 1..3 select one directly.</p>
 */
public class BigAssTankMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public BigAssTankMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(6), new SimpleContainerData(BigAssTankEntity.DATA_COUNT));
    }

    public BigAssTankMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(DeuteriumRegistration.BIGASSTANK_MENU.get(), id);
        checkContainerSize(container, 6);
        checkContainerDataCount(data, BigAssTankEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, 0, 8, 17) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });
        this.addSlot(new Slot(container, 1, 8, 53) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        this.addSlot(new Slot(container, 2, 35, 17));
        this.addSlot(new Slot(container, 3, 35, 53) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        this.addSlot(new Slot(container, 4, 125, 17));
        this.addSlot(new Slot(container, 5, 125, 53) { @Override public boolean mayPlace(ItemStack stack) { return false; } });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        this.addDataSlots(data);
    }

    public int mode() { return this.data.get(BigAssTankEntity.DATA_MODE); }

    public int fill() {
        return (this.data.get(BigAssTankEntity.DATA_FILL_HIGH) << 16)
                | (this.data.get(BigAssTankEntity.DATA_FILL_LOW) & 0xFFFF);
    }

    public int capacity() {
        return (this.data.get(BigAssTankEntity.DATA_CAPACITY_HIGH) << 16)
                | (this.data.get(BigAssTankEntity.DATA_CAPACITY_LOW) & 0xFFFF);
    }

    public int color() { return this.data.get(BigAssTankEntity.DATA_COLOR); }
    public int fluidId() { return this.data.get(BigAssTankEntity.DATA_TYPE); }

    @Override public boolean clickMenuButton(Player player, int id) {
        if (!(this.container instanceof BigAssTankEntity tank)) return false;
        if (id == 0) {
            tank.cycleMode();
            return true;
        }
        if (id > 0 && id < BigAssTankEntity.MODES) {
            tank.setMode((short) id);
            return true;
        }
        return false;
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (index < 6) {
            if (!this.moveItemStackTo(stack, 6, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, 2, 5, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
