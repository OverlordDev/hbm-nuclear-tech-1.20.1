package com.hbm.port.machine.converters;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.generic.BlockLayering} as used by
 * {@code ModBlocks.oil_spill}: up to eight layers, 2/16 per layer, no drops, replaceable.
 *
 * <p>The original block is registered with {@code Material.ground}, hardness 0.1, the snow step
 * sound, light opacity 0 and the {@code oil_spill} texture; its metadata {@code 0..7} is the layer
 * count minus one. The port uses the vanilla {@link BlockStateProperties#LAYERS} property
 * {@code 1..8}, so {@code layers = meta + 1} and the collision height is {@code layers / 8}.
 * {@code canPlaceBlockAt} is kept: no ice below, leaves count as support, a full oil layer counts as
 * support, otherwise the block below must be a solid renderer. On a neighbour change an unsupported
 * layer removes itself, exactly like {@code onNeighborBlockChange}.</p>
 *
 * <p>The drain is the only producer. The original block also had an item and a creative-tab entry;
 * the port registers no {@code BlockItem} because the block is a world effect with no drop
 * ({@code getItemDropped} returned null in the original as well). Documented in
 * {@code merge/converters/NOTES.md}.</p>
 */
public class OilSpillBlock extends Block {
    public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;

    public OilSpillBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LAYERS, 1));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYERS);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, state.getValue(LAYERS) / 8.0D, 1.0D);
    }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return this.getShape(state, level, pos, context);
    }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSurviveAt(level, pos);
    }

    /** {@code BlockLayering.canPlaceBlockAt}. */
    public static boolean canSurviveAt(LevelReader level, BlockPos pos) {
        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);
        if (below.is(Blocks.ICE) || below.is(Blocks.PACKED_ICE)) return false;
        if (below.is(BlockTags.LEAVES)) return true;
        if (below.is(ConverterRegistration.OIL_SPILL.get()) && below.getValue(LAYERS) == 8) return true;
        return below.isSolidRender(level, belowPos);
    }

    @Override public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour,
            LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }
}
