package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;

/**
 * Port of {@code com.hbm.items.weapon.sedna.BulletConfig}. Only the data needed by the projectile
 * path is kept; the renderer, casing and config-sync hooks of the original are gone. Ricochet,
 * penetration, headshot, black-powder, armor values and impact specials are kept as data because
 * the black-powder slice uses them.
 *
 * <p>The original {@code EntityBulletBaseNT} rolled {@code dmgMin..dmgMax} for every hit, while the
 * Sedna {@code EntityBulletBaseMK4} took its base damage from the receiver and multiplied it by
 * {@code damageMult}. This port keeps both: the receiver's base damage is multiplied by
 * {@code damageMult}, then a roll between {@code dmgMin} and {@code dmgMax} is applied. For the B92
 * the roll is the original {@code GunB92.dmgMin = 16} / {@code dmgMax = 28}.</p>
 */
public class BulletConfig {
    /** All configs in registration order; the projectile syncs this index, like the original. */
    public static final List<BulletConfig> CONFIGS = new ArrayList<>();

    public final int id;
    /** Item consumed from the inventory by a magazine, or null for built-in energy. */
    public Item ammoItem;
    /** Port-only: the ammo constant whose registry item feeds this config. */
    public EnumAmmo ammoType;
    public float velocity = 10F;
    public float spread = 0F;
    public float wear = 1F;
    /** Uniform damage roll applied on every projectile hit. */
    public float dmgMin = 1F;
    public float dmgMax = 1F;
    public float damageMult = 1F;
    public float knockbackMult = 0.1F;
    public float headshotMult = 1.25F;
    public double gravity = 0D;
    public int expires = 30;
    public int projectilesMin = 1;
    public int projectilesMax = 1;
    public boolean impactsEntities = true;
    public boolean doesPenetrate = false;
    public boolean isSpectral = false;
    public int selfDamageDelay = 2;
    /** Original {@code armorThresholdNegation}; the port has no armor resistance handler. */
    public float armorThresholdNegation = 0F;
    /** Original {@code armorPiercingPercent}; the port has no armor resistance handler. */
    public float armorPiercingPercent = 0F;
    /** Original {@code ricochetAngle} in degrees off the block face plane. */
    public float ricochetAngle = 5F;
    public int maxRicochetCount = 2;
    /** Whether damage lost on penetration is subtracted from the projectile's remaining damage. */
    public boolean damageFalloffByPen = true;
    /** Original black-powder flag: only drives the muzzle smoke effect. */
    public boolean blackPowder = false;
    public ImpactEffect impactEffect = ImpactEffect.NONE;

    public BulletConfig() {
        this.id = CONFIGS.size();
        CONFIGS.add(this);
    }

