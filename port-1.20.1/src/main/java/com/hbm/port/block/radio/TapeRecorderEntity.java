package com.hbm.port.block.radio;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code com.hbm.tileentity.deco.TileEntityDecoTapeRecorder}. */
public class TapeRecorderEntity extends BlockEntity {
    private int rot = 0;

    TapeRecorderEntity(BlockPos pos, BlockState state) {
        super(RadioRegistration.TAPE_RECORDER_ENTITY.get(), pos, state);
    }

    public int getRotation() {
        if (level == null) return 0;
        if (level.getBlockState(worldPosition).getBlock() instanceof TapeRecorderBlock) {
            if (level.hasNeighborSignal(worldPosition)) {
                rot += 3;
                if (rot >= 360) rot -= 360;
                return rot;
            }
            rot = 0;
        }
        return 0;
    }
}
