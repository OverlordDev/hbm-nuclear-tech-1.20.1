package com.hbm.port.machine.annihilator;

import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.math.BigInteger;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code com.hbm.inventory.container.ContainerMachineAnnihilator}. All eleven machine slot
 * coordinates and the player inventory positions are the original ones.
 *
 * <p>The original sent the pool text through {@code NBTControlPacket}; the port's screen sends
 * {@link AnnihilatorPoolMessage} for the same field.</p>
 */
public class AnnihilatorMenu extends AbstractContainerMenu {
    public static final int MACHINE_SLOTS = AnnihilatorEntity.INVENTORY_SIZE;

    private final Container container;
    @Nullable private final BlockPos pos;

    /** Client factory: the block position arrives in the open-screen extra data. */
    public AnnihilatorMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    private AnnihilatorMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, resolve(inventory, pos), pos);
    }

    /** Server constructor. */
    public AnnihilatorMenu(int id, Inventory inventory, AnnihilatorEntity annihilator) {
        this(id, inventory, annihilator, annihilator.getBlockPos());
    }

    private AnnihilatorMenu(int id, Inventory inventory, Container container, @Nullable BlockPos pos) {
        super(AnnihilatorRegistration.ANNIHILATOR_MENU.get(), id);
        this.container = container;
        this.pos = pos;
        checkContainerSize(container, MACHINE_SLOTS);

        this.addSlot(new Slot(container, AnnihilatorEntity.SLOT_TRASH, 17, 45) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(AnnihilatorEntity.SLOT_TRASH, stack); }
        });
        this.addSlot(new Slot(container, AnnihilatorEntity.SLOT_FLUID_ID, 35, 45) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(AnnihilatorEntity.SLOT_FLUID_ID, stack); }
        });
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 3; col++) {
                int slot = AnnihilatorEntity.SLOT_OUTPUT + row * 3 + col;
                this.addSlot(new Slot(container, slot, 80 + col * 18, 36 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
        }
        this.addSlot(new Slot(container, AnnihilatorEntity.SLOT_MONITOR, 152, 18) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(AnnihilatorEntity.SLOT_MONITOR, stack); }
        });
        this.addSlot(new Slot(container, AnnihilatorEntity.SLOT_REQUEST, 152, 62) {
            @Override public boolean mayPlace(ItemStack stack) { return container.canPlaceItem(AnnihilatorEntity.SLOT_REQUEST, stack); }
        });
        this.addSlot(new Slot(container, AnnihilatorEntity.SLOT_PAYOUT, 152, 80) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 126 + row * 18));
        }
        for (int col = 0; col < 9; col++) this.addSlot(new Slot(inventory, col, 8 + col * 18, 184));
    }

    private static Container resolve(Inventory inventory, BlockPos pos) {
        if (inventory.player.level() != null) {
            BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
            if (blockEntity instanceof AnnihilatorEntity annihilator) return annihilator;
        }
        return new SimpleContainer(MACHINE_SLOTS);
    }

    public String pool() {
        return this.container instanceof AnnihilatorEntity annihilator ? annihilator.pool : "Recycling";
    }

    public BigInteger monitor() {
        return this.container instanceof AnnihilatorEntity annihilator ? annihilator.monitorBigInt : BigInteger.ZERO;
    }

    /** {@code receiveControl}: the screen's text field. */
    public void sendPool(String pool) {
        if (this.pos != null) AnnihilatorNetwork.sendToServer(new AnnihilatorPoolMessage(this.pos, pool));
    }

    @Override public boolean stillValid(Player player) { return this.container.stillValid(player); }

    /** {@code transferStackInSlot}: machine contents out, player items only into slot 0 (identifiers into 1). */
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < MACHINE_SLOTS) {
            if (!this.moveItemStackTo(stack, MACHINE_SLOTS, this.slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ItemFluidIdentifier) {
            if (!this.moveItemStackTo(stack, AnnihilatorEntity.SLOT_FLUID_ID, AnnihilatorEntity.SLOT_FLUID_ID + 1, false)) return ItemStack.EMPTY;
        } else if (!this.moveItemStackTo(stack, AnnihilatorEntity.SLOT_TRASH, AnnihilatorEntity.SLOT_TRASH + 1, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
