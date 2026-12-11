package com.hbm.port.fluid;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidProvider;
import com.hbm.port.api.fluid.IFluidReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Test scaffolding for {@link FluidNodeGameTests} and {@link FluidDuctGameTests}: a plain block
 * whose block entity is either a fake provider or a fake receiver with a hardcoded FLUE tank, so
 * the adjacency scan and the duct net can be exercised against real block entities.
 *
 * <p>These blocks have no item, no loot table and no creative tab entry; they exist only so the
 * game tests can place a provider/receiver next to a duct and check that fluid really moves
 * through the nodespace.</p>
 */
public final class FluidTestContent {
    public static final int TANK_CAPACITY = 1_000;

    private FluidTestContent() { }

    public static class FluidTestBlock extends BaseEntityBlock {
        private final boolean provider;

        public FluidTestBlock(boolean provider, Properties properties) {
            super(properties);
            this.provider = provider;
        }

        @Override
        public RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return this.provider ? new ProviderEntity(pos, state) : new ReceiverEntity(pos, state);
        }
    }

    public static class ProviderEntity extends BlockEntity implements IFluidProvider {
        public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.FLUE, TANK_CAPACITY);
        private final HbmFluidTank[] tanks = {this.tank};
        public long speed = 1_000_000_000L;
        public boolean loaded = true;
        public boolean connectable = true;

        public ProviderEntity(BlockPos pos, BlockState state) {
            this(FluidRegistration.FLUID_TEST_PROVIDER_ENTITY.get(), pos, state);
        }

        protected ProviderEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        @Override
        public HbmFluidTank[] getAllTanks() {
            return this.tanks;
        }

        @Override
        public long getFluidAvailable(HbmFluid type, int pressure) {
            return this.tank.getTankType() == type && this.tank.getPressure() == pressure ? this.tank.getFill() : 0;
        }

        @Override
        public void useUpFluid(HbmFluid type, int pressure, long amount) {
            if (this.tank.getTankType() == type && this.tank.getPressure() == pressure) {
                this.tank.setFill(this.tank.getFill() - (int) Math.min(amount, this.tank.getFill()));
            }
        }

        @Override
        public long getProviderSpeed(HbmFluid type, int pressure) {
            return this.speed;
        }

        @Override
        public int[] getProvidingPressureRange(HbmFluid type) {
            return this.tank.getTankType() == type ? new int[] {this.tank.getPressure(), this.tank.getPressure()} : DEFAULT_PRESSURE_RANGE;
        }

        @Override
        public boolean isLoaded() {
            return this.loaded && !this.isRemoved();
        }

        @Override
        public boolean canConnect(HbmFluid type, Direction side) {
            return this.connectable && side != null && type == this.tank.getTankType();
        }
    }

    public static class ReceiverEntity extends BlockEntity implements IFluidReceiver {
        public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.FLUE, TANK_CAPACITY);
        private final HbmFluidTank[] tanks = {this.tank};
        public long speed = 1_000_000_000L;
        public boolean loaded = true;
        public boolean connectable = true;

        public ReceiverEntity(BlockPos pos, BlockState state) {
            this(FluidRegistration.FLUID_TEST_RECEIVER_ENTITY.get(), pos, state);
        }

        protected ReceiverEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        @Override
        public HbmFluidTank[] getAllTanks() {
            return this.tanks;
        }

        @Override
        public long transferFluid(HbmFluid type, int pressure, long amount) {
            if (this.tank.getTankType() != type || this.tank.getPressure() != pressure) return amount;
            int accepted = (int) Math.min(amount, this.tank.getMaxFill() - this.tank.getFill());
            this.tank.setFill(this.tank.getFill() + accepted);
            return amount - accepted;
        }

        @Override
        public long getDemand(HbmFluid type, int pressure) {
            return this.tank.getTankType() == type && this.tank.getPressure() == pressure ? this.tank.getMaxFill() - this.tank.getFill() : 0;
        }

        @Override
        public long getReceiverSpeed(HbmFluid type, int pressure) {
            return this.speed;
        }

        @Override
        public int[] getReceivingPressureRange(HbmFluid type) {
            return this.tank.getTankType() == type ? new int[] {this.tank.getPressure(), this.tank.getPressure()} : DEFAULT_PRESSURE_RANGE;
        }

        @Override
        public boolean isLoaded() {
            return this.loaded && !this.isRemoved();
        }

        @Override
        public boolean canConnect(HbmFluid type, Direction side) {
            return this.connectable && side != null && type == this.tank.getTankType();
        }
    }
}
