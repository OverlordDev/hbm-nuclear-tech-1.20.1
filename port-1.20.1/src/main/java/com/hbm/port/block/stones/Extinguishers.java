package com.hbm.port.block.stones;

import com.hbm.port.machine.rbmk.RbmkDebrisBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The block side of the fire extinguisher bullets ({@code XFactoryTool.LAMBDA_WATER_HIT}, {@code LAMBDA_FOAM_HIT},
 * {@code LAMBDA_SAND_HIT}): foam and boron sand pile up one layer per hit and turn into a full block after the
 * seventh, water washes foam away, fire is put out.
 */
public final class Extinguishers {
    private Extinguishers() { }

    private static boolean isFire(BlockState state) {
        return state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(BlockTags.FIRE);
    }

    private static void hiss(Level level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 1F, 1.5F + level.random.nextFloat() * 0.5F);
    }

    /** {@code LAMBDA_WATER_HIT}: removes fire and foam in the 3x3x3 around the hit block; true when something fizzled. */
    public static boolean water(Level level, BlockPos origin, double x, double y, double z) {
        boolean fizz = false;
        Block foamLayer = StonesRegistration.block("foam_layer");
        Block foamBlock = StonesRegistration.block("block_foam");
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-1, -1, -1), origin.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(p);
            if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(foamLayer) || state.is(foamBlock)) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                fizz = true;
            }
        }
        if (fizz) hiss(level, x, y, z);
        return fizz;
    }

    /** {@code LAMBDA_FOAM_HIT}: puts out fire around the hit and stacks a foam layer. */
    public static void foam(Level level, BlockPos hit, Direction face, double x, double y, double z) {
        boolean fizz = false;
        for (BlockPos p : BlockPos.betweenClosed(hit.offset(-1, -1, -1), hit.offset(1, 1, 1))) {
            if (isFire(level.getBlockState(p))) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                fizz = true;
            }
        }
        BlockPos at = level.random.nextBoolean() ? hit.relative(face) : hit;
        stack(level, at, StonesRegistration.block("foam_layer"), StonesRegistration.block("block_foam"), true);
        if (fizz) hiss(level, x, y, z);
    }

    /** {@code LAMBDA_SAND_HIT}: stacks a boron sand layer; fire it lands on hisses. */
    public static void sand(Level level, BlockPos hit, Direction face, double x, double y, double z) {
        BlockPos at = level.random.nextBoolean() ? hit.relative(face) : hit;
        boolean fire = isFire(level.getBlockState(at));
        if (stack(level, at, StonesRegistration.block("sand_boron_layer"), StonesRegistration.block("sand_mix"), false) && fire) {
            hiss(level, x, y, z);
        }
    }

    /** Adds one layer (or starts one); the seventh stacked layer becomes the full block. */
    static boolean stack(Level level, BlockPos at, Block layer, Block full, boolean replaceOnly) {
        BlockState state = level.getBlockState(at);
        if (state.is(layer)) {
            int layers = state.getValue(BlockStateProperties.LAYERS);
            level.setBlock(at, layers < 7 ? state.setValue(BlockStateProperties.LAYERS, layers + 1) : full.defaultBlockState(), 3);
            return true;
        }
        if (!state.canBeReplaced() || !layer.defaultBlockState().canSurvive(level, at)) return false;
        level.setBlock(at, layer.defaultBlockState(), 3);
        return true;
    }
}
