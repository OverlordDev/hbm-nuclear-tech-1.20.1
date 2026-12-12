package com.hbm.port.material.tool.ability;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Port of {@code com.hbm.handler.ability.IToolAreaAbility}.
 *
 * <p>All four original area abilities are ported with their exact level tables. Only RECURSION is
 * registered on the steel/titanium/cobalt tools (see {@code ToolRegistration}), but HAMMER,
 * HAMMER_FLAT and EXPLOSION remain available to the framework exactly as in the original.</p>
 */
public interface IToolAreaAbility extends IBaseAbility {
    /**
     * @return {@code true} to skip breaking the reference block (EXPLOSION does that: the explosion
     *         already removed it).
     */
    boolean onDig(int level, Level world, BlockPos pos, Player player, IAbilityTool tool);

    default boolean allowsHarvest(int level) {
        return true;
    }

    int SORT_ORDER_BASE = 0;

    // region handlers
    IToolAreaAbility NONE = new IToolAreaAbility() {
        @Override public String getName() { return ""; }
        @Override public int sortOrder() { return SORT_ORDER_BASE; }
        @Override public boolean onDig(int level, Level world, BlockPos pos, Player player, IAbilityTool tool) { return false; }
    };

    IToolAreaAbility RECURSION = new IToolAreaAbility() {
        /** Original {@code radiusAtLevel}. */
        int[] radiusAtLevel = { 3, 4, 5, 6, 7, 9, 10 };

        @Override public String getName() { return "tool.ability.recursion"; }
        @Override public boolean isAllowed() { return ToolAbilityConfig.abilityVein; }
        @Override public int levels() { return radiusAtLevel.length; }
        @Override public String getExtension(int level) { return " (" + radiusAtLevel[level] + ")"; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 1; }

        @Override
        public boolean onDig(int level, Level world, BlockPos pos, Player player, IAbilityTool tool) {
            BlockState state = world.getBlockState(pos);
            if (state.is(Blocks.STONE) && !ToolAbilityConfig.recursiveStone) return false;
            if (state.is(Blocks.NETHERRACK) && !ToolAbilityConfig.recursiveNetherrack) return false;

            Set<BlockPos> visited = new HashSet<>();
            recurse(world, pos, pos, player, tool, 0, radiusAtLevel[level], visited, state);
            return false;
        }

        private void recurse(Level world, BlockPos pos, BlockPos refPos, Player player, IAbilityTool tool,
                int depth, int radius, Set<BlockPos> visited, BlockState refState) {
            List<BlockPos> shuffledOffsets = new ArrayList<>(OFFSETS);
            Collections.shuffle(shuffledOffsets);

            for (BlockPos offset : shuffledOffsets) {
                breakExtra(world, pos.offset(offset), refPos, player, tool, depth, radius, visited, refState);
            }
        }

        private void breakExtra(Level world, BlockPos pos, BlockPos refPos, Player player, IAbilityTool tool,
                int depth, int radius, Set<BlockPos> visited, BlockState refState) {
            if (!visited.add(pos)) return;

            depth += 1;
            if (depth > ToolAbilityConfig.recursionDepth) return;

            // don't lose the ref block just yet
            if (pos.equals(refPos)) return;

            if (Math.sqrt(pos.distSqr(refPos)) > radius) return;

            BlockState state = world.getBlockState(pos);
            if (!isSameBlock(state, refState)) return;
            if (player.getMainHandItem().isEmpty()) return;

            tool.breakExtraBlock(world, pos, player, refPos);
            recurse(world, pos, refPos, player, tool, depth, radius, visited, refState);
        }

        List<BlockPos> OFFSETS = new ArrayList<>(3 * 3 * 3 - 1) {
            {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            if (dx != 0 || dy != 0 || dz != 0) add(new BlockPos(dx, dy, dz));
                        }
                    }
                }
            }
        };

        /**
         * 1.7.10 compared block plus metadata. 1.20.1 metadata is the block state, so the state is
         * compared instead; the one original exception is redstone ore, whose lit and unlit variants
         * shared metadata 0 and therefore chained together.
         */
        private boolean isSameBlock(BlockState state, BlockState refState) {
            if (state.getBlock() != refState.getBlock()) return false;
            if (state.getBlock() instanceof RedStoneOreBlock) return true;
            return state.equals(refState);
        }
    };

    IToolAreaAbility HAMMER = new IToolAreaAbility() {
        /** Original {@code rangeAtLevel}. */
        int[] rangeAtLevel = { 1, 2, 3, 4 };

        @Override public String getName() { return "tool.ability.hammer"; }
        @Override public boolean isAllowed() { return ToolAbilityConfig.abilityHammer; }
        @Override public int levels() { return rangeAtLevel.length; }
        @Override public String getExtension(int level) { return " (" + rangeAtLevel[level] + ")"; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 2; }

        @Override
        public boolean onDig(int level, Level world, BlockPos pos, Player player, IAbilityTool tool) {
            int range = rangeAtLevel[level];

            for (int a = pos.getX() - range; a <= pos.getX() + range; a++) {
                for (int b = pos.getY() - range; b <= pos.getY() + range; b++) {
                    for (int c = pos.getZ() - range; c <= pos.getZ() + range; c++) {
                        if (a == pos.getX() && b == pos.getY() && c == pos.getZ()) continue;
                        tool.breakExtraBlock(world, new BlockPos(a, b, c), player, pos);
                    }
                }
            }
            return false;
        }
    };

    IToolAreaAbility HAMMER_FLAT = new IToolAreaAbility() {
        /** Original {@code rangeAtLevel}. */
        int[] rangeAtLevel = { 1, 2, 3, 4 };

        @Override public String getName() { return "tool.ability.hammer_flat"; }
        @Override public boolean isAllowed() { return ToolAbilityConfig.abilityHammer; }
        @Override public int levels() { return rangeAtLevel.length; }
        @Override public String getExtension(int level) { return " (" + rangeAtLevel[level] + ")"; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 3; }

        @Override
        public boolean onDig(int level, Level world, BlockPos pos, Player player, IAbilityTool tool) {
            int range = rangeAtLevel[level];

            HitResult hit = player.pick(4.5D, 1.0F, false);
            if (!(hit instanceof BlockHitResult blockHit)) return true;

            int xRange = range;
            int yRange = range;
            int zRange = 0;
            switch (blockHit.getDirection()) {
                case DOWN, UP -> { yRange = 0; zRange = range; }
                case NORTH, SOUTH -> { xRange = range; zRange = 0; }
                case WEST, EAST -> { xRange = 0; zRange = range; }
            }

            for (int a = pos.getX() - xRange; a <= pos.getX() + xRange; a++) {
                for (int b = pos.getY() - yRange; b <= pos.getY() + yRange; b++) {
                    for (int c = pos.getZ() - zRange; c <= pos.getZ() + zRange; c++) {
                        if (a == pos.getX() && b == pos.getY() && c == pos.getZ()) continue;
                        tool.breakExtraBlock(world, new BlockPos(a, b, c), player, pos);
                    }
                }
            }
            return false;
        }
    };

    IToolAreaAbility EXPLOSION = new IToolAreaAbility() {
        /** Original {@code strengthAtLevel}. */
        float[] strengthAtLevel = { 2.5F, 5F, 10F, 15F };

        @Override public String getName() { return "tool.ability.explosion"; }
        @Override public boolean isAllowed() { return ToolAbilityConfig.abilityExplosion; }
        @Override public int levels() { return strengthAtLevel.length; }
        @Override public String getExtension(int level) { return " (" + strengthAtLevel[level] + ")"; }
        @Override public boolean allowsHarvest(int level) { return false; }
        @Override public int sortOrder() { return SORT_ORDER_BASE + 4; }

        /**
         * The original used {@code ExplosionNT} with ALLDROP, NOHURT and NOPARTICLE. 1.20.1 has no
         * drop-without-damage interaction mode, so this uses the BLOCK interaction, which drops all
         * blocks but can hurt entities; see {@code merge/abilities/NOTES.md}. No ported tool uses it.
         */
        @Override
        public boolean onDig(int level, Level world, BlockPos pos, Player player, IAbilityTool tool) {
            world.explode(player, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    strengthAtLevel[level], Level.ExplosionInteraction.BLOCK);
            return true;
        }
    };
    // endregion handlers

    IToolAreaAbility[] ABILITIES = { NONE, RECURSION, HAMMER, HAMMER_FLAT, EXPLOSION };

    static IToolAreaAbility getByName(String name) {
        for (IToolAreaAbility ability : ABILITIES) {
            if (ability.getName().equals(name)) return ability;
        }
        return NONE;
    }
}
