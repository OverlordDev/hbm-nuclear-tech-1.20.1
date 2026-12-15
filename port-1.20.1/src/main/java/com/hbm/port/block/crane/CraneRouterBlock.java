package com.hbm.port.block.crane;

import com.hbm.port.block.conveyor.IConveyorItem;
import com.hbm.port.block.conveyor.IConveyorPackage;
import com.hbm.port.block.conveyor.IEnterableBlock;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.network.CraneRouter} (the original "Conveyor Sorter"): items and
 * packages enter from every side and are sorted onto the belts of the chosen sides.
 */
public class CraneRouterBlock extends CraneBlock implements IEnterableBlock {
    public CraneRouterBlock(Properties properties) { super(properties); }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraneRouterEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CraneRegistration.CRANE_ROUTER_ENTITY.get(), CraneBlockEntity::tick);
    }

    @Override public boolean canItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        return true;
    }

    @Override public void onItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity) {
        if (entity == null || entity.getItemStack().isEmpty()) return;
        if (level.getBlockEntity(pos) instanceof CraneRouterEntity router) {
            router.routeItem(entity.getItemStack().copy());
        }
    }

    @Override public boolean canPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) {
        return true;
    }

    @Override public void onPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity) {
        if (entity == null) return;
        if (level.getBlockEntity(pos) instanceof CraneRouterEntity router) {
            router.routePackage(entity.getItemStacks());
        }
    }
}
