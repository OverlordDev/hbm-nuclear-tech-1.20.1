package com.hbm.port.machine.mininglaser;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * One of the five original port parts. The top cell is {@code TileEntityProxyEnergy} (energy
 * only); the four side cells are {@code TileEntityProxyCombo().inventory().fluid()} (items and
 * fluid, no power), exactly like {@code MachineMiningLaser.createNewTileEntity}. The nodespaces
 * resolve proxies to the core, so a cable or duct touching a side cell subscribes the machine
 * itself.
 */
public class MiningLaserPartEntity extends BlockEntity implements IFluidProxy, IEnergyProxy {
    public MiningLaserPartEntity(BlockPos pos, BlockState state) {
        super(MiningLaserRegistration.MACHINE_MINING_LASER_PART_ENTITY.get(), pos, state);
    }

    private MiningLaserLayout.PortType type() {
        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof MiningLaserPartBlock)) return MiningLaserLayout.PortType.COMBO;
        return MiningLaserLayout.portType(state.getValue(MiningLaserPartBlock.DX), state.getValue(MiningLaserPartBlock.DY),
                state.getValue(MiningLaserPartBlock.DZ));
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) {
            if (capability == ForgeCapabilities.ITEM_HANDLER && this.type() != MiningLaserLayout.PortType.COMBO) {
                return super.getCapability(capability, side);
            }
            return core.getCapability(capability, side);
        }
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof MiningLaserPartBlock)) return null;
        BlockPos core = MiningLaserPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.type() == MiningLaserLayout.PortType.COMBO && this.core() instanceof MiningLaserEntity laser ? laser : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.type() == MiningLaserLayout.PortType.ENERGY && this.core() instanceof MiningLaserEntity laser ? laser : null;
    }
}
