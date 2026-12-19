package com.hbm.port.client.placement;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Works out which cells a held machine block would fill, the way the original
 * {@code BlockDummyable.drawPlacementHighlight} did for its multiblocks, but by running the block's
 * own {@code getStateForPlacement} and {@code setPlacedBy} on a recording level, so it is right for
 * every machine whatever layout it uses.
 */
final class PlacementPreview {
    /** The placement identity a footprint was computed for; a new key means a new footprint. */
    record Key(Block block, BlockPos placePos, Direction face, Direction look, Direction horizontal, int hitX, int hitY, int hitZ) { }

    record Footprint(Key key, Set<BlockPos> cells) { }

    private static final org.slf4j.Logger LOGGER = com.mojang.logging.LogUtils.getLogger();
    private static boolean failed;
    private static Footprint cached;

    private PlacementPreview() { }

    @Nullable
    static Footprint footprint(Level level, Player player, InteractionHand hand, ItemStack stack, BlockItem item, BlockHitResult hit) {
        if (failed) return null;
        BlockPlaceContext ctx = item.updatePlacementContext(new BlockPlaceContext(player, hand, stack, hit));
        if (ctx == null) return null;
        BlockPos place = ctx.getClickedPos();
        Key key = new Key(item.getBlock(), place, hit.getDirection(), ctx.getNearestLookingDirection(), ctx.getHorizontalDirection(),
                (int) Math.floor((hit.getLocation().x - hit.getBlockPos().getX()) * 16),
                (int) Math.floor((hit.getLocation().y - hit.getBlockPos().getY()) * 16),
                (int) Math.floor((hit.getLocation().z - hit.getBlockPos().getZ()) * 16));
        if (cached != null && cached.key().equals(key)) return cached;
        cached = new Footprint(key, simulate(level, player, hand, stack.copy(), item, hit, place));
        return cached;
    }

    private static Set<BlockPos> simulate(Level level, Player player, InteractionHand hand, ItemStack stack, BlockItem item, BlockHitResult hit, BlockPos place) {
        BlockPos support = hit.getBlockPos();
        BlockState supportState = level.getBlockState(support);
        PlacementPreviewLevel preview;
        try {
            preview = new PlacementPreviewLevel(level, p -> p.equals(support) ? supportState : Blocks.AIR.defaultBlockState());
        } catch (Throwable t) {
            failed = true;
            LOGGER.warn("Placement outline is off: could not build the preview level", t);
            return Collections.emptySet();
        }
        Block block = item.getBlock();
        try {
            BlockPlaceContext ctx = item.updatePlacementContext(new BlockPlaceContext(preview, player, hand, stack, hit));
            BlockState state = ctx == null ? null : block.getStateForPlacement(ctx);
            if (state == null) return Collections.emptySet();
            preview.setBlock(place, state, 11);
            block.setPlacedBy(preview, place, state, player, stack);
        } catch (Throwable t) {
            // A machine that needs the real server leaves the cells it reached; that is still its footprint.
        }
        Set<BlockPos> cells = new LinkedHashSet<>();
        preview.changes().forEach((pos, written) -> { if (!written.isAir()) cells.add(pos); });
        return cells;
    }

    /** True when every cell can be built over in the real world, like the original {@code checkSpace}. */
    static boolean fits(Level level, Set<BlockPos> cells, ItemStack stack, Player player, InteractionHand hand, BlockItem item, BlockHitResult hit) {
        BlockPlaceContext ctx = item.updatePlacementContext(new BlockPlaceContext(player, hand, stack, hit));
        if (ctx == null) return false;
        try {
            if (item.getBlock().getStateForPlacement(ctx) == null) return false;
        } catch (Throwable t) {
            return false;
        }
        for (BlockPos p : cells) {
            if (level.isOutsideBuildHeight(p) || !level.getWorldBorder().isWithinBounds(p) || !level.getBlockState(p).canBeReplaced()) return false;
        }
        return true;
    }
}
