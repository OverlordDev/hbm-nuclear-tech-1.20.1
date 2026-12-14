package com.hbm.port.block.drone;

import net.minecraft.core.BlockPos;

public interface DroneLinkable {
    BlockPos getPoint();
    void setNextTarget(int x, int y, int z);
}
