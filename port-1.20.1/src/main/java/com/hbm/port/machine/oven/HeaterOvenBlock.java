package com.hbm.port.machine.oven;

import com.hbm.port.machine.firebox.HeaterOvenEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Port of {@code com.hbm.blocks.machine.HeaterOven}. */
public class HeaterOvenBlock extends OvenMachineBlock {
    /** Render state of the original {@code wasOn}: InnerBurning instead of Inner. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public HeaterOvenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, LIT); }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new HeaterOvenEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, OvenRegistration.HEATER_OVEN_ENTITY.get(), HeaterOvenEntity::serverTick);
    }
}
