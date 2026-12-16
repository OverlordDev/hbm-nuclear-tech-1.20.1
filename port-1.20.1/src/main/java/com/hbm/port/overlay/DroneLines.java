package com.hbm.port.overlay;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Particle-line data of the original {@code ParticleUtil.spawnDroneLine} callers: a start
 * point (the linkable's point, centred), the delta to the stored next waypoint and the
 * colour. The waypoint drew blue ({@code 0x0000ff}) on the client every second tick with
 * a red dust puff at the offset point; the drone crate drew cyan ({@code 0x00ffff}).
 */
public final class DroneLines {
    public static final int WAYPOINT_COLOR = 0x0000ff;
    public static final int CRATE_COLOR = 0x00ffff;

    private DroneLines() { }

    public record Line(Vec3 from, Vec3 delta, int color) {
        public Vec3 to() {
            return from.add(delta);
        }
    }

    /** Waypoint line: from the offset point ({@code getPoint()}) to the next waypoint. */
    @Nullable
    public static Line waypointLine(BlockPos point, int nextX, int nextY, int nextZ) {
        if (point == null || nextY == -1) return null;
        Vec3 from = new Vec3(point.getX() + 0.5, point.getY() + 0.5, point.getZ() + 0.5);
        Vec3 delta = new Vec3(nextX - point.getX(), nextY - point.getY(), nextZ - point.getZ());
        return new Line(from, delta, WAYPOINT_COLOR);
    }

    /** Crate line: from the block above the crate ({@code getPoint()}) to the next waypoint. */
    @Nullable
    public static Line crateLine(BlockPos point, int nextX, int nextY, int nextZ) {
        if (point == null || nextY == -1) return null;
        Vec3 from = new Vec3(point.getX() + 0.5, point.getY() + 0.5, point.getZ() + 0.5);
        Vec3 delta = new Vec3(nextX - point.getX(), nextY - point.getY(), nextZ - point.getZ());
        return new Line(from, delta, CRATE_COLOR);
    }
}
