package com.hbm.port.block.wands;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Port of {@code com.hbm.blocks.machine.SpotlightBeam}. */
public class SpotlightBeamBlock extends BeamBaseBlock implements EntityBlock {
    public static final IntegerProperty COLOR = IntegerProperty.create("color", 0, 2);
    public static final int META_YELLOW = 0;
    public static final int META_GREEN = 1;
    public static final int META_BLUE = 2;

    SpotlightBeamBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(COLOR, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOR);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpotlightBeamEntity(pos, state);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide && !newState.is(this)) {
            for (Direction dir : getDirections(level, pos)) unpropagateBeam(level, pos, dir);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos fromPos, boolean moving) {
        if (level.isClientSide || neighborBlock instanceof SpotlightBeamBlock) return;
        for (Direction dir : getDirections(level, pos)) backPropagate(level, pos, dir, state.getValue(COLOR));
    }

    public static int flag(Direction direction) {
        return 1 << direction.get3DDataValue();
    }

    public static List<Direction> getDirections(Level world, BlockPos pos) {
        if (!(world.getBlockEntity(pos) instanceof SpotlightBeamEntity te)) return new ArrayList<>();
        return getDirections(te.metadata);
    }

    public static List<Direction> getDirections(int metadata) {
        List<Direction> directions = new ArrayList<>(6);
        for (Direction dir : Direction.values()) {
            if ((metadata & flag(dir)) == flag(dir)) directions.add(dir);
        }
        return directions;
    }

    /** Returns the final metadata, so the caller can optionally remove the block. */
    public static int setDirection(Level world, BlockPos pos, Direction dir, boolean state) {
        if (!(world.getBlockEntity(pos) instanceof SpotlightBeamEntity te)) return 0;
        int transformedMetadata = applyDirection(te.metadata, dir, state);
        te.metadata = transformedMetadata;
        te.setChanged();
        return transformedMetadata;
    }

    public static int applyDirection(int metadata, Direction direction, boolean state) {
        int bit = flag(direction);
        return state ? metadata | bit : metadata & ~bit;
    }

    /** Original {@code Spotlight.propagateBeam}; the length is decremented before placing each cell. */
    public static void propagateBeam(Level world, BlockPos origin, Direction dir, int distance, int color) {
        distance--;
        if (distance <= 0) return;
        BlockPos pos = origin.relative(dir);
        BlockState state = world.getBlockState(pos);
        if (!state.isAir()) return;
        if (!(state.getBlock() instanceof SpotlightBeamBlock)) {
            world.setBlock(pos, WandsRegistration.SPOTLIGHT_BEAM.get().defaultBlockState()
                    .setValue(COLOR, Math.max(0, Math.min(2, color))), 3);
        }
        if (setDirection(world, pos, dir, true) == 0) return;
        propagateBeam(world, pos, dir, distance, color);
    }

    /** Original {@code Spotlight.unpropagateBeam}. */
    public static void unpropagateBeam(Level world, BlockPos origin, Direction dir) {
        BlockPos pos = origin.relative(dir);
        if (!(world.getBlockState(pos).getBlock() instanceof SpotlightBeamBlock)) return;
        if (setDirection(world, pos, dir, false) == 0) {
            world.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        unpropagateBeam(world, pos, dir);
    }

    /** Original {@code Spotlight.backPropagate}: walk to a {@link BeamSource} and repropagate. */
    public static void backPropagate(Level world, BlockPos origin, Direction dir, int meta) {
        BlockPos pos = origin.relative(dir.getOpposite());
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BeamSource source) {
            propagateBeam(world, pos, dir, source.getBeamLength(), meta);
        } else if (!(state.getBlock() instanceof SpotlightBeamBlock)) {
            return;
        }
        backPropagate(world, pos, dir, meta);
    }
}
