package com.hbm.port.weapon;

import java.util.HashMap;

/**
 * Port of the spent-casing data of {@code com.hbm.particle.SpentCasing}: only the fields the
 * turrets use (type, colours, scale, bounce motion, max age and registry name). The client
 * particle renderer itself is not ported; {@link com.hbm.port.machine.turret.TurretCasings}
 * carries the same payload to the client where it is rendered with vanilla particles.
 */
public class SpentCasing implements Cloneable {
    public static final int COLOR_CASE_BRASS = 0xEBC35E;
    public static final int COLOR_CASE_EQUESTRIAN = 0x957BA0;
    public static final int COLOR_CASE_12GA = 0x757575;
    public static final int COLOR_CASE_4GA = 0xD8D8D8;
    public static final int COLOR_CASE_44 = 0x3E3E3E;
    public static final int COLOR_CASE_16INCH = 0xD89128;
    public static final int COLOR_CASE_16INCH_PHOS = 0xC8C8C8;
    public static final int COLOR_CASE_16INCH_NUKE = 0x495443;
    public static final int COLOR_CASE_40MM = 0x515151;

    public static final HashMap<String, SpentCasing> casingMap = new HashMap<>();

    public enum CasingType {
        STRAIGHT,
        BOTTLENECK,
        SHOTGUN
    }

    private String registryName = "CHANGEME";
    private float scaleX = 1F;
    private float scaleY = 1F;
    private float scaleZ = 1F;
    private int[] colors;
    private final CasingType type;
    private String bounceSound;
    private float bounceYaw = 1F;
    private float bouncePitch = 1F;
    private int maxAge = 240;

    public SpentCasing(CasingType type) {
        this.type = type;
    }

    public SpentCasing register(String name) {
        this.registryName = name;
        casingMap.put(name, this);
        return this;
    }

    public SpentCasing setScale(float scale) {
        return setScale(scale, scale, scale);
    }

    public SpentCasing setScale(float x, float y, float z) {
        this.scaleX = x;
        this.scaleY = y;
        this.scaleZ = z;
        return this;
    }

    public SpentCasing setColor(int... color) {
        this.colors = color;
        return this;
    }

    /** The original smoke setup had no effect on the client particle; kept as data no-op. */
    public SpentCasing setupSmoke(float chance, double lift, int duration, int nodeLife) {
        return this;
    }

    public SpentCasing setBounceMotion(float yaw, float pitch) {
        this.bounceYaw = yaw;
        this.bouncePitch = pitch;
        return this;
    }

    public SpentCasing setMaxAge(int age) {
        this.maxAge = age;
        return this;
    }

    public SpentCasing setSound(String bounce) {
        this.bounceSound = bounce;
        return this;
    }

    public String getName() { return this.registryName; }
    public CasingType getType() { return this.type; }
    public float getScaleX() { return this.scaleX; }
    public float getScaleY() { return this.scaleY; }
    public float getScaleZ() { return this.scaleZ; }
    public int[] getColors() { return this.colors; }
    public String getSound() { return this.bounceSound; }
    public float getBounceYaw() { return this.bounceYaw; }
    public float getBouncePitch() { return this.bouncePitch; }
    public int getMaxAge() { return this.maxAge; }

    public static SpentCasing fromName(String name) {
        return casingMap.get(name);
    }

    @Override
    public SpentCasing clone() {
        try {
            return (SpentCasing) super.clone();
        } catch (CloneNotSupportedException exception) {
            SpentCasing copy = new SpentCasing(this.type);
            copy.registryName = this.registryName;
            copy.scaleX = this.scaleX;
            copy.scaleY = this.scaleY;
            copy.scaleZ = this.scaleZ;
            copy.colors = this.colors;
            copy.bounceSound = this.bounceSound;
            copy.bounceYaw = this.bounceYaw;
            copy.bouncePitch = this.bouncePitch;
            copy.maxAge = this.maxAge;
            return copy;
        }
    }
}
