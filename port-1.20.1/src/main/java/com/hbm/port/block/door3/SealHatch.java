package com.hbm.port.block.door3;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

final class SealHatch extends Block implements EntityBlock {
    SealHatch() { super(Properties.of().strength(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)); }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Cell(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != Door3Registration.CELL.get() ? null : (l, p, s, cell) -> ((Cell) cell).check();
    }

    static final class Cell extends BlockEntity {
        private BlockPos controller = BlockPos.ZERO;

        Cell(BlockPos pos, BlockState state) { super(Door3Registration.CELL.get(), pos, state); }

        void bind(BlockPos pos) { controller = pos.immutable(); setChanged(); }
        void check() {
            if (SealController.radius(level, controller) == 0) level.removeBlock(worldPosition, false);
        }

        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.putInt("x1", controller.getX());
            tag.putInt("y1", controller.getY());
            tag.putInt("z1", controller.getZ());
        }

        @Override public void load(CompoundTag tag) {
            super.load(tag);
            controller = new BlockPos(tag.getInt("x1"), tag.getInt("y1"), tag.getInt("z1"));
        }
    }
}
