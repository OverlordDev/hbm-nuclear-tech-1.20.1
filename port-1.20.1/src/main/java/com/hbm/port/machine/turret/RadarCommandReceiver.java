package com.hbm.port.machine.turret;

import net.minecraft.world.entity.Entity;

/** Port of {@code com.hbm.tileentity.IRadarCommandReceiver}. */
public interface RadarCommandReceiver {
    boolean sendCommandPosition(int x, int y, int z);
    boolean sendCommandEntity(Entity target);
}
