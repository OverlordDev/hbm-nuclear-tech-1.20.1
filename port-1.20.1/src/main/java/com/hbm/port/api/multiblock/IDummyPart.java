package com.hbm.port.api.multiblock;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One invisible dummy cell of a dummyable multiblock. The state knows where its core is, exactly
 * like the original dummy metadata (0-5) walked by {@code BlockDummyable.findCore}; the
 * {@code extra} flag (original metadata 6-11) marks the {@code makeExtra} port cells that carry a
 * {@code TileEntityProxyCombo}.
 */
public interface IDummyPart {
    /** The core position this shell belongs to, from this cell's own state. */
    BlockPos coreOf(BlockPos pos, BlockState state);

    /** The core block type, or {@code null} when one shell block serves several core types. */
    @Nullable Block coreBlock();

    /** Whether this cell is an original {@code makeExtra} port cell (metadata 6-11). */
    default boolean isExtra(BlockState state) { return false; }

    /** Original {@code isLegacyMonoblock}: an orphan is promoted to a lone core instead of removed. */
    default boolean isLegacyMonoblock() { return false; }
}
