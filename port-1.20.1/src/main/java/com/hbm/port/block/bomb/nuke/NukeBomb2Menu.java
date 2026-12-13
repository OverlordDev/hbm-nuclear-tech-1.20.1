package com.hbm.port.block.bomb.nuke;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ContainerNukeCustom/Fleija/Tsar/Prototype/Solinium/N2/Fstbmb} in one class: the
 * original slot coordinates, player-inventory offsets and {@code transferStackInSlot} behaviour.
 *
 * <p>All originals added plain {@code Slot}s, so every component can be placed by hand in any bomb
 * slot; {@code isItemValidForSlot} was only consulted by automation, which the port does not expose.
 * The custom nuke's container is the only one that shift-clicks in both directions; the other six
 * only move bomb contents into the player inventory, so shift-clicking a player stack into them does
 * nothing. The Tsar Bomba's 256 px GUI shifts its player inventory to x 48, also kept.</p>
 *
 * <p>The balefire GUI's text field and start button become {@code clickMenuButton} ids:
 * {@code 0} starts the countdown and {@code 1001..1999} sets the timer to 1..999 seconds (the
 * original sent a packet with the value; 1.20.1 menu buttons only carry one int, so the value is
 * encoded in the id). The timer/started/loaded state and the custom levels are {@link ContainerData}
 * slots instead of the original {@code networkPackNT}.</p>
 */
public class NukeBomb2Menu extends AbstractContainerMenu {
    public static final int BUTTON_START = 0;
    public static final int BUTTON_TIMER_BASE = 1000;

    private final Container container;
    private final NukeBomb2Kind kind;
    private final ContainerData data;

    /** Client-side factory used by the registered {@code MenuType}. */
    public NukeBomb2Menu(int id, Inventory inventory, NukeBomb2Kind kind) {
        this(id, inventory, new SimpleContainer(kind.slots()), kind, new SimpleContainerData(10));
    }

    public NukeBomb2Menu(int id, Inventory inventory, Container container, NukeBomb2Kind kind,
            ContainerData data) {
        super(NukeBomb2Registration.menu(kind), id);
        checkContainerSize(container, kind.slots());
        checkContainerDataCount(data, 10);
        this.container = container;
        this.kind = kind;
        this.data = data;

        int[][] bombSlots = kind.slotTable();
        for (int i = 0; i < kind.slots(); i++) {
            this.addSlot(new Slot(container, i, bombSlots[i][0], bombSlots[i][1]));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, kind.inventoryX() + col * 18,
                        kind.inventoryY() + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, kind.inventoryX() + col * 18, kind.hotbarY()));
        }
        this.addDataSlots(data);
    }

    public NukeBomb2Kind kind() { return this.kind; }
    public Container container() { return this.container; }

    public boolean ready() { return NukeBomb2Logic.isReady(this.kind, this.container); }
    public boolean filled() { return this.kind == NukeBomb2Kind.TSAR
            && NukeBomb2Logic.isFilled(this.container); }
    public boolean hasItem(int slot, Item item) {
        return slot >= 0 && slot < this.kind.slots() && this.container.getItem(slot).is(item);
    }

    private float customLevel(int index) { return Float.intBitsToFloat(this.data.get(index)); }
    public float customTnt() { return this.customLevel(0); }
    public float customNuke() { return this.customLevel(1); }
    public float customHydro() { return this.customLevel(2); }
    public float customAmat() { return this.customLevel(3); }
    public float customDirty() { return this.customLevel(4); }
    public float customSchrab() { return this.customLevel(5); }
    public float customEuph() { return this.customLevel(6); }
    public int timer() { return this.data.get(7); }
    public boolean started() { return this.data.get(8) != 0; }
    public boolean loaded() { return this.data.get(9) != 0; }

    /** The original start button and timer field. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.kind != NukeBomb2Kind.BALEFIRE) return false;
        if (!(this.container instanceof NukeBomb2Entity bomb)) return false;
        return bomb.button(id);
    }

    /** {@code transferStackInSlot}: the custom nuke is the only two-way container. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int bombSlots = this.kind.slots();
        if (index < bombSlots) {
            if (!this.moveItemStackTo(stack, bombSlots, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (this.kind == NukeBomb2Kind.CUSTOM) {
            if (!this.moveItemStackTo(stack, 0, bombSlots, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return original;
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }
}
