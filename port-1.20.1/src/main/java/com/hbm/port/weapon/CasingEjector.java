package com.hbm.port.weapon;

import java.util.HashMap;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.handler.CasingEjector}: the per-turret casing spawn motion and angular
 * randomness. Ids are assigned in construction order exactly like the original static counter.
 */
public class CasingEjector implements Cloneable {
    public static final HashMap<Integer, CasingEjector> mappings = new HashMap<>();
    private static int nextId = 0;

    private final int id;
    private Vec3 posOffset = new Vec3(0D, 0D, 0D);
    private Vec3 initialMotion = new Vec3(0D, 0D, 0D);
    private float randomYaw = 0F;
    private float randomPitch = 0F;

    public CasingEjector() {
        this.id = nextId++;
        mappings.put(this.id, this);
    }

    public CasingEjector setOffset(double x, double y, double z) {
        return setOffset(new Vec3(x, y, z));
    }

    public CasingEjector setOffset(Vec3 vec) {
        this.posOffset = vec;
        return this;
    }

    public CasingEjector setMotion(double x, double y, double z) {
        return setMotion(new Vec3(x, y, z));
    }

    public CasingEjector setMotion(Vec3 vec) {
        this.initialMotion = vec;
        return this;
    }

    public CasingEjector setAngleRange(float yaw, float pitch) {
        this.randomYaw = yaw;
        this.randomPitch = pitch;
        return this;
    }

    public int getId() { return this.id; }
    public Vec3 getOffset() { return this.posOffset; }
    public Vec3 getMotion() { return this.initialMotion; }
    public float getYawFactor() { return this.randomYaw; }
    public float getPitchFactor() { return this.randomPitch; }

    public static CasingEjector fromId(int id) {
        return mappings.get(id);
    }

    @Override
    public CasingEjector clone() {
        try {
            return (CasingEjector) super.clone();
        } catch (CloneNotSupportedException exception) {
            return new CasingEjector();
        }
    }
}
