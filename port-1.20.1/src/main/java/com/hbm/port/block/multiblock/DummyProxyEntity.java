package com.hbm.port.block.multiblock;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.api.tile.IConditionalItemAccess;
import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;

/**
 * Port of {@code TileEntityProxyBase} + {@code TileEntityProxyCombo}: the block entity of an
 * {@code extra} (makeExtra) dummy cell. Its capability flags ({@code inventory}, {@code power},
 * {@code conductor}, {@code fluid}, {@code moltenMetal}, {@code heat}) gate delegation exactly
 * like the original, and persist under the original NBT keys.
 *
 * <p>{@code getTE()} order is the original one: the cached core position first (cleared when it no
 * longer points at a non-proxy tile), then the {@code BlockDummyable.findCore} metadata walk.</p>
 *
 * <p>Item access is per-face and per-cell: the queried side is passed through to the core handler,
 * and when the core implements {@link IConditionalItemAccess} the original
 * {@code IConditionalInvAccess} check runs with this proxy's own position, so every dummy cell of
 * the same face can expose different slots.</p>
 */
public class DummyProxyEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    /** Original {@code TileEntityProxyBase.cachedPosition}. */
    @Nullable
    public BlockPos cachedPosition;
    protected boolean inventory;
    protected boolean power;
    protected boolean conductor;
    protected boolean fluid;
    protected boolean moltenMetal;
    protected boolean heat;

    protected DummyProxyEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public DummyProxyEntity inventory() { this.inventory = true; return this; }
    public DummyProxyEntity power() { this.power = true; return this; }
    public DummyProxyEntity conductor() { this.conductor = true; return this; }
    public DummyProxyEntity fluid() { this.fluid = true; return this; }
    public DummyProxyEntity moltenMetal() { this.moltenMetal = true; return this; }
    public DummyProxyEntity heatSource() { this.heat = true; return this; }

    public boolean hasInventoryFlag() { return this.inventory; }
    public boolean hasPowerFlag() { return this.power; }
    public boolean hasFluidFlag() { return this.fluid; }

    /** {@code TileEntityProxyBase.getTE()}. */
    @Nullable
    public BlockEntity getTE() {
        Level level = this.level;
        if (level == null) return null;
        if (this.cachedPosition != null) {
            BlockEntity te = level.hasChunkAt(this.cachedPosition) ? level.getBlockEntity(this.cachedPosition) : null;
            if (te != null && !(te instanceof DummyProxyEntity)) return te;
            this.cachedPosition = null;
            this.setChanged();
        }
        BlockPos core = MultiblockHelper.findCore(level, this.worldPosition);
        if (core != null && !core.equals(this.worldPosition)) {
            BlockEntity te = level.getBlockEntity(core);
            if (te != null && !(te instanceof DummyProxyEntity)) return te;
        }
        return null;
    }

    /** The core tile entity, or {@code null}. */
    @Nullable
    public BlockEntity getTile() { return this.getTE(); }

    @Override
    @Nullable
    public IFluidUser getFluidCore() {
        if (!this.fluid) return null;
        return this.getTE() instanceof IFluidUser user ? user : null;
    }

    @Override
    @Nullable
    public IEnergyHandler getEnergyHandler() {
        if (!this.power && !this.conductor) return null;
        return this.getTE() instanceof IEnergyHandler handler ? handler : null;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (this.remove) return super.getCapability(capability, side);
        BlockEntity core = this.getTE();
        if (core == null) return super.getCapability(capability, side);
        if (capability == ForgeCapabilities.ITEM_HANDLER && this.inventory) {
            @SuppressWarnings("unchecked")
            LazyOptional<IItemHandler> handler = (LazyOptional<IItemHandler>) core.getCapability(capability, side);
            if (core instanceof IConditionalItemAccess conditional && handler.isPresent()) {
                IItemHandler inner = handler.resolve().orElseThrow();
                @SuppressWarnings("unchecked")
                LazyOptional<T> wrapped = (LazyOptional<T>) (Object) LazyOptional.of(() -> new ConditionalItemHandler(inner, conditional, this.worldPosition, side));
                return wrapped;
            }
            @SuppressWarnings("unchecked")
            LazyOptional<T> direct = (LazyOptional<T>) handler;
            return direct;
        }
        if (capability == ForgeCapabilities.ITEM_HANDLER) return super.getCapability(capability, side);
        if (capability == ForgeCapabilities.FLUID_HANDLER && !this.fluid) return super.getCapability(capability, side);
        if (capability == ForgeCapabilities.ENERGY && !this.power && !this.conductor) return super.getCapability(capability, side);
        return core.getCapability(capability, side);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("hasPos")) {
            this.cachedPosition = new BlockPos(tag.getInt("pX"), tag.getInt("pY"), tag.getInt("pZ"));
        }
        this.inventory = tag.getBoolean("inv");
        this.power = tag.getBoolean("power");
        this.conductor = tag.getBoolean("conductor");
        this.fluid = tag.getBoolean("fluid");
        this.moltenMetal = tag.getBoolean("metal");
        this.heat = tag.getBoolean("heat");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (this.cachedPosition != null) {
            tag.putBoolean("hasPos", true);
            tag.putInt("pX", this.cachedPosition.getX());
            tag.putInt("pY", this.cachedPosition.getY());
            tag.putInt("pZ", this.cachedPosition.getZ());
        }
        tag.putBoolean("inv", this.inventory);
        tag.putBoolean("power", this.power);
        tag.putBoolean("conductor", this.conductor);
        tag.putBoolean("fluid", this.fluid);
        tag.putBoolean("metal", this.moltenMetal);
        tag.putBoolean("heat", this.heat);
    }

    /** Original {@code IConditionalInvAccess} delegation with the proxy cell's own position. */
    static final class ConditionalItemHandler implements IItemHandler {
        private final IItemHandler delegate;
        private final IConditionalItemAccess core;
        private final BlockPos from;
        @Nullable
        private final Direction side;

        ConditionalItemHandler(IItemHandler delegate, IConditionalItemAccess core, BlockPos from, @Nullable Direction side) {
            this.delegate = delegate;
            this.core = core;
            this.from = from;
            this.side = side;
        }

        @Override public int getSlots() { return this.delegate.getSlots(); }
        @Override public ItemStack getStackInSlot(int slot) { return this.delegate.getStackInSlot(slot); }
        @Override public int getSlotLimit(int slot) { return this.delegate.getSlotLimit(slot); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!this.core.canInsertItem(this.from, slot, stack, this.side)) return stack;
            return this.delegate.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack stack = this.delegate.getStackInSlot(slot);
            if (!this.core.canExtractItem(this.from, slot, stack, this.side)) return ItemStack.EMPTY;
            return this.delegate.extractItem(slot, amount, simulate);
        }

        @Override public boolean isItemValid(int slot, ItemStack stack) {
            return this.core.canInsertItem(this.from, slot, stack, this.side) && this.delegate.isItemValid(slot, stack);
        }
    }
}
