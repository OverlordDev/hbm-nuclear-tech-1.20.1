package com.hbm.port.item.lock;

import com.hbm.port.block.door.BlastDoorPartBlock;
import com.hbm.port.block.door.DoorRegistration;
import com.hbm.port.block.door2.GenericDoorBlock;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code CompatExternal.getCoreFromPos} for the lock items: the block entity at the
 * clicked position, resolved through the two dummyable families the port has.
 *
 * <p>The blast-door segments forward down their column to the core (the original
 * {@code TileEntityDummy} target), and the generic-door parts forward through their part
 * index to the core cell, exactly like the original {@code BlockDummyable.findCore}. Every
 * other block resolves to its own block entity. {@code ItemCounterfeitKeys} does not use
 * this: the original reads the tile entity at the clicked position directly.</p>
 */
public final class LockResolver {
    private LockResolver() { }

    /** The core block entity behind a clicked position, or {@code null} when there is none. */
    @Nullable
    public static BlockEntity core(Level level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        var state = level.getBlockState(pos);
        if (state.is(DoorRegistration.BLAST_DOOR_PART.get())) {
            BlockPos core = BlastDoorPartBlock.core(level, pos);
            if (core != null) return level.getBlockEntity(core);
        }
        if (entity == null) {
            BlockEntity doorCore = GenericDoorBlock.coreEntity(level, pos, state);
            if (doorCore != null) return doorCore;
        }
        return entity;
    }

    /** The lockable core behind a clicked position, or {@code null}. */
    @Nullable
    public static ILockable resolve(Level level, BlockPos pos) {
        return core(level, pos) instanceof ILockable lockable ? lockable : null;
    }

    /** The muffled-able core behind a clicked position, or {@code null}. */
    @Nullable
    public static IMuffled resolveMuffled(Level level, BlockPos pos) {
        return core(level, pos) instanceof IMuffled muffled ? muffled : null;
    }
}
