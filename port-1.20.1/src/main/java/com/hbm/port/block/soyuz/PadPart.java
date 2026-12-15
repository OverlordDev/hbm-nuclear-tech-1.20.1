package com.hbm.port.block.soyuz;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

final class PadPart extends BlockEntity implements IEnergyReceiver, IFluidStandardReceiver {
    BlockPos core;
    private boolean port;

    PadPart(BlockPos p, BlockState state) { super(SoyuzRegistration.PART.get(), p, state); }

    void bind(BlockPos pos) {
        core = pos;
        Direction dir = getBlockState().getValue(SoyuzBlock.FACING);
        BlockPos delta = worldPosition.subtract(core);
        port = ((SoyuzBlock) getBlockState().getBlock()).layout.port(delta.getX() * dir.getStepX() + delta.getZ() * dir.getStepZ(),
                delta.getY(), delta.getX() * dir.getStepZ() - delta.getZ() * dir.getStepX());
        setChanged();
    }

    PadEntity owner() {
        return core != null && level != null && level.getBlockEntity(core) instanceof PadEntity pad ? pad : null;
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (core != null) tag.putLong("core", core.asLong());
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("core")) bind(BlockPos.of(tag.getLong("core")));
    }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (port && cap == ForgeCapabilities.ITEM_HANDLER && owner() != null && owner().layout != Layout.LEGACY) {
            return owner().getCapability(cap, side);
        }
        return super.getCapability(cap, side);
    }
    @Override public boolean isLoaded() { return port && !isRemoved() && owner() != null; }
    @Override public boolean canConnect(Direction side) { return port; }
    @Override public boolean canConnect(HbmFluid type, Direction side) { return port; }
    @Override public long getPower() { return isLoaded() ? owner().power : 0; }
    @Override public long getMaxPower() { return isLoaded() ? owner().getMaxPower() : 0; }
    @Override public void setPower(long value) { if (isLoaded()) owner().setPower(value); }
    @Override public HbmFluidTank[] getAllTanks() { return isLoaded() ? owner().tanks : HbmFluidTank.EMPTY_ARRAY; }
    @Override public HbmFluidTank[] getReceivingTanks() { return getAllTanks(); }
}
