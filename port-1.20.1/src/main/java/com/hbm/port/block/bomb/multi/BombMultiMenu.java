package com.hbm.port.block.bomb.multi;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.container.ContainerBombMulti}: the six bomb slots at their
 * original coordinates, the original player-inventory offsets (rows at {@code y = 84 + i*18},
 * hotbar at {@code y = 142}) and the original {@code transferStackInSlot} behaviour - bomb slots
 * shift-click into the player inventory, player slots do nothing.
 *
 * <p>The original container added plain {@code Slot}s and the stack limit of 1 came from the tile
 * entity ({@code getInventoryStackLimit() == 1}); the client-side factory therefore uses a
 * {@link SimpleContainer} with the same limit so the client prediction matches the server.</p>
 */
public class BombMultiMenu extends AbstractContainerMenu {
    /** {@code TileEntityBombMulti.getInventoryName()} default translation key. */
    public static final String TITLE_KEY = "container.hbm.bomb_multi";
    /** Original {@code ContainerBombMulti} slot coordinates: {x, y} per bomb slot 0..5. */
    public static final int[][] BOMB_SLOTS = {
            {44, 26}, {62, 26}, {80, 26},
            {44, 44}, {62, 44}, {80, 44}};
    /** First player-inventory slot (row 0, column 0). */
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 84;
    /** Hotbar row. */
    public static final int HOTBAR_Y = 142;
    /** 27 main inventory slots followed by 9 hotbar slots. */
    public static final int PLAYER_SLOTS = 36;

    private final Container container;

    /** Client-side factory used by the registered {@code MenuType}. */
    public BombMultiMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(BombMultiLogic.SLOTS) {
            @Override
            public int getMaxStackSize() {
                return BombMultiLogic.STACK_LIMIT;
            }
        });
    }

    public BombMultiMenu(int id, Inventory inventory, Container container) {
        super(BombMultiRegistration.BOMB_MULTI_MENU.get(), id);
        checkContainerSize(container, BombMultiLogic.SLOTS);
        this.container = container;

        for (int i = 0; i < BombMultiLogic.SLOTS; i++) {
            this.addSlot(new Slot(container, i, BOMB_SLOTS[i][0], BOMB_SLOTS[i][1]));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9,
                        INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, INVENTORY_X + col * 18, HOTBAR_Y));
        }
    }

    public Container container() {
        return this.container;
    }

    public boolean isLoaded() {
        return BombMultiLogic.isLoaded(this.container);
    }

    /** Payload type of one payload slot, for the screen's 18x18 indicator. */
    public int payloadType(int slot) {
        return BombMultiLogic.payloadType(this.container, slot);
    }

    public BombMultiLogic.Payload payload() {
        return BombMultiLogic.payload(this.container);
    }

    /** {@code transferStackInSlot}: bomb slots (0..5) to the player inventory only. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < BombMultiLogic.SLOTS) {
            if (!this.moveItemStackTo(stack, BombMultiLogic.SLOTS, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }
}
