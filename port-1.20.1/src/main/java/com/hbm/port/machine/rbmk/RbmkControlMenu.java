package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ContainerRBMKControl}/{@code ContainerRBMKControlAuto}: the original containers
 * only carry the owning tile and the player inventory, and edit the rod values through a packet.
 * The port menu keeps the player slots and the block position; the {@link RbmkControlScreen}
 * reads and writes the values over {@link RbmkControlAutoNetwork}.
 */
public class RbmkControlMenu extends AbstractContainerMenu {
    private final BlockPos pos;

    public RbmkControlMenu(int id, Inventory inventory, BlockPos pos) {
        super(RbmkStage3Registration.RBMK_CONTROL_MENU.get(), id);
        this.pos = pos.immutable();

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 162));
    }

    public RbmkControlMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    public BlockPos pos() {
        return this.pos;
    }

    @Override
    public boolean stillValid(Player player) {
        if (!(player.level().getBlockEntity(this.pos) instanceof RbmkControlEntity control)) return false;
        if (control instanceof RbmkControlReceiver receiver) return receiver.hasPermission(player);
        return player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) < 400D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
