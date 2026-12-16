package com.hbm.port.machine.converters;

import com.hbm.port.block.multiblock.DummyBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * One of the two invisible dummy cells behind the drain core, migrated to the shared dummyable
 * layer ({@code dummyable1}). The original {@code MachineDrain} dummy cells carried no tile
 * entity ({@code createNewTileEntity} returns {@code null} below core meta), so this shell has no
 * block entity either; interaction reaches the core through {@link DummyBlock#use}.
 */
public class MachineDrainPartBlock extends DummyBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Distance behind the core: 1 or 2, from the original dimensions {0, 0, 2, 0, 0, 0}. */
    public static final IntegerProperty STEP = IntegerProperty.create("step", 1, 2);

    public MachineDrainPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STEP, 1));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STEP);
    }

    @Override public Block coreBlock() { return ConverterRegistration.MACHINE_DRAIN.get(); }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(FACING), state.getValue(STEP));
    }
}
