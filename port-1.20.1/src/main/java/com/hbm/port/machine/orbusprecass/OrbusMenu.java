package com.hbm.port.machine.orbusprecass;

import com.hbm.port.machine.ShortSync;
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
 * Port of the inherited {@code ContainerBarrel} of {@code TileEntityMachineOrbus}: six slots at the
 * original coordinates (identifier (8, 17), emptied identifier (8, 53), drain (35, 17)/(35, 53),
 * fill (125, 17)/(125, 53)), the 176 x 166 layout with the player inventory at y = 84 and the
 * hotbar at y = 142, and the same five synced values as the barrel.
 *
 * <p>The 512,000 mB fill does not fit into a container-data short, so it is split into two 15-bit
 * words with {@link ShortSync} like the other large machine values of the port.</p>
 */
public class OrbusMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public OrbusMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(OrbusEntity.SLOT_COUNT), new SimpleContainerData(OrbusEntity.DATA_COUNT));
    }

    public OrbusMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(OrbusPrecassRegistration.ORBUS_MENU.get(), id);
        checkContainerSize(container, OrbusEntity.SLOT_COUNT);
        checkContainerDataCount(data, OrbusEntity.DATA_COUNT);
        this.container = container;
        this.data = data;

        this.addSlot(new Slot(container, OrbusEntity.SLOT_IDENTIFIER, 8, 17) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof ItemFluidIdentifier; }
        });
        this.addSlot(new Slot(container, OrbusEntity.SLOT_IDENTIFIER_OUT, 8, 53) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        this.addSlot(new Slot(container, OrbusEntity.SLOT_DRAIN_IN, 35, 17));
        this.addSlot(new Slot(container, OrbusEntity.SLOT_DRAIN_OUT, 35, 53) { @Override public boolean mayPlace(ItemStack stack) { return false; } });
        this.addSlot(new Slot(container, OrbusEntity.SLOT_FILL_IN, 125, 17));
        this.addSlot(new Slot(container, OrbusEntity.SLOT_FILL_OUT, 125, 53) { @Override public boolean mayPlace(ItemStack stack) { return false; } });

        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        this.addDataSlots(data);
    }

    public int mode() { return this.data.get(OrbusEntity.DATA_MODE); }
    public int fill() { return ShortSync.join(this.data.get(OrbusEntity.DATA_FILL_LOW), this.data.get(OrbusEntity.DATA_FILL_HIGH)); }
    public int capacity() { return OrbusEntity.CAPACITY; }
    public int color() { return this.data.get(OrbusEntity.DATA_COLOR); }
    public int fluidId() { return this.data.get(OrbusEntity.DATA_FLUID); }

    /** {@code GUIBarrel.mouseClicked}: button 0 cycles the mode. */
    @Override public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && this.container instanceof OrbusEntity orbus) {
            orbus.cycleMode();
            return true;
        }
        return false;
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), original = stack.copy();
        if (index < OrbusEntity.SLOT_COUNT) {
            if (!this.moveItemStackTo(stack, OrbusEntity.SLOT_COUNT, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, OrbusEntity.SLOT_IDENTIFIER, OrbusEntity.SLOT_IDENTIFIER + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, OrbusEntity.SLOT_DRAIN_IN, OrbusEntity.SLOT_FILL_OUT + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
