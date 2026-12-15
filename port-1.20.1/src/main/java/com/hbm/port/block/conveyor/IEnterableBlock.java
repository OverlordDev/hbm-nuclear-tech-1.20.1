package com.hbm.port.block.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Port of {@code api.hbm.conveyor.IEnterableBlock}, both halves.
 *
 * <p>The semantics are the original ones: a moving item or package calls {@code canItemEnter} /
 * {@code canPackageEnter} with the side of the block it entered through and only despawns when
 * the block accepts it and {@code onItemEnter} / {@code onPackageEnter} has taken the stacks.</p>
 */
public interface IEnterableBlock {
    /**
     * Returns true if the moving item can enter from the given side. When this happens, the
     * IConveyorItem will call onItemEnter and despawn.
     */
    boolean canItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity);

    void onItemEnter(Level level, BlockPos pos, Direction dir, IConveyorItem entity);

    /** Returns true if the moving package can enter from the given side; see {@link #canItemEnter}. */
    boolean canPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity);

    void onPackageEnter(Level level, BlockPos pos, Direction dir, IConveyorPackage entity);
}
