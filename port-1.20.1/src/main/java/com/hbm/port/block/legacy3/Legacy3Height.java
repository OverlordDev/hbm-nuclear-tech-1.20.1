package com.hbm.port.block.legacy3;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Height check of {@code TileEntityMachineSatLink}/{@code TileEntityMachineTrackingRadar}
 * ({@code world.getHeightValue(x, z)}). The original dummyable cells returned false from
 * {@code isOpaqueCube}, so the machine itself never raised the legacy chunk heightmap; the port
 * uses the motion-blocking heightmap and skips the machine's own cells to keep that behaviour.
 */
final class Legacy3Height {
    private Legacy3Height() { }

    static int terrainHeight(Level level, int x, int z) {
        int min = level.getMinBuildHeight();
        int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, height - 1, z);
        while (height > min) {
            pos.setY(height - 1);
            BlockState state = level.getBlockState(pos);
            boolean ownMachine = state.isAir() || state.is(Legacy3Registration.LEGACY3_PART.get())
                    || state.getBlock() instanceof Legacy3MultiblockBlock;
            if (!ownMachine) break;
            height--;
        }
        return height;
    }
}
