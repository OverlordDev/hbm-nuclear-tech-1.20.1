package com.hbm.port.block.door;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.generic.BlockNTMTrapdoor}, the steel trapdoor
 * ({@code ModBlocks.trapdoor_steel}: iron material, hardness 3, resistance 8, metal step sound).
 *
 * <p>The original differs from the vanilla trapdoor in three points, all carried over:</p>
 * <ol>
 * <li>it can be opened by hand although it is an iron trapdoor ({@code onBlockActivated} bypasses
 * the vanilla {@code Material.iron} guard and toggles meta bit 4 directly);</li>
 * <li>it acts as a ladder when it is open and the block below is a ladder
 * ({@code isLadder});</li>
 * <li>in that ladder case the collision box is 1/8 thick instead of the vanilla 3/16, flush with
 * the ladder ({@code getCollisionBoundingBoxFromPool}). The selection box stays at 3/16, exactly
 * like the original, which only overrode the collision box.</li>
 * </ol>
 *
 * <p>Because that collision depends on the block below, the block is registered with
 * {@code Properties.dynamicShape()}: without it 1.20.1 caches the collision box per state from an
 * empty block getter, where no ladder can be seen.</p>
 */
public class NTMTrapdoorBlock extends TrapDoorBlock {

    /** {@code float thickness = 0.125F} of {@code BlockNTMTrapdoor.getCollisionBoundingBoxFromPool}. */
    public static final double LADDER_THICKNESS = 0.125D;

    public NTMTrapdoorBlock(Properties properties) {
        super(properties, BlockSetType.IRON);
    }

    /** {@code BlockNTMTrapdoor.onBlockActivated}: always toggle, then the vanilla trapdoor sound. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        state = state.cycle(BlockStateProperties.OPEN);
        level.setBlock(pos, state, 2);
        if (state.getValue(BlockStateProperties.WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        this.playToggleSound(player, level, pos, state.getValue(BlockStateProperties.OPEN));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** {@code playAuxSFXAtEntity(1003)}: the iron trapdoor open/close pair at the vanilla pitch. */
    protected void playToggleSound(@Nullable Player player, Level level, BlockPos pos, boolean open) {
        level.playSound(player, pos, open ? SoundEvents.IRON_TRAPDOOR_OPEN : SoundEvents.IRON_TRAPDOOR_CLOSE,
                SoundSource.BLOCKS, 1.0F, level.random.nextFloat() * 0.1F + 0.9F);
    }

    /** {@code BlockNTMTrapdoor.isLadder}: open, and the block below is a ladder. */
    @Override public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        if (!state.getValue(BlockStateProperties.OPEN)) return false;
        BlockPos below = pos.below();
        return level.getBlockState(below).isLadder(level, below, entity);
    }

    /** {@code getCollisionBoundingBoxFromPool}: 1/8 panel on the hinge side while used as a ladder. */
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (!isLadderShape(state, level, pos)) return super.getCollisionShape(state, level, pos, context);
        double t = LADDER_THICKNESS;
        return switch (state.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
            case NORTH -> Shapes.box(0.0D, 0.0D, 1.0D - t, 1.0D, 1.0D, 1.0D);
            case SOUTH -> Shapes.box(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, t);
            case WEST -> Shapes.box(1.0D - t, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);
            case EAST -> Shapes.box(0.0D, 0.0D, 0.0D, t, 1.0D, 1.0D);
            default -> super.getCollisionShape(state, level, pos, context);
        };
    }

    /**
     * The same test as {@link #isLadder}, for the {@code BlockGetter} of the shape methods: a
     * {@code LevelReader} uses the full Forge ladder hook, a plain block getter falls back to the
     * {@code #minecraft:climbable} tag that the hook tests by default.
     */
    public static boolean isLadderShape(BlockState state, BlockGetter level, BlockPos pos) {
        if (!state.getValue(BlockStateProperties.OPEN)) return false;
        BlockPos below = pos.below();
        BlockState down = level.getBlockState(below);
        if (level instanceof LevelReader reader) return down.isLadder(reader, below, null);
        return down.is(BlockTags.CLIMBABLE);
    }
}
