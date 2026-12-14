package com.hbm.port.machine.converters;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineFunnel}: {@code Material.iron}, hardness 10,
 * resistance 20, no facing and a GUI. The original is a {@code BlockContainer} with a custom
 * renderer; the port uses a cube model with the original top, side and bottom textures.
 *
 * <p>Right-click opens the combinator funnel menu unless the player is sneaking, exactly like
 * {@code onBlockActivated}. Breaking the block drops the eighteen slots, the job the original did by
 * hand in {@code breakBlock}.</p>
 */
public class MachineFunnelBlock extends BaseEntityBlock {
    public MachineFunnelBlock(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineFunnelEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                ConverterRegistration.MACHINE_FUNNEL_ENTITY.get(), MachineFunnelEntity::serverTick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.getBlockEntity(pos) instanceof MachineFunnelEntity funnel) {
            player.openMenu(funnel);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof MachineFunnelEntity funnel) {
            Containers.dropContents(level, pos, funnel);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
