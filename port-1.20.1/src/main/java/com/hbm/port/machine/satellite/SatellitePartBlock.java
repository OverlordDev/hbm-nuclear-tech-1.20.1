package com.hbm.port.machine.satellite;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Invisible shell cell of the three multiblocks of this slice: the 3 x 3 x 5 large radar, the
 * 3 x 3 x 1 cargo landing pad and the 2 x 2 x 1 radar screen. Every cell carries a
 * {@link SatellitePartEntity} that remembers its core, so breaking a shell dismantles the whole
 * machine like the original dummyable blocks.
 */
public class SatellitePartBlock extends BaseEntityBlock {
    public SatellitePartBlock(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    /** The large radar's four {@code getAllPorts} cells forward the core's redstone output. */
    @Override public boolean isSignalSource(BlockState state) { return true; }

    @Override
    public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.core.Direction direction) {
        if (level.getBlockEntity(pos) instanceof SatellitePartEntity part && part.isPort()
                && part.coreEntity() instanceof RadarEntity radar) {
            return radar.getRedPower();
        }
        return 0;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SatellitePartEntity(pos, state);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SatellitePartEntity part)) return InteractionResult.PASS;
        BlockEntity core = part.coreEntity();
        if (core instanceof MenuProvider provider) {
            if (!level.isClientSide && !player.isShiftKeyDown()) player.openMenu(provider);
            return player.isShiftKeyDown() ? InteractionResult.PASS : InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof SatellitePartEntity part && part.corePos() != null) {
                SatelliteMultiblockBlock.dismantle(level, part.corePos(), true, null);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
