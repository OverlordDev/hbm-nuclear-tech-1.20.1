package com.hbm.port.block.radio;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

public final class AutocalMenu extends AbstractContainerMenu implements RadioNetwork.EditMenu {
    final RadioAutocalEntity entity;

    AutocalMenu(int id, Inventory inv, RadioAutocalEntity entity) {
        super(RadioRegistration.AUTOCAL_MENU.get(), id);
        this.entity = entity;
    }

    AutocalMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, (RadioAutocalEntity) inv.player.level().getBlockEntity(buf.readBlockPos()));
    }

    @Override public void applyEdit(CompoundTag tag) { entity.applyControl(tag); }

    @Override public boolean stillValid(Player player) {
        return entity.getLevel() == player.level()
                && player.distanceToSqr(entity.getBlockPos().getX() + 0.5, entity.getBlockPos().getY() + 1,
                        entity.getBlockPos().getZ() + 0.5) <= 15.0 * 15.0
                && player.level().getBlockEntity(entity.getBlockPos()) == entity;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
}
