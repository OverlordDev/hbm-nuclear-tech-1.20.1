package com.hbm.port.block.soyuz;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import java.util.stream.IntStream;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

class SoyuzInventory extends BlockEntity implements WorldlyContainer, MenuProvider {
    final Layout layout;
    final NonNullList<ItemStack> items;
    private int age;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && layout != Layout.CORE && layout != Layout.LEGACY) {
            return handlers[side == null ? 0 : side.ordinal()].cast();
        }
        return super.getCapability(cap, side);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (var handler : handlers) handler.invalidate();
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        handlers = SidedInvWrapper.create(this, Direction.values());
    }

    static SoyuzInventory create(BlockPos pos, BlockState state) {
        return switch (((SoyuzBlock) state.getBlock()).layout) {
            case LAMBDA -> new LambdaPadEntity(pos, state);
            case SOYUZ -> new SoyuzPadEntity(pos, state);
            case LEGACY -> new PadEntity(pos, state, 0);
            default -> new SoyuzInventory(pos, state);
        };
    }

    SoyuzInventory(BlockPos pos, BlockState state) {
        super(SoyuzRegistration.TILE.get(), pos, state);
        layout = ((SoyuzBlock) state.getBlock()).layout;
        items = NonNullList.withSize(layout.slots, ItemStack.EMPTY);
    }

    void tick() {
        if (layout == Layout.CORE && ++age == 20) {
            age = 0;
            Layout.assemble(level, worldPosition);
        }
    }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SoyuzMenu(id, inventory, layout, this);
    }

    @Override public Component getDisplayName() { return getBlockState().getBlock().getName(); }
    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int index) { return items.get(index); }
    @Override public ItemStack removeItemNoUpdate(int index) { return ContainerHelper.takeItem(items, index); }
    @Override public ItemStack removeItem(int index, int count) {
        ItemStack stack = ContainerHelper.removeItem(items, index, count);
        if (!stack.isEmpty()) setChanged();
        return stack;
    }
    @Override public void setItem(int index, ItemStack stack) { items.set(index, stack); setChanged(); }
    @Override public void clearContent() { items.clear(); setChanged(); }
    @Override public boolean stillValid(Player player) {
        int range = layout == Layout.LAMBDA ? 24 : layout == Layout.SOYUZ ? 50 : 8;
        return level != null && level.getBlockEntity(worldPosition) == this && player.blockPosition().distSqr(worldPosition) <= range * range;
    }
    @Override public int[] getSlotsForFace(Direction side) { return IntStream.range(0, items.size()).toArray(); }
    @Override public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction side) { return layout == Layout.CAPSULE; }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        items.clear();
        ContainerHelper.loadAllItems(tag, items);
    }
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = saveWithoutMetadata();
        if (this instanceof PadEntity pad && layout == Layout.LEGACY) {
            tag.putBoolean("starting", pad.starting);
            tag.putInt("countdown", pad.countdown);
        }
        return tag;
    }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public AABB getRenderBoundingBox() {
        return switch (layout) {
            case CAPSULE -> new AABB(worldPosition.offset(-1,-1,-1), worldPosition.offset(2,3,2));
            case LAMBDA -> new AABB(worldPosition.offset(-7,0,-7), worldPosition.offset(8,30,8));
            default -> INFINITE_EXTENT_AABB;
        };
    }
}
