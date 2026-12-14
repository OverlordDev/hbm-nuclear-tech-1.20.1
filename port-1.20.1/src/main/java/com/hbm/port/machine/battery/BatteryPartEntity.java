package com.hbm.port.machine.battery;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shell block entity of the battery socket, the FEnSU and the BAT9000. Every cell resolves to its
 * core, so a cable or duct touching any outer face of the volume subscribes the hidden core exactly
 * once per net. This is the port's replacement for {@code TileEntityProxyCombo}.
 */
public class BatteryPartEntity extends BlockEntity implements IEnergyProxy, IFluidProxy {
    public BatteryPartEntity(BlockPos pos, BlockState state) {
        super(BatteryRegistration.BATTERY_PART_ENTITY.get(), pos, state);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof BatteryPartBlock)) return null;
        BlockPos core = BatteryPartBlock.core(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof IEnergyHandler handler ? handler : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        return this.core() instanceof IFluidUser user ? user : null;
    }
}
