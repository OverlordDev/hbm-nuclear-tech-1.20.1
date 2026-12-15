package com.hbm.port.block.rails;

import net.minecraft.core.Direction;

final class RailMath {
    private RailMath() { }

    static double clamp(double value, double min, double max) {
        return value < min ? min : (value > max ? max : value);
    }

    /** 1.7.10 {@code MathHelper.wrapAngleTo180_double}. */
    static double wrapAngleTo180(double angle) {
        angle %= 360.0D;
        if (angle >= 180.0D) angle -= 360.0D;
        if (angle < -180.0D) angle += 360.0D;
        return angle;
    }

    /** Original {@code EntityRailCarBase.generateYaw}. */
    static float generateYaw(RailVec3 front, RailVec3 back) {
        double deltaX = front.x - back.x;
        double deltaZ = front.z - back.z;
        double radians = -Math.atan2(deltaX, deltaZ);
        return (float) wrapAngleTo180(radians * 180.0D / Math.PI);
    }

    /** Original {@code BobMathUtil.angularDifference}. */
    static double angularDifference(double alpha, double beta) {
        double delta = (beta - alpha + 180.0D) % 360.0D - 180.0D;
        return delta < -180.0D ? delta + 360.0D : delta;
    }

    /** 1.7.10 {@code MultiblockHandlerXR.rotate}; arrays are {@code {up, down, north, south, west, east}}. */
    static int[] rotate(int[] dim, Direction dir) {
        if (dir == Direction.SOUTH) return dim;
        if (dir == Direction.NORTH) return new int[] {dim[0], dim[1], dim[3], dim[2], dim[5], dim[4]};
        if (dir == Direction.EAST) return new int[] {dim[0], dim[1], dim[5], dim[4], dim[2], dim[3]};
        if (dir == Direction.WEST) return new int[] {dim[0], dim[1], dim[4], dim[5], dim[3], dim[2]};
        return dim;
    }
}
