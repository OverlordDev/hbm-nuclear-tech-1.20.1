package com.hbm.port.block.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Port of {@code api.hbm.conveyor.IEnterableBlock}, item half.
 *
 * <p>The original interface also declared the package methods {@code canPackageEnter} and
 * {@code onPackageEnter}; the package entity ({@code EntityMovingPackage}, used by the crate
 * system) is outside this slice, so only the two item methods are ported. The semantics are
 * untouched: the moving item calls {@code canItemEnter} with the side of the block it entered
 * through and only despawns when the block accepts it.</p>
 */
public interface IEnterableBlock {
    /**
     * Returns true if the moving item can enter from the given side. When this happens, the
     * IConveyorItem will call onItemEnter and despawn.
     */
    boolean canItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity);

    void onItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity);
}
