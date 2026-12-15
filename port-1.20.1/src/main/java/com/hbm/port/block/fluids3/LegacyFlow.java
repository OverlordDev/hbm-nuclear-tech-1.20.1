package com.hbm.port.block.fluids3;

import com.hbm.port.block.fluids3.Fluids3Registration.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** BlockFluidClassic and BlockFluidFinite use different rules for gravity and horizontal flow. */
record LegacyFlow(ServerLevel level, HazardBlock block) {
    private static final Direction[] SIDES = {Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH};
    private static final Direction[] FINITE = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private int amount(BlockPos pos) { return block.quanta(level.getBlockState(pos)); }

    private void put(BlockPos pos, int q, int flags) {
        if (q <= 0) level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        else if (level.setBlock(pos, block.amount(q), flags)) level.scheduleTick(pos, block, block.kind.delay());
    }

    void classic(BlockPos pos, int q) {
        int full = block.kind.capacity;
        if (q < full) {
            int supply = amount(pos.above()) > 0 ? full : 0;
            for (Direction side : SIDES) {
                BlockPos beside = pos.relative(side);
                supply = Math.max(supply, amount(beside.above()) > 0 ? full : amount(beside));
            }
            if (q != supply - 1) put(pos, q = supply - 1, Block.UPDATE_ALL);
        }
        if (spread(pos.below(), full - 1)) return;
        if (q <= 1 || (q < full && path(pos.below()))) return;
        if (amount(pos.above()) > 0) q = full;
        int best = 1000;
        int[] costs = new int[4];
        for (int i = 0; i < SIDES.length; i++) {
            costs[i] = cost(pos.relative(SIDES[i]), SIDES[i], 0);
            best = Math.min(best, costs[i]);
        }
        for (int i = 0; i < SIDES.length; i++) {
            if (costs[i] == best) spread(pos.relative(SIDES[i]), q - 1);
        }
    }

    private int cost(BlockPos pos, Direction direction, int depth) {
        if (!path(pos) || amount(pos) == block.kind.capacity) return 1000;
        if (path(pos.below())) return depth;
        int best = 1000;
        if (depth < 4) {
            for (Direction side : SIDES) {
                if (side != direction.getOpposite()) best = Math.min(best, cost(pos.relative(side), side, depth + 1));
            }
        }
        return best;
    }

    private boolean path(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(block)) return true;
        if (state.is(Blocks.WATER) || state.is(Blocks.LAVA)) return false;
        if (state.getBlock() instanceof HazardBlock other && (other.kind.lava() || other.kind == Kind.SULFURIC_ACID)) return false;
        return displaceable(state);
    }

    private boolean displaceable(BlockState state) {
        if (state.is(BlockTags.DOORS) || state.is(BlockTags.SIGNS) || state.is(Blocks.SUGAR_CANE)
                || state.is(BlockTags.PORTALS) || state.blocksMotion()) return false;
        return !(state.getBlock() instanceof HazardBlock other) || block.kind.density > other.kind.density;
    }

    private boolean spread(BlockPos pos, int q) {
        BlockState state = level.getBlockState(pos);
        if (state.is(block) || level.isOutsideBuildHeight(pos)) return false;
        if (!block.kind.lava() && block.kind != Kind.SULFURIC_ACID && state.liquid()) return false;
        if (!displaceable(state)) {
            if (!block.kind.lava() || !(state.canBeReplaced() || state.isFlammable(level, pos, Direction.UP))) return false;
        } else if (!state.isAir() && !state.liquid() && !state.is(Blocks.SNOW)) {
            Block.dropResources(state, level, pos, level.getBlockEntity(pos));
        }
        put(pos, q, Block.UPDATE_ALL);
        return true;
    }

    void finite(BlockPos pos, int q, RandomSource random) {
        BlockPos below = pos.below();
        if (level.isOutsideBuildHeight(below)) {
            put(pos, 0, Block.UPDATE_ALL);
            return;
        }
        int lower = amount(below);
        BlockState target = level.getBlockState(below);
        int full = block.kind.capacity;
        if (lower >= 0 && lower < full) {
            put(below, Math.min(full, lower + q), Block.UPDATE_ALL);
            q = Math.max(0, lower + q - full);
            put(pos, q, Block.UPDATE_CLIENTS);
        } else if (target.getBlock() instanceof HazardBlock other && other.kind.density < block.kind.density) {
            put(below, q, Block.UPDATE_ALL);
            level.setBlockAndUpdate(pos, target);
            return;
        } else if (erodes(target, random)) {
            put(below, q, Block.UPDATE_ALL);
            put(pos, 0, Block.UPDATE_ALL);
            return;
        }
        if (q <= 1) return;
        int total = q, count = 1;
        int[] amounts = new int[4];
        for (int i = 0; i < FINITE.length; i++) {
            BlockPos beside = pos.relative(FINITE[i]);
            if (erodes(level.getBlockState(beside), random)) put(beside, 0, Block.UPDATE_ALL);
            int n = amount(beside);
            amounts[i] = n < q - 1 ? n : -1;
            if (amounts[i] >= 0) {
                total += n;
                count++;
            }
        }
        if (count == 1) return;
        int each = total / count, remainder = total % count;
        for (int i = 0; i < FINITE.length; i++) {
            if (amounts[i] < 0) continue;
            int share = each;
            if (remainder == count || (remainder > 1 && random.nextInt(count - remainder) != 0)) {
                share++;
                remainder--;
            }
            if (share != amounts[i]) put(pos.relative(FINITE[i]), share, Block.UPDATE_CLIENTS);
            count--;
        }
        // The original writes metadata -1 for an empty center. Remove it instead of wrapping to 15.
        put(pos, each + (remainder > 0 ? 1 : 0), Block.UPDATE_CLIENTS);
    }

    private static boolean erodes(BlockState state, RandomSource random) {
        if (state.liquid()) return false;
        int resistance = (int) (float) (Math.sqrt(state.getBlock().getExplosionResistance()) * 3);
        return resistance < 1 || random.nextInt(resistance) == 0;
    }
}
