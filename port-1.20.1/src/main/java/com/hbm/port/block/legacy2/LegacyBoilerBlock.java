package com.hbm.port.block.legacy2;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Port of {@code com.hbm.blocks.machine.MachineBoiler}: the old boiler, a passive directional
 * cube with no tile entity, no GUI and no processing. In 1.7.10 the facing metadata 2..5 held the
 * front face; the three visible faces are {@code machine_boiler_front} (facing),
 * {@code machine_boiler_side} and {@code machine_boiler_base} on top and bottom. The lit front
 * texture is unreachable in the original because only {@code MachineBoiler(false)} is registered.
 *
 * <p>The original {@code getDrops} always returned a stack of 3 + rand(4) steel scraps
 * (no block drop); the port loot table expresses that as {@code hbm:scraps} with
 * {@code Damage:30} and a uniform count of 3..6.</p>
 */
public class LegacyBoilerBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public LegacyBoilerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
}
