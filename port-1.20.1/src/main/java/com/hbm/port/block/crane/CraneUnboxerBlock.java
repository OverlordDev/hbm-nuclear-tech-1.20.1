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
 * Port of {@code com.hbm.blocks.network.CraneUnboxer} (the original "Conveyor Unboxer"): single
 * items never enter; packages enter from the output side and are unpacked into slots 0..20.
 * The block also keeps the original comparator output.
 */
public class CraneUnboxerBlock extends CraneBlock implements IEnterableBlock {
    public CraneUnboxerBlock(Properties properties) { super(properties); }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraneUnboxerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CraneRegistration.CRANE_UNBOXER_ENTITY.get(), CraneBlockEntity::tick);
    }

    @Override public boolean canItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        return false;
    }

    @Override public void onItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) { }

    /** {@code CraneUnboxer.canPackageEnter}: the entry side has to be the output side. */
    @Override public boolean canPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) {
        Direction output = level.getBlockEntity(pos) instanceof CraneBlockEntity crane
                ? crane.getOutputSide() : level.getBlockState(pos).getValue(FACING).getOpposite();
        return output == dir;
    }

    @Override public void onPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) {
        if (entity == null) return;
        if (level.getBlockEntity(pos) instanceof CraneUnboxerEntity unboxer) {
            unboxer.acceptPackage(java.util.List.of(entity.getItemStacks()));
        }
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Container container
                ? CraneTransfer.redstoneFromInventory(container) : 0;
    }
}
