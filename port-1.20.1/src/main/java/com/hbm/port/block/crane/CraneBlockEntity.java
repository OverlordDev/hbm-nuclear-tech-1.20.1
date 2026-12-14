package com.hbm.port.block.crane;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.network.TileEntityCraneBase}: the input face comes from the
 * block metadata, the output face is that face's opposite unless an override was set with a
 * screwdriver, and both are persisted as {@code CraneOutputOverride} (byte, the original
 * {@code ForgeDirection} ordinal 0..5, 6 for unset).
 *
 * <p>{@code setOutputOverride}/{@code setInput} are line-for-line ports including the
 * swap-when-equal branches. This port keeps the override in a field instead of metadata, so the
 * {@code UNKNOWN} sentinel becomes {@code null}; the stored byte is still 6.</p>
 */
public abstract class CraneBlockEntity extends BlockEntity implements WorldlyContainer {
    public static final String NBT_OUTPUT_OVERRIDE = "CraneOutputOverride";
    private static final byte OUTPUT_UNSET = 6;

    protected final NonNullList<ItemStack> items;
    @Nullable private Direction outputOverride;
    private LazyOptional<IItemHandlerModifiable>[] handlers;

    protected CraneBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int size) {
        super(type, pos, state);
        this.items = NonNullList.withSize(size, ItemStack.EMPTY);
        this.handlers = SidedInvWrapper.create(this, Direction.values());
    }

    public NonNullList<ItemStack> items() { return this.items; }

    public Direction getInputSide() { return getBlockState().getValue(CraneBlock.FACING); }

    @Nullable public Direction getOutputOverride() { return this.outputOverride; }

    public Direction getOutputSide() {
        return this.outputOverride != null ? this.outputOverride : getInputSide().getOpposite();
    }

    public void setOutputOverride(Direction direction) {
        Direction oldSide = getOutputSide();
        if (oldSide == direction) direction = direction.getOpposite();
        this.outputOverride = direction;
        if (direction == getInputSide()) setInput(oldSide);
        else blockChanged();
    }

    public void setInput(Direction direction) {
        this.outputOverride = getOutputSide();
        Direction oldSide = getInputSide();
        if (oldSide == direction) direction = direction.getOpposite();
        boolean needSwapOutput = direction == getOutputSide();
        setFacing(direction);
        if (needSwapOutput) setOutputOverride(oldSide);
    }

    private void setFacing(Direction direction) {
        if (this.level == null) return;
        this.level.setBlock(this.worldPosition, getBlockState().setValue(CraneBlock.FACING, direction), Block.UPDATE_ALL);
    }

    protected void blockChanged() {
        setChanged();
        if (this.level == null) return;
        this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        this.level.updateNeighborsAt(this.worldPosition, getBlockState().getBlock());
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CraneBlockEntity crane) {
        crane.tick();
    }

    public void tick() { }

    /** Drops the machine inventory with the original break ranges; subclasses restrict the range. */
    public void dropOnBreak() { dropRange(0, this.items.size()); }

    protected void dropRange(int start, int end) {
        if (this.level == null) return;
        for (int i = Math.max(0, start); i < Math.min(end, this.items.size()); i++) {
            ItemStack stack = this.items.get(i);
            if (stack.isEmpty()) continue;
            net.minecraft.world.Containers.dropItemStack(this.level, this.worldPosition.getX() + 0.5D,
                    this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D, stack.copy());
            this.items.set(i, ItemStack.EMPTY);
        }
        setChanged();
    }

    // ---------------------------------------------------------------- Container

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }

    @Override public void clearContent() {
        this.items.clear();
        setChanged();
    }

    @Override public int[] getSlotsForFace(Direction side) {
        int[] all = new int[this.items.size()];
        for (int i = 0; i < all.length; i++) all[i] = i;
        return all;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    // ---------------------------------------------------------------- NBT

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        if (tag.contains(NBT_OUTPUT_OVERRIDE, Tag.TAG_BYTE)) {
            int ordinal = tag.getByte(NBT_OUTPUT_OVERRIDE);
            this.outputOverride = ordinal >= 0 && ordinal < 6 ? Direction.from3DDataValue(ordinal) : null;
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putByte(NBT_OUTPUT_OVERRIDE, (byte) (this.outputOverride == null ? OUTPUT_UNSET : this.outputOverride.get3DDataValue()));
    }

    @Override public CompoundTag getUpdateTag() { return saveWithoutMetadata(); }

    @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    // ---------------------------------------------------------------- capabilities

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return this.handlers[side.get3DDataValue()].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.handlers = SidedInvWrapper.create(this, Direction.values());
    }
}
