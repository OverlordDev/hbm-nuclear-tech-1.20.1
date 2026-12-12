package com.hbm.port.missile;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One of the eight invisible cells around the launch pad core. The index selects the offset of
 * the cell inside the original 3 x 3 footprint, so a part can find its core after a reload without
 * storing coordinates. Every part owns a {@link LaunchPadPartEntity} that forwards energy, fluid
 * and item capabilities to the core, like the original {@code TileEntityProxyCombo} cells.
 */
public class LaunchPadPartBlock extends BaseEntityBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 7);
    /** Offsets of the eight parts from the core, in the original footprint order. */
    public static final int[] DX = {-1, 0, 1, -1, 1, -1, 0, 1};
    public static final int[] DZ = {-1, -1, -1, 0, 0, 1, 1, 1};

    public LaunchPadPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PART); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LaunchPadPartEntity(pos, state); }

    public static BlockPos core(BlockPos part, BlockState state) {
        int index = state.getValue(PART);
        return part.offset(-DX[index], 0, -DZ[index]);
    }

    public static BlockPos part(BlockPos core, int index) {
        return core.offset(DX[index], 0, DZ[index]);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof LaunchPadEntity pad) {
            if (!level.isClientSide && !player.isShiftKeyDown()) player.openMenu(pad);
            return player.isShiftKeyDown() ? InteractionResult.PASS : InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) LaunchPadBlock.dismantle(level, core(pos, state), true);
        super.onRemove(state, level, pos, next, moving);
    }
}
