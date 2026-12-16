package com.hbm.port.api.multiblock;

import javax.annotation.Nullable;
import net.minecraft.world.level.block.Block;

/**
 * Core block of a {@code BlockDummyable} multiblock in the 1.20 port. The original
 * {@code com.hbm.interfaces.IMultiblock} was an empty deprecated marker; here it carries the
 * geometry the core block was placed with. Slice-local shapes (multi-box fracking/chungus)
 * implement {@link IDummyPart} on their shell blocks instead and keep their own shape class.
 */
public interface IMultiblock {
    /** Original {@code getDimensions()} + {@code getOffset()} + {@code getHeightOffset()}. */
    MultiblockShape shape();

    /** The invisible shell block filling every non-core cell, or {@code null} for single-block machines. */
    @Nullable Block dummyBlock();
}
