package com.hbm.port.block.deco2;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

final class CabinetBlock extends PropBlock implements EntityBlock {
    CabinetBlock() { super(Kind.CABINET); }

    @Override public CabinetEntity newBlockEntity(BlockPos pos, BlockState state) { return new CabinetEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != Deco2PropsRegistration.CABINET.get() ? null
                : (world, pos, block, entity) -> ((CabinetEntity) entity).tick();
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() || !(level.getBlockEntity(pos) instanceof CabinetEntity cabinet)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (!cabinet.accessible(player)) return InteractionResult.PASS;
            player.openMenu(cabinet);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !next.is(this) && level.getBlockEntity(pos) instanceof CabinetEntity cabinet) {
            Containers.dropContents(level, pos, cabinet);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
