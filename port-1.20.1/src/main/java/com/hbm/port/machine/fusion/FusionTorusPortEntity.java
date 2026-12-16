package com.hbm.port.machine.fusion;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.block.multiblock.DummyProxyEntity;
import com.hbm.port.fluid.HbmFluidTank;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the 25 non-core vessel port cells, the 1.20 counterpart of the original
 * {@code TileEntityProxyCombo().inventory().power().fluid()} dummy at metadata 6 and above.
 *
 * <p>The original {@code getPorts()} list marks 26 cells (the controller itself included); this
 * entity exists on the other 25. Migrated to the shared {@link DummyProxyEntity} layer in
 * {@code dummyable3} (inventory/power/fluid flags gate Forge capability delegation, and the
 * {@code getTE} metadata walk resolves the controller), while keeping the slice's
 * {@link IEnergyReceiver}/{@link IFluidStandardTransceiver} surface that the fusion networks
 * already talk to, so cables and pipes can attach to the outside of the vessel while the
 * controller sits in the centre of the ring.</p>
 */
public class FusionTorusPortEntity extends DummyProxyEntity implements IEnergyReceiver, IFluidStandardTransceiver {
    public FusionTorusPortEntity(BlockPos pos, BlockState state) {
        super(FusionRegistration.FUSION_TORUS_PORT_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }

    @Nullable
    public FusionTorusEntity core() {
        return this.getTE() instanceof FusionTorusEntity torus ? torus : null;
    }

    @Override public long getPower() { FusionTorusEntity core = core(); return core == null ? 0L : core.getPower(); }
    @Override public void setPower(long power) { FusionTorusEntity core = core(); if (core != null) core.setPower(power); }
    @Override public long getMaxPower() { return FusionTorusEntity.MAX_POWER; }
    @Override public boolean isLoaded() { FusionTorusEntity core = core(); return core != null && core.isLoaded(); }

    @Override public HbmFluidTank[] getAllTanks() { FusionTorusEntity core = core(); return core == null ? HbmFluidTank.EMPTY_ARRAY : core.getAllTanks(); }
    @Override public HbmFluidTank[] getSendingTanks() { FusionTorusEntity core = core(); return core == null ? HbmFluidTank.EMPTY_ARRAY : core.getSendingTanks(); }
    @Override public HbmFluidTank[] getReceivingTanks() { FusionTorusEntity core = core(); return core == null ? HbmFluidTank.EMPTY_ARRAY : core.getReceivingTanks(); }

    /** Every face of a port cell can accept a connection, like the original proxy dummies. */
    @Override
    public boolean canConnect(Direction side) {
        return true;
    }
}
