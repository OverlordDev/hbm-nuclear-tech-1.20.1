package com.hbm.port.block.machines7;

import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

final class Part extends BlockEntity implements IEnergyProxy, IFluidProxy {
    BlockPos core;
    Part(BlockPos pos, BlockState state) { super(Machines7Registration.PART.get(), pos, state); }
    void bind(BlockPos pos) { core = pos; setChanged(); }
    MachineEntity machine() {
        return core != null && level != null && level.getBlockEntity(core) instanceof MachineEntity m
                && m.getBlockState().is(getBlockState().getBlock()) ? m : null;
    }
    private boolean port() {
        if (core == null || core.getY() != worldPosition.getY()) return false;
        Direction d = getBlockState().getValue(MachineBlock.FACE);
        if (core.relative(d, 8).equals(worldPosition)) return true;
        for (int z : new int[]{5, 7}) {
            BlockPos line = core.relative(d, z);
            if (line.relative(d.getClockWise()).equals(worldPosition) || line.relative(d.getCounterClockWise()).equals(worldPosition)) return true;
        }
        return false;
    }
    @Override public MachineEntity getEnergyHandler() { return port() ? machine() : null; }
    @Override public MachineEntity getFluidCore() { return getEnergyHandler(); }
    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER && port() && machine() != null) return machine().getCapability(cap, side);
        return super.getCapability(cap, side);
    }
    @Override protected void saveAdditional(CompoundTag nbt) { if (core != null) nbt.putLong("core", core.asLong()); }
    @Override public void load(CompoundTag nbt) { super.load(nbt); core = BlockPos.of(nbt.getLong("core")); }
}
