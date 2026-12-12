package com.hbm.port.weapon.grenade;

/**
 * Port of {@code ItemGrenadeShell.EnumGrenadeShell}. The values are the original constructor
 * arguments: stack limit, draw duration in ticks, bounce modifier and throw force. The port splits
 * the 1.7.10 metadata item into one item per constant, so the ordinal is kept for NBT and the id
 * carries the original subtype name.
 */
public enum GrenadeShell {
    /** Bonus fragmentation. */
    FRAG("grenade_shell_frag", 4, 30, 0.5D, 1D, "frag"),
    /** Thrown farther. */
    STICK("grenade_shell_stick", 4, 43, 0.25D, 1.5D, "stick"),
    /** Casing with electronics for EMP/plasma. */
    TECH("grenade_shell_tech", 2, 30, 0.5D, 1D, "tech"),
    /** Nuka grenade casing for high yield grenades. */
    NUKE("grenade_shell_nuke", 1, 43, 0.25D, 1.5D, "nuke");

    private final String id;
    private final int stackLimit;
    private final int drawDuration;
    private final double bounce;
    private final double yeetForce;
    private final String texture;

    GrenadeShell(String id, int stackLimit, int drawDuration, double bounce, double yeetForce, String texture) {
        this.id = id;
        this.stackLimit = stackLimit;
        this.drawDuration = drawDuration;
        this.bounce = bounce;
        this.yeetForce = yeetForce;
        this.texture = texture;
    }

    /** Registry path, e.g. {@code grenade_shell_frag}. */
    public String id() { return id; }

    public int stackLimit() { return stackLimit; }

    /** {@code EnumGrenadeShell.getDrawDuration()}: ticks the original asked the player to hold. */
    public int drawDuration() { return drawDuration; }

    /** {@code EnumGrenadeShell.getBounce()}. */
    public double bounce() { return bounce; }

    /** {@code EnumGrenadeShell.getYeetForce()}, the throw velocity in blocks per tick. */
    public double yeetForce() { return yeetForce; }

    /** Original sprite suffix below {@code textures/items}, e.g. {@code grenade_shell.frag}. */
    public String texture() { return "grenade_shell." + texture; }

    /** Safe ordinal lookup, the 1.7.10 {@code EnumUtil.grabEnumSafely}. */
    public static GrenadeShell byOrdinal(int ordinal) {
        GrenadeShell[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }
}
