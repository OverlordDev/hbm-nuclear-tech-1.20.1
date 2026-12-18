package com.hbm.port.entity.glyphid;

import net.minecraft.world.damagesource.DamageSource;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.GlyphidStats}.
 *
 * <p>The original has two complete tables, {@code GlyphidStats70K} and {@code GlyphidStatsNT},
 * and {@code getStats()} always returns the NT one; the 70K table is unreachable dead data and is
 * kept here as {@link Table70K} for reference only. {@code StatBundle.divisor} and
 * {@code StatBundle.damageThreshold} are marked deprecated in the original and are kept verbatim;
 * the live values are {@code thresholdMultForArmor} and {@code resistanceMult}.</p>
 *
 * <p>{@link #handleAttack} is {@code GlyphidStatsNT.handleAttack}, the only implementation the
 * original can reach: glyphids are completely immune to acid coming from other glyphids. The 70K
 * armour handler is not reproduced because no code path selects that table.</p>
 */
public final class GlyphidStats {
    /**
     * The original writes {@code speed} (1.0 for a grunt) straight into the movement attribute. In 1.7.10 that
     * attribute fed the move helper twice (as speed and as forward input), in 1.20.1 only once, and the
     * vanilla zombie sits at 0.23, so the raw numbers made a glyphid cross the room in a few ticks, overshoot
     * the player and never land a hit. The attribute is the stat times this factor: a grunt is a little
     * faster than a zombie, the scout (1.5) and Brenda (1.2) faster still, the behemoth (0.8) slower.
     */
    public static final double MOVEMENT_SCALE = 0.3D;

    /** One original stat line. Health and attack damage are the attribute values; speed is scaled by {@link #MOVEMENT_SCALE}. */
    public static final class StatBundle {
        public final double health;
        public final double speed;
        public final double damage;
        /** {@code @Deprecated} in the original. */
        public final float divisor;
        /** {@code @Deprecated} in the original. */
        public final float damageThreshold;
        /** Base damage threshold is this number times the glyphid's armour. */
        public final float thresholdMultForArmor;
        public final float resistanceMult;

        public StatBundle(double health, double speed, double damage, float divisor, float damageThreshold) {
            this(health, speed, damage, divisor, damageThreshold, 0F, 0F);
        }

        public StatBundle(double health, double speed, double damage, float divisor, float damageThreshold,
                          float thresholdMultForArmor, float resistanceMult) {
            this.health = health;
            this.speed = speed;
            this.damage = damage;
            this.divisor = divisor;
            this.damageThreshold = damageThreshold;
            this.thresholdMultForArmor = thresholdMultForArmor;
            this.resistanceMult = resistanceMult;
        }

        /** The movement attribute value of this variant. */
        public double movementSpeed() { return this.speed * MOVEMENT_SCALE; }
    }

    /* GlyphidStatsNT, the table getStats() returns. */
    private static final StatBundle GRUNT = new StatBundle(20D, 1D, 2D, 0.25F, 0F, 1F, 0.1F);
    private static final StatBundle BOMBARDIER = new StatBundle(15D, 1D, 2D, 0.25F, 0F, 1F, 0.1F);
    private static final StatBundle BRAWLER = new StatBundle(35D, 1D, 10D, 0.5F, 0.5F, 2F, 0.15F);
    private static final StatBundle DIGGER = new StatBundle(50D, 1D, 10D, 0.5F, 0.5F, 3F, 0.20F);
    private static final StatBundle BLASTER = new StatBundle(35D, 1D, 10D, 0.5F, 0.5F, 2F, 0.15F);
    private static final StatBundle BEHEMOTH = new StatBundle(125D, 0.8D, 25D, 1.5F, 2F, 5F, 0.35F);
    private static final StatBundle BRENDA = new StatBundle(250D, 1.2D, 50D, 2.5F, 5F, 10F, 0.5F);
    private static final StatBundle NUCLEAR = new StatBundle(100D, 0.8D, 50D, 2.5F, 5F, 10F, 0.5F);
    private static final StatBundle SCOUT = new StatBundle(20D, 1.5D, 5D, 0.5F, 0F, 0.5F, 0.5F);

    /** Tier 1. */
    public static StatBundle getGrunt() { return GRUNT; }
    /** Tier 1 ranged. */
    public static StatBundle getBombardier() { return BOMBARDIER; }
    /** Tier 2. */
    public static StatBundle getBrawler() { return BRAWLER; }
    /** Tier 2 specialist. */
    public static StatBundle getDigger() { return DIGGER; }
    /** Tier 2 ranged; the blaster itself is not part of this stage. */
    public static StatBundle getBlaster() { return BLASTER; }
    /** Tier 3. */
    public static StatBundle getBehemoth() { return BEHEMOTH; }
    /** Tier 4; Brenda is not part of this stage. */
    public static StatBundle getBrenda() { return BRENDA; }
    /** Tier 4 specialist; Big Man Johnson is not part of this stage. */
    public static StatBundle getNuclear() { return NUCLEAR; }
    /** Tier 0. */
    public static StatBundle getScout() { return SCOUT; }

    /**
     * {@code GlyphidStatsNT.handleAttack}: the only glyphid-specific rule is the acid immunity
     * against other glyphids; everything else goes straight to vanilla damage.
     */
    public static boolean handleAttack(EntityGlyphid glyphid, DamageSource source, float amount) {
        if (GlyphidDamage.isAcid(source) && source.getDirectEntity() instanceof EntityGlyphid) return false;
        return glyphid.hurtSuperclass(source, amount);
    }

    /** {@code GlyphidStats70K}, never selected by {@code getStats()}. */
    public static final class Table70K {
        public static final StatBundle GRUNT = new StatBundle(30D, 1D, 5D, 1F, 0.5F);
        public static final StatBundle BOMBARDIER = new StatBundle(20D, 1D, 5D, 1F, 0.5F);
        public static final StatBundle BRAWLER = new StatBundle(50D, 1D, 10D, 3F, 1F);
        public static final StatBundle DIGGER = new StatBundle(50D, 1D, 5D, 1F, 0.5F);
        public static final StatBundle BLASTER = new StatBundle(50D, 1D, 10D, 2F, 1F);
        public static final StatBundle BEHEMOTH = new StatBundle(130D, 0.8D, 25D, 4F, 2.5F);
        public static final StatBundle BRENDA = new StatBundle(250D, 1.2D, 50D, 5F, 10F);
        public static final StatBundle NUCLEAR = new StatBundle(100D, 0.8D, 50D, 5F, 10F);
        public static final StatBundle SCOUT = new StatBundle(20D, 1.5D, 2D, 1F, 0.5F);

        private Table70K() { }
    }

    private GlyphidStats() { }
}
