package com.hbm.port.machine.radutil;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * Port of {@code com.hbm.blocks.machine.PowerDetector}: an iron block whose original metadata 0/1
 * is the {@code machine_detector_off}/{@code machine_detector} texture pair, and which emits a full
 * weak redstone signal (15) while metadata is 1. Hardness 5, resistance 10.
 *
 * <p>The 1.7.10 metadata flag becomes the vanilla {@link BlockStateProperties#POWERED} property,
 * which drives both the model variant and the weak signal, so the original
 * {@code isProvidingWeakPower} rule is preserved exactly.</p>
 */
public class PowerDetectorBlock extends BaseEntityBlock {
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    public PowerDetectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(POWERED, false));
    }

    /** The original {@code tile.machine_detector.name} key. */
    @Override public String getDescriptionId() { return "tile.machine_detector.name"; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(POWERED); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new DetectorEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, RadUtilRegistration.DETECTOR_ENTITY.get(), DetectorEntity::serverTick);
    }

    /** {@code canProvidePower}: true. */
    @Override public boolean isSignalSource(BlockState state) { return true; }

    /** {@code isProvidingWeakPower}: metadata 1 gives 15, anything else 0. */
    @Override public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(POWERED) ? 15 : 0;
    }
}
