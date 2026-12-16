package com.hbm.port.machine.keyforgemisc;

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
 * Port of {@code com.hbm.blocks.machine.MachineRTG}.
 *
 * <p>The original uses a custom {@code ISimpleBlockRenderingHandler} for the inventory model, an
 * invisible world block and the {@code RenderRTG} tile renderer with the {@code rtg} texture. This
 * slice uses the original {@code rtg} texture on a static cube and drops both renderers, documented
 * in {@code merge/keyforgemisc/NOTES.md}. Hardness 5, resistance 10, right-click opens the GUI and
 * breaking the block drops the fifteen pellet slots.</p>
 *
 * <p>The original block's unlocalized name is {@code machine_rtg_grey}, which is why the
 * description key is {@code tile.machine_rtg_grey.name} while the registry id stays
 * {@code machine_rtg}.</p>
 */
public class RtgBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public RtgBlock(Properties properties) {
        super(properties);
    }

    /** The original {@code tile.machine_rtg_grey.name} key. */
    @Override public String getDescriptionId() { return "tile.machine_rtg_grey.name"; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new RtgEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, KeyForgeMiscRegistration.MACHINE_RTG_ENTITY.get(), RtgEntity::serverTick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RtgEntity rtg) player.openMenu(rtg);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof RtgEntity rtg) Containers.dropContents(level, pos, rtg);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
