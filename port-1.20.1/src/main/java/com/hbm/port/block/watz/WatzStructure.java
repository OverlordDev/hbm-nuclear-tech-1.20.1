package com.hbm.port.block.watz;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

final class WatzStructure extends BaseEntityBlock {
    WatzStructure() { super(WatzRegistration.metal().noOcclusion().lightLevel(s -> 15)); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Checker(pos, state); }

    static final class Checker extends BlockEntity {
        Checker(BlockPos pos, BlockState state) { super(WatzRegistration.CHECKER.get(), pos, state); }
        @Override public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(3, 0, 3).expandTowards(0, 2, 0); }
    }

    static BlockState component(BlockPos offset) {
        int x = Math.abs(offset.getX()), z = Math.abs(offset.getZ());
        if (offset.equals(BlockPos.ZERO)) return WatzRegistration.STRUCT.get().defaultBlockState();
        if (x == 3 || z == 3 || x + z == 4) return WatzRegistration.END.get().defaultBlockState().setValue(StabilityBlock.BOLTED, true);
        return (x + z == 0 || x + z == 3 ? WatzRegistration.COOLER : WatzRegistration.ELEMENT).get().defaultBlockState();
    }

    static void check(Level level, BlockPos pos) {
        for (BlockPos offset : WatzBlock.CELLS) {
            if (level.getBlockState(pos.offset(offset)) != component(offset)) return;
        }
        WatzBlock.form(level, pos);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, WatzRegistration.CHECKER.get(), (world, pos, s, checker) -> {
            if (world.getGameTime() % 20 == 0) check(world, pos);
        });
    }
}
