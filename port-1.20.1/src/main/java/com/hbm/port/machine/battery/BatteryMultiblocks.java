package com.hbm.port.machine.battery;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

/**
 * Shared shell handling for the three battery multiblocks. A machine is one core block plus
 * {@link BatteryPartBlock} steel cells; destroying the core removes the shell, destroying a part
 * destroys the core, exactly like {@code BlockDummyable.breakBlock}/{@code removeAll}.
 */
public final class BatteryMultiblocks {
    /** Covers every shape in every facing; parts verify their own core tag. */
    private static final int MAX_DX = 4;
    private static final int MAX_DZ = 4;
    private static final int MAX_DY = 9;

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    private BatteryMultiblocks() { }

    public static void createParts(Level level, BatteryLayout.Kind kind, BlockPos core, Direction facing) {
        for (BlockPos pos : BatteryLayout.cells(kind, core, facing)) {
            if (pos.equals(core)) continue;
            level.setBlock(pos, BatteryRegistration.BATTERY_PART.get().defaultBlockState()
                    .setValue(BatteryPartBlock.DX, pos.getX() - core.getX() + BatteryPartBlock.DX_BIAS)
                    .setValue(BatteryPartBlock.DY, pos.getY() - core.getY())
                    .setValue(BatteryPartBlock.DZ, pos.getZ() - core.getZ() + BatteryPartBlock.DZ_BIAS), 3);
        }
    }

    /**
     * Removes every part whose stored offset points at {@code core}. The symmetric scan does not
     * need the facing, which is what allows a part to call this after the core has already gone.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (level.isClientSide || !level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).getBlock() instanceof BatteryMultiblockBlock) {
                level.destroyBlock(core, true);
            }
            for (int dx = -MAX_DX; dx <= MAX_DX; dx++) {
                for (int dy = 0; dy <= MAX_DY; dy++) {
                    for (int dz = -MAX_DZ; dz <= MAX_DZ; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState state = level.getBlockState(pos);
                        if (state.getBlock() instanceof BatteryPartBlock && BatteryPartBlock.core(pos, state).equals(core)) {
                            level.removeBlock(pos, false);
                        }
                    }
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
