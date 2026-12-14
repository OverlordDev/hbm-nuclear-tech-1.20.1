package com.hbm.port.block.cm;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Test scaffolding for {@link CustomMachineGameTests}, in the style of {@code FluidTestContent}
 * and {@code PowerTestContent}: a core-shaped block entity implementing the port energy receiver,
 * fluid receiver and item-handler capability so {@link CmPortEntity} forwarding and real
 * nodespace linkage can be exercised. No item, no loot table, no creative entry, not in the tag.
 */
public final class CmTestCore {
    private CmTestCore() { }

    public static class CoreBlock extends BaseEntityBlock {
        public CoreBlock(Properties properties) {
            super(properties);
        }

        @Override
        public RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        @Nullable
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new CoreEntity(pos, state);
        }
    }

    public static class CoreEntity extends BlockEntity implements IEnergyReceiver, IFluidStandardReceiver {
        public long power;
        public long maxPower = 1000L;
        public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.FLUE, 1000);
        public final ItemStackHandler items = new ItemStackHandler(1);
        private final LazyOptional<ItemStackHandler> itemHandler = LazyOptional.of(() -> this.items);

        public CoreEntity(BlockPos pos, BlockState state) {
            super(CustomMachineRegistration.CM_TEST_CORE_ENTITY.get(), pos, state);
        }

        @Override
        public long getPower() {
            return this.power;
        }

        @Override
        public void setPower(long power) {
            this.power = power;
        }

        @Override
        public long getMaxPower() {
            return this.maxPower;
        }

        @Override
        public boolean isLoaded() {
            return !this.isRemoved() && this.level != null;
        }

        @Override
        public HbmFluidTank[] getAllTanks() {
            return new HbmFluidTank[]{this.tank};
        }

        @Override
        public HbmFluidTank[] getReceivingTanks() {
            return this.getAllTanks();
        }

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
            if (!this.remove && capability == ForgeCapabilities.ITEM_HANDLER) return this.itemHandler.cast();
            return super.getCapability(capability, side);
        }

        @Override
        public void invalidateCaps() {
            super.invalidateCaps();
            this.itemHandler.invalidate();
        }
    }
}
