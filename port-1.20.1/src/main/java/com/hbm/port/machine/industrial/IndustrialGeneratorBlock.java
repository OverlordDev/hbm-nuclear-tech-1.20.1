package com.hbm.port.machine.industrial;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineIGenerator}.
 *
 * <p>The original block is the "Industrial Generator Memorial": {@code getDimensions()} and
 * {@code getOffset()} are both zero, so the dummyable multiblock is a single block, and its tile
 * entity {@code TileEntityMachineIGenerator} overrides {@code updateEntity} with an empty body. It
 * therefore has <b>no fuel and no energy output at all</b>; the only data it holds is the original
 * 21-slot inventory inherited from {@code TileEntityMachineBase} and the
 * {@code container.iGenerator} name. The block also never opens the leftover
 * {@code ContainerIGenerator} (the call is commented out in the original), so this port keeps the
 * inventory but registers no menu or screen. That is the exact behaviour, not an omission.</p>
 *
 * <p>Hardness 5, resistance 10, and the original {@code setBlockTextureName("gold_block")} (a
 * vanilla gold block cube). The OBJ/TESR model is omitted like the other ported machines without
 * TESRs.</p>
 */
public class IndustrialGeneratorBlock extends BaseEntityBlock {
    public IndustrialGeneratorBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IndustrialGeneratorEntity(pos, state);
    }

    /** {@code onBlockActivated}: does nothing, but consumes the click unless sneaking. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        return player.isShiftKeyDown() ? InteractionResult.PASS : InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof IndustrialGeneratorEntity generator) Containers.dropContents(level, pos, generator);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
