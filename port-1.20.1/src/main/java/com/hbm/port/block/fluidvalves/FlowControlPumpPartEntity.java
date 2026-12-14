package com.hbm.port.block.fluidvalves;

import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the two port cells of the flow control pump, the port of the original
 * {@code TileEntityProxyCombo().fluid()} on the dummy cells. Resolves to the core pump and exposes
 * only its role-specific view: the cell on the {@code FACING} side is the provider-only
 * {@link FlowControlPumpEntity#outView}, the opposite cell the receiver-only
 * {@link FlowControlPumpEntity#inView}.
 */
public class FlowControlPumpPartEntity extends BlockEntity implements IFluidProxy {
    public FlowControlPumpPartEntity(BlockPos pos, BlockState state) {
        super(FluidValvesRegistration.FLOW_CONTROL_PUMP_PART_ENTITY.get(), pos, state);
    }

    @Nullable public FlowControlPumpEntity getCore() {
        if (this.level == null || !(this.getBlockState().getBlock() instanceof FlowControlPumpPartBlock)) return null;
        BlockPos core = FlowControlPumpPartBlock.corePos(this.worldPosition, this.getBlockState());
        return this.level.getBlockEntity(core) instanceof FlowControlPumpEntity pump ? pump : null;
    }

    @Override @Nullable public IFluidUser getFluidCore() {
        FlowControlPumpEntity pump = this.getCore();
        if (pump == null) return null;
        return this.getBlockState().getValue(FlowControlPumpPartBlock.OUT) ? pump.outView : pump.inView;
    }
}
