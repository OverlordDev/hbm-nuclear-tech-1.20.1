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
 * Port of {@code com.hbm.blocks.machine.MachineMicrowave}.
 *
 * <p>The original extends {@code BlockMachineBase} with {@code rotatable = true}, render type -1
 * and no opaque cube: the block itself is invisible and the OBJ microwave model is drawn by
 * {@code RenderMicrowave}. This slice uses the original {@code machine_microwave} texture on a
 * static cube instead and drops the horizontal facing state together with the TESR, documented in
 * {@code merge/keyforgemisc/NOTES.md}. Hardness 5, resistance 10, right-click opens the GUI and
 * breaking the block drops the three slots.</p>
 */
public class MicrowaveBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public MicrowaveBlock(Properties properties) {
        super(properties);
    }

    /** The original {@code tile.machine_microwave.name} key. */
    @Override public String getDescriptionId() { return "tile.machine_microwave.name"; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MicrowaveEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, KeyForgeMiscRegistration.MACHINE_MICROWAVE_ENTITY.get(), MicrowaveEntity::serverTick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MicrowaveEntity microwave) player.openMenu(microwave);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof MicrowaveEntity microwave) Containers.dropContents(level, pos, microwave);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
