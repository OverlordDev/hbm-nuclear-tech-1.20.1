package com.hbm.port.block.legacy3;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Invisible shell cell of the ported dummyable machines; renders nothing, carries a link to the core. */
public class Legacy3PartBlock extends BaseEntityBlock {
    public Legacy3PartBlock(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Legacy3PartEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Legacy3PartEntity part) || part.corePos() == null) return InteractionResult.PASS;
        BlockPos core = part.corePos();
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        BlockState coreState = level.getBlockState(core);
        if (coreState.getBlock() instanceof Legacy3MultiblockBlock block) {
            return block.handleUse(level, core, coreState, player, hand, pos);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && !Legacy3MultiblockBlock.BUILDING.get()
                && level.getBlockEntity(pos) instanceof Legacy3PartEntity part && part.corePos() != null) {
            Legacy3MultiblockBlock.dismantle(level, part.corePos(), true, null);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
