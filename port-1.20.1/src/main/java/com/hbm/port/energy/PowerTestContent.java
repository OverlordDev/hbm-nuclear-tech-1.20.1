package com.hbm.port.energy;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Test scaffolding for {@link PowerNodeGameTests}: a plain block whose block entity is either a
 * fake provider or a fake receiver, so the adjacency scan and the cable net can be exercised
 * against real block entities instead of object-only hooks.
 *
 * <p>These blocks have no item and are not in any creative tab; they exist only so the game tests
 * can place a provider/receiver next to a cable and check that power really moves through the
 * nodespace.</p>
 */
public final class PowerTestContent {
    private PowerTestContent() { }

    /** One block class for both roles; the role decides which block entity is created. */
    public static class PowerTestBlock extends BaseEntityBlock {
        private final boolean provider;

        public PowerTestBlock(boolean provider, Properties properties) {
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

    public static class ProviderEntity extends BlockEntity implements IEnergyProvider {
        public long power;
        public long maxPower = 1_000L;
        public long speed = 1_000L;
        public boolean loaded = true;
        public boolean connectable = true;

        public ProviderEntity(BlockPos pos, BlockState state) {
            this(EnergyRegistration.POWER_TEST_PROVIDER_ENTITY.get(), pos, state);
        }

        protected ProviderEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        @Override public long getPower() { return this.power; }
        @Override public void setPower(long power) { this.power = power; }
        @Override public long getMaxPower() { return this.maxPower; }
        @Override public long getProviderSpeed() { return this.speed; }
        @Override public boolean isLoaded() { return this.loaded && !this.isRemoved(); }
        @Override public boolean canConnect(Direction side) { return this.connectable; }
    }

    public static class ReceiverEntity extends BlockEntity implements IEnergyReceiver {
        public long power;
        public long maxPower = 1_000L;
        public long speed = 1_000L;
        public boolean loaded = true;
        public boolean connectable = true;

        public ReceiverEntity(BlockPos pos, BlockState state) {
            this(EnergyRegistration.POWER_TEST_RECEIVER_ENTITY.get(), pos, state);
        }

        protected ReceiverEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
            super(type, pos, state);
        }

        @Override public long getPower() { return this.power; }
        @Override public void setPower(long power) { this.power = power; }
        @Override public long getMaxPower() { return this.maxPower; }
        @Override public long getReceiverSpeed() { return this.speed; }
        @Override public boolean isLoaded() { return this.loaded && !this.isRemoved(); }
        @Override public boolean canConnect(Direction side) { return this.connectable; }
    }
}
