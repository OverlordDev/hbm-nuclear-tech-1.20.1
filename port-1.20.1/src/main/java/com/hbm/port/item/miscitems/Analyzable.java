package com.hbm.port.item.miscitems;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.blocks.IAnalyzable}: blocks or block entities implementing this
 * interface return debug lines for the analysis tool. No existing ported block implements it yet;
 * the interface exists so future machine ports and tests can opt in.
 */
public interface Analyzable {
    List<String> getDebugInfo(Level level, BlockPos pos);
}
