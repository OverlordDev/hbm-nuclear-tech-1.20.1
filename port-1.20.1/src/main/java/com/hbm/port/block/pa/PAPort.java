package com.hbm.port.block.pa;

import com.hbm.port.block.pa.PARegistration.Kind;
import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class PAPort extends BlockEntity implements IFluidProxy, IEnergyProxy, WorldlyContainer {
    public PAPort(BlockPos pos, BlockState state) { super(PARegistration.PORT.get(), pos, state); }
    private PAEntity core() {
        if (level == null || isRemoved()) return null;
        BlockPos pos = PAPart.core(worldPosition, getBlockState());
        return level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof PAEntity tile ? tile : null;
    }
    @Override public PAEntity getEnergyHandler() { return core(); }
    @Override public PAEntity getFluidCore() { return core(); }
    @Override public int[] getSlotsForFace(Direction side) {
        PAEntity tile = core();
        if (tile == null) return new int[0];
        if (tile.kind == Kind.SOURCE) {
            BlockPos offset = worldPosition.subtract(tile.getBlockPos());
            int along = PABlock.project(offset, tile.beam());
            int lateral = PABlock.project(offset, tile.getBlockState().getValue(PABlock.FACING));
            if (Math.abs(along * lateral) == 2) return new int[]{along * lateral > 0 ? 2 : 1, 3, 4};
        }
        return tile.getSlotsForFace(side);
    }
    @Override public int getContainerSize() { PAEntity t = core(); return t != null && t.kind.slots == 5 ? 5 : 0; }
    @Override public int getMaxStackSize() { PAEntity t = core(); return t == null ? 0 : t.getMaxStackSize(); }
    @Override public boolean isEmpty() { return getContainerSize() == 0 || core().isEmpty(); }
    @Override public ItemStack getItem(int slot) { return getContainerSize() == 0 ? ItemStack.EMPTY : core().getItem(slot); }
    @Override public ItemStack removeItem(int slot, int count) { return getContainerSize() == 0 ? ItemStack.EMPTY : core().removeItem(slot, count); }
    @Override public ItemStack removeItemNoUpdate(int slot) { return getContainerSize() == 0 ? ItemStack.EMPTY : core().removeItemNoUpdate(slot); }
    @Override public void setItem(int slot, ItemStack stack) { if (getContainerSize() > 0) core().setItem(slot, stack); }
    @Override public void clearContent() { if (getContainerSize() > 0) core().clearContent(); }
    @Override public boolean stillValid(Player player) { return getContainerSize() > 0 && core().stillValid(player); }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 1 || slot == 2; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 3 || slot == 4; }
}
