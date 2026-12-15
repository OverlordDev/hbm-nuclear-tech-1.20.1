package com.hbm.port.block.crane;

import com.hbm.port.block.conveyor.IConveyorItem;
import com.hbm.port.block.conveyor.IConveyorPackage;
import com.hbm.port.block.conveyor.IEnterableBlock;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.network.CraneBoxer} (the original "Conveyor Boxer"): items enter
 * from the input face, packages from every side; both are inserted into the 21 slots with the
 * remainder dropped. The block also keeps the original comparator output.
 */
public class CraneBoxerBlock extends CraneBlock implements IEnterableBlock {
    public CraneBoxerBlock(Properties properties) { super(properties); }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraneBoxerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CraneRegistration.CRANE_BOXER_ENTITY.get(), CraneBlockEntity::tick);
    }

    /** {@code CraneBoxer.canItemEnter}: the entry side has to be the input side. */
    @Override public boolean canItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        return level.getBlockState(pos).getValue(FACING) == dir;
    }

    @Override public void onItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        if (entity == null || entity.getItemStack().isEmpty()) return;
        if (level.getBlockEntity(pos) instanceof CraneBoxerEntity boxer) {
            boxer.enterItemStack(entity.getItemStack());
        }
    }

    @Override public boolean canPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) {
        return true;
    }

    @Override public void onPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) {
        if (entity == null) return;
        if (level.getBlockEntity(pos) instanceof CraneBoxerEntity boxer) {
            boxer.acceptPackage(java.util.List.of(entity.getItemStacks()));
        }
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Container container
                ? CraneTransfer.redstoneFromInventory(container) : 0;
    }
}
