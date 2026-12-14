package com.hbm.port.block.watz;

import com.hbm.port.fluid.IFluidProxy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class WatzPort extends BlockEntity implements IFluidProxy, WorldlyContainer {
    WatzPort(BlockPos pos, BlockState state) { super(WatzRegistration.PORT.get(), pos, state); }
    @Override public WatzEntity getFluidCore() {
        BlockPos pos = WatzBlock.core(worldPosition, getBlockState());
        return level != null && level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof WatzEntity core ? core : null;
    }
    @Override public int getContainerSize() { return WatzEntity.SLOTS; }
    @Override public int getMaxStackSize() { return 1; }
    @Override public boolean isEmpty() { WatzEntity c = getFluidCore(); return c == null || c.isEmpty(); }
    @Override public ItemStack getItem(int i) { WatzEntity c = getFluidCore(); return c == null ? ItemStack.EMPTY : c.getItem(i); }
    @Override public ItemStack removeItem(int i, int n) { WatzEntity c = getFluidCore(); return c == null ? ItemStack.EMPTY : c.removeItem(i, n); }
    @Override public ItemStack removeItemNoUpdate(int i) { WatzEntity c = getFluidCore(); return c == null ? ItemStack.EMPTY : c.removeItemNoUpdate(i); }
    @Override public void setItem(int i, ItemStack stack) { WatzEntity c = getFluidCore(); if (c != null) c.setItem(i, stack); }
    @Override public boolean stillValid(Player player) { WatzEntity c = getFluidCore(); return c != null && c.stillValid(player); }
    @Override public void clearContent() { WatzEntity c = getFluidCore(); if (c != null) c.clearContent(); }
    @Override public int[] getSlotsForFace(Direction side) { WatzEntity c = getFluidCore(); return c == null ? new int[0] : c.getSlotsForFace(side); }
    @Override public boolean canPlaceItem(int i, ItemStack stack) { WatzEntity c = getFluidCore(); return c != null && c.canPlaceItem(i, stack); }
    @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, Direction side) { return canPlaceItem(i, stack); }
    @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction side) {
        WatzEntity c = getFluidCore();
        return c != null && c.canTakeItemThroughFace(i, stack, side);
    }
}
