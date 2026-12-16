package com.hbm.port.world.world2;

import com.hbm.port.block.reactorleft.DestroyedZirnoxBlock;
import com.hbm.port.machine.rbmk.RbmkDebrisBlock;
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
 * {@code ModBlocks.leaves_layer} (the only layering block this slice registers; the oil spill
 * already lives in the converters slice and keeps its own {@code OilSpillBlock}).
 *
 * <p>Exact original values: grass step sound, hardness 0.1 (legacy effective resistance 0.1),
 * light opacity 0, no drops ({@code getItemDropped} null), replaceable, no collision for
 * metadata 0. The legacy metadata 0..7 is the vanilla {@link BlockStateProperties#LAYERS}
 * property 1..8. The original selection box height is {@code 2 * (1 + meta) / 16} =
 * {@code layers / 8}; the original collision box height is {@code meta * 0.125} =
 * {@code (layers - 1) / 8} (zero for metadata 0, so that state has no collision shape).
 * {@code canPlaceBlockAt} accepts RBMK debris and destroyed Zirnox cores, rejects ice and
 * packed ice, accepts leaves, a full layer of itself, or any solid-render block below; a
 * neighbour change removes an unsupported layer without drops.</p>
 */
public class LeavesLayerBlock extends Block {
    public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;

    public LeavesLayerBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(LAYERS, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LAYERS);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, state.getValue(LAYERS) / 8.0D, 1.0D);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int layers = state.getValue(LAYERS);
        if (layers <= 1) return Shapes.empty();
        return Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, (layers - 1) / 8.0D, 1.0D);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSurviveAt(level, pos);
    }

    /** {@code BlockLayering.canPlaceBlockAt}. */
    public static boolean canSurviveAt(LevelReader level, BlockPos pos) {
        BlockPos belowPos = pos.below();
        BlockState below = level.getBlockState(belowPos);
        Block block = below.getBlock();
        if (block instanceof RbmkDebrisBlock || block instanceof DestroyedZirnoxBlock) return true;
        if (below.is(Blocks.ICE) || below.is(Blocks.PACKED_ICE)) return false;
        if (below.is(BlockTags.LEAVES)) return true;
        if (below.is(World2Registration.LEAVES_LAYER.get()) && below.getValue(LAYERS) == 8) return true;
        return below.isSolidRender(level, belowPos);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                  BlockPos pos, BlockPos neighbourPos) {
        return !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }
}