    public BulletConfig setItem(Item ammo) { this.ammoItem = ammo; return this; }
    public BulletConfig setAmmo(EnumAmmo ammo) { this.ammoType = ammo; return this; }
    /** The ammo item, resolved lazily because items only exist during the registry event. */
    public Item getAmmoItem() {
        if (this.ammoItem != null) return this.ammoItem;
        return this.ammoType == null ? null : this.ammoType.item();
    }
    public BulletConfig setVel(float velocity) { this.velocity = velocity; return this; }
    public BulletConfig setSpread(float spread) { this.spread = spread; return this; }
    public BulletConfig setWear(float wear) { this.wear = wear; return this; }
    public BulletConfig setDamage(float dmgMin, float dmgMax) { this.dmgMin = dmgMin; this.dmgMax = dmgMax; return this; }
    public BulletConfig setDamageMult(float damageMult) { this.damageMult = damageMult; return this; }
    public BulletConfig setKnockback(float knockbackMult) { this.knockbackMult = knockbackMult; return this; }
    public BulletConfig setHeadshot(float headshotMult) { this.headshotMult = headshotMult; return this; }
    public BulletConfig setGrav(double gravity) { this.gravity = gravity; return this; }
    public BulletConfig setLife(int expires) { this.expires = expires; return this; }
    public BulletConfig setProjectiles(int amount) { this.projectilesMin = this.projectilesMax = amount; return this; }
    public BulletConfig setProjectiles(int min, int max) { this.projectilesMin = min; this.projectilesMax = max; return this; }
    public BulletConfig setImpactsEntities(boolean impactsEntities) { this.impactsEntities = impactsEntities; return this; }
    public BulletConfig setDoesPenetrate(boolean doesPenetrate) { this.doesPenetrate = doesPenetrate; return this; }
    public BulletConfig setSpectral(boolean isSpectral) { this.isSpectral = isSpectral; return this; }
    public BulletConfig setSelfDamageDelay(int selfDamageDelay) { this.selfDamageDelay = selfDamageDelay; return this; }
    public BulletConfig setThresholdNegation(float armorThresholdNegation) { this.armorThresholdNegation = armorThresholdNegation; return this; }
    public BulletConfig setArmorPiercing(float armorPiercingPercent) { this.armorPiercingPercent = armorPiercingPercent; return this; }
    public BulletConfig setRicochetAngle(float ricochetAngle) { this.ricochetAngle = ricochetAngle; return this; }
    public BulletConfig setRicochetCount(int maxRicochetCount) { this.maxRicochetCount = maxRicochetCount; return this; }
    public BulletConfig setDamageFalloffByPen(boolean damageFalloffByPen) { this.damageFalloffByPen = damageFalloffByPen; return this; }
    public BulletConfig setBlackPowder(boolean blackPowder) { this.blackPowder = blackPowder; return this; }
    public BulletConfig setImpact(ImpactEffect impactEffect) { this.impactEffect = impactEffect; return this; }

    /** On-impact specials of the original bullet lambdas; only the ported parts are listed. */
    public enum ImpactEffect {
        NONE,
        EXPLODE,
        PHOSPHORUS,
        ANTHRAX,
        /** {@code XFactory762mm.LAMBDA_TINY_EXPLODE}: {@code Lego.tinyExplode(..., 1.5F)}. */
        TINY_EXPLODE
    }

    /** Damage roll for one projectile, using the world's random like the original bullet did. */
    public float rollDamage(RandomSource random) {
        if (dmgMax <= dmgMin) return dmgMin;
        return dmgMin + random.nextFloat() * (dmgMax - dmgMin);
    }

    /**
     * Port of {@code BulletConfig.clone()}: an independent config with its own registry id, used by
     * the original for the incendiary 5.56mm variants. All data fields are carried over.
     */
    @Override
    public BulletConfig clone() {
        BulletConfig clone = new BulletConfig();
        clone.ammoItem = this.ammoItem;
        clone.ammoType = this.ammoType;
        clone.velocity = this.velocity;
        clone.spread = this.spread;
        clone.wear = this.wear;
        clone.dmgMin = this.dmgMin;
        clone.dmgMax = this.dmgMax;
        clone.damageMult = this.damageMult;
        clone.knockbackMult = this.knockbackMult;
        clone.headshotMult = this.headshotMult;
        clone.gravity = this.gravity;
        clone.expires = this.expires;
        clone.projectilesMin = this.projectilesMin;
        clone.projectilesMax = this.projectilesMax;
        clone.impactsEntities = this.impactsEntities;
        clone.doesPenetrate = this.doesPenetrate;
        clone.isSpectral = this.isSpectral;
        clone.selfDamageDelay = this.selfDamageDelay;
        clone.armorThresholdNegation = this.armorThresholdNegation;
        clone.armorPiercingPercent = this.armorPiercingPercent;
        clone.ricochetAngle = this.ricochetAngle;
        clone.maxRicochetCount = this.maxRicochetCount;
        clone.damageFalloffByPen = this.damageFalloffByPen;
        clone.blackPowder = this.blackPowder;
        clone.impactEffect = this.impactEffect;
        return clone;
    }
}
