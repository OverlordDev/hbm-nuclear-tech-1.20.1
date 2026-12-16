package com.hbm.port.block.rails;

import net.minecraft.util.Mth;

/**
 * Small mutable vector carrying the 1.7.10 {@code net.minecraft.util.Vec3} semantics used by the
 * original rail geometry: {@link #subtract(RailVec3)} returns {@code other - this},
 * {@link #normalize()} returns a new vector without mutating, and {@link #rotateAroundY(float)}
 * mutates in place.
 */
public final class RailVec3 {
    public double x;
    public double y;
    public double z;

    public RailVec3(double x, double y, double z) {
        this.x = x == -0.0D ? 0.0D : x;
        this.y = y == -0.0D ? 0.0D : y;
        this.z = z == -0.0D ? 0.0D : z;
    }

    public RailVec3 addVector(double dx, double dy, double dz) {
        return new RailVec3(x + dx, y + dy, z + dz);
    }

    /** 1.7.10 {@code Vec3.subtract}: returns the other vector minus this one. */
    public RailVec3 subtract(RailVec3 other) {
        return new RailVec3(other.x - x, other.y - y, other.z - z);
    }

    public double lengthVector() {
        return Math.sqrt(x * x + y * y + z * z);
    }

    public RailVec3 normalize() {
        double len = Math.sqrt(x * x + y * y + z * z);
        return len < 1.0E-4D ? new RailVec3(0.0D, 0.0D, 0.0D) : new RailVec3(x / len, y / len, z / len);
    }

    public void rotateAroundY(float angle) {
        float cos = Mth.cos(angle);
        float sin = Mth.sin(angle);
        double nx = x * (double) cos + z * (double) sin;
        double ny = y;
        double nz = z * (double) cos - x * (double) sin;
        x = nx;
        y = ny;
        z = nz;
    }

    /** 1.7.10 {@code Vec3.rotateAroundX}, used by the original train seat/dummy offsets. */
    public void rotateAroundX(float angle) {
        float cos = Mth.cos(angle);
        float sin = Mth.sin(angle);
        double ny = y * (double) cos + z * (double) sin;
        double nz = z * (double) cos - y * (double) sin;
        y = ny;
        z = nz;
    }
}
