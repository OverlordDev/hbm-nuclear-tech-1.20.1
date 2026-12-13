package com.hbm.port.block.bomb.nuke;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ContainerNukeGadget/Boy/Man/Mike} in one class: the original slot coordinates, the
 * original player-inventory offsets and the original {@code transferStackInSlot} behaviour.
 *
 * <p>The original containers add plain {@code Slot}s (no {@code SlotRestrictedInput}), so every
 * component can be placed by hand in any bomb slot; {@code isItemValidForSlot} was only consulted
 * by automation, which the port does not expose. The original shift-click handler moves items from
 * the bomb slots into the player inventory and returns {@code null} in the other direction, so
 * shift-clicking a player stack into a bomb does nothing - kept as-is.</p>
 */
public class NukeBombMenu extends AbstractContainerMenu {
    private static final int[][] GADGET_SLOTS = {{26, 35}, {8, 17}, {44, 17}, {8, 53}, {44, 53}, {98, 35}};
    private static final int[][] BOY_SLOTS = {{26, 36}, {44, 36}, {62, 36}, {80, 36}, {98, 36}};
    private static final int[][] MAN_SLOTS = {{26, 35}, {8, 17}, {44, 17}, {8, 53}, {44, 53}, {98, 35}};
    private static final int[][] MIKE_SLOTS = {{26, 83}, {26, 101}, {44, 83}, {44, 101}, {39, 35},
            {98, 91}, {116, 91}, {134, 91}};

    private final Container container;
    private final NukeBombKind kind;

    /** Client-side factory used by the registered {@code MenuType}. */
    public NukeBombMenu(int id, Inventory inventory, NukeBombKind kind) {
        this(id, inventory, new SimpleContainer(kind.slots()), kind);
    }

    public NukeBombMenu(int id, Inventory inventory, Container container, NukeBombKind kind) {
        super(NukeBombRegistration.menu(kind), id);
        checkContainerSize(container, kind.slots());
        this.container = container;
        this.kind = kind;

        int[][] bombSlots = slots(kind);
        for (int i = 0; i < kind.slots(); i++) {
            this.addSlot(new Slot(container, i, bombSlots[i][0], bombSlots[i][1]));
        }
        int inventoryY = inventoryY(kind);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, inventoryY + row * 18));
            }
        }
        int hotbarY = inventoryY + 58;
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, hotbarY));
        }
    }

    public NukeBombKind kind() { return this.kind; }
    public Container container() { return this.container; }

    public boolean ready() { return NukeBombLogic.isReady(this.kind, this.container); }
    public boolean filled() { return this.kind == NukeBombKind.MIKE && NukeBombLogic.isFilled(this.container); }
    public boolean lens(int socket) { return NukeBombLogic.lens(this.kind, this.container, socket); }

    public boolean hasItem(int slot, Item item) {
        return slot >= 0 && slot < this.kind.slots() && this.container.getItem(slot).is(item);
    }

    private static int[][] slots(NukeBombKind kind) {
        return switch (kind) {
            case GADGET -> GADGET_SLOTS;
            case BOY -> BOY_SLOTS;
            case MAN -> MAN_SLOTS;
            case MIKE -> MIKE_SLOTS;
        };
    }

    private static int inventoryY(NukeBombKind kind) {
        return switch (kind) {
            case GADGET, MAN -> 84;
            case BOY -> 140;
            case MIKE -> 135;
        };
    }

    /** {@code transferStackInSlot}: bomb -> player only; player -> bomb is not supported. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < this.kind.slots()) {
            if (!this.moveItemStackTo(stack, this.kind.slots(), this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return original;
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }
}
