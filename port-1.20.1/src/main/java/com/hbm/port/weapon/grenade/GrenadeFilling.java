package com.hbm.port.weapon.grenade;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Port of {@code ItemGrenadeFilling.EnumGrenadeFilling}. The declaration order is the original one
 * because the assembly NBT stores the ordinal; ids, body/label colours and compatible shells are the
 * original constructor values.
 *
 * <p>Eleven of the thirteen fillings have their effect ported. {@link #NUCLEAR_DEMO} and
 * {@link #SCHRAB} are present as items but keep a {@code null} effect: the first needs the 1.7.10
 * {@code ExplosionVNT} block allocator with {@code BlockMutatorFire}, the second the unported
 * {@code EntityNukeExplosionMK3}/{@code EntityCloudFleija}. Their recipes need unported ingredients
 * anyway, so they are creative-only.</p>
 */
public enum GrenadeFilling {
    POWDER("grenade_filling_powder", 0x424242, 0x939176, "powder", "powder", GrenadeShell.FRAG, GrenadeShell.STICK),
    HE("grenade_filling_he", 0x595533, 0xA49D62, "he", "he", GrenadeShell.FRAG, GrenadeShell.STICK),
    DEMO("grenade_filling_demo", 0x595533, 0xDD4029, "demo", "demo", GrenadeShell.FRAG, GrenadeShell.STICK),
    INC("grenade_filling_inc", 0x5A5A5A, 0xFF5F21, "inc", "inc", GrenadeShell.FRAG, GrenadeShell.STICK),
    WP("grenade_filling_wp", 0xDCDCDC, 0xFF5F21, "wp", "wp", GrenadeShell.FRAG, GrenadeShell.STICK),
    CLUSTER("grenade_filling_cluster", 0x5A5A5A, 0xFFC711, "cluster", "cluster", GrenadeShell.FRAG, GrenadeShell.STICK),
    EMP("grenade_filling_emp", 0x93A1AC, 0x00FFFF, "emp", "emp", GrenadeShell.TECH),
    PLASMA("grenade_filling_plasma", 0x655B2C, 0x4CFF00, "plasma", "plasma", GrenadeShell.TECH),
    LASER("grenade_filling_laser", 0x493A3A, 0xFF0000, "laser", "laser", GrenadeShell.TECH),
    CLUSTER_HEAVY("grenade_filling_cluster_heavy", 0x5A5A5A, 0xFF5F21, "cluster_heavy", "cluster_heavy", GrenadeShell.NUKE),
    NUCLEAR("grenade_filling_nuclear", 0xDFD7A8, 0xA49D62, "nuclear", "nuclear", GrenadeShell.NUKE),
    NUCLEAR_DEMO("grenade_filling_nuclear_demo", 0xDFD7A8, 0xDD4029, "nuclear_demo", "nuclear_demo", GrenadeShell.NUKE),
    SCHRAB("grenade_filling_schrab", 0x00BDBD, 0x000000, "schrab", "schrab", GrenadeShell.NUKE);

    private final String id;
    private final int bodyColor;
    private final int labelColor;
    private final Set<GrenadeShell> compatibleShells;
    private final String texture;
    public Consumer<EntityGrenadeUniversal> explode;

    GrenadeFilling(String id, int bodyColor, int labelColor, String texture, String sprite,
            GrenadeShell... compatibleShells) {
        this.id = id;
        this.bodyColor = bodyColor;
        this.labelColor = labelColor;
        this.texture = "grenade_filling." + sprite;
        EnumSet<GrenadeShell> shells = EnumSet.noneOf(GrenadeShell.class);
        Collections.addAll(shells, compatibleShells);
        this.compatibleShells = Collections.unmodifiableSet(shells);
    }

    static {
        POWDER.explode = GrenadeEffects::powder;
        HE.explode = GrenadeEffects::he;
        DEMO.explode = GrenadeEffects::demo;
        INC.explode = GrenadeEffects::incendiary;
        WP.explode = GrenadeEffects::whitePhosphorus;
        CLUSTER.explode = GrenadeEffects::cluster;
        EMP.explode = GrenadeEffects::emp;
        PLASMA.explode = GrenadeEffects::plasma;
        LASER.explode = GrenadeEffects::laser;
        CLUSTER_HEAVY.explode = GrenadeEffects::clusterHeavy;
        NUCLEAR.explode = GrenadeEffects::nuclear;
        /* NUCLEAR_DEMO and SCHRAB stay null on purpose, see the class javadoc. */
    }

    /** Registry path, e.g. {@code grenade_filling_powder}. */
    public String id() { return id; }

    public int bodyColor() { return bodyColor; }

    public int labelColor() { return labelColor; }

    public Set<GrenadeShell> compatibleShells() { return compatibleShells; }

    /** Original sprite suffix below {@code textures/items}, e.g. {@code grenade_filling.he}. */
    public String texture() { return texture; }

    /** Whether this filling has a working effect in the port. */
    public boolean isImplemented() { return explode != null; }

    /** Safe ordinal lookup, the 1.7.10 {@code EnumUtil.grabEnumSafely}. */
    public static GrenadeFilling byOrdinal(int ordinal) {
        GrenadeFilling[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }
}
