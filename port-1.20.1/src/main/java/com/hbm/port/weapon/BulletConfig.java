package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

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
    /** Port-only lazy item id used when the item is registered by another slice or not yet in hand. */
    public String ammoId;
    /** Port-only: the ammo constant whose registry item feeds this config. */
    public EnumAmmo ammoType;
    public float velocity = 10F;
    public float spread = 0F;
    public float wear = 1F;
    /** Original {@code ammoReloadCount}: rounds loaded per ammo item. */
    public int ammoReloadCount = 1;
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
    /** Original {@code corrupted}: block hits on a meta-15 red brick build its shaft (see the red-brick slice). */
    public boolean corrupted = false;
    /** Original {@code pType == ProjectileType.BEAM}: spawn the hitscan beam entity instead of a bullet. */
    public boolean beam = false;
    /** Original Sedna damage class; the port has no DR handler, so this is carried as data. */
    public DamageClass damageClass = DamageClass.PHYSICAL;
    /** Original {@code onImpactBeam} lambda, reduced to the four energy-weapon behaviours. */
    public BeamImpact beamImpact = BeamImpact.STANDARD;
    public ImpactEffect impactEffect = ImpactEffect.NONE;
    /** Whether {@link ItemGunStandard} spawns a {@link RocketEntity} instead of a bullet. */
    public boolean rocket = false;
    /** Original rocket acceleration cap: 7 for {@code LAMBDA_STANDARD_ACCELERATE}, 4 for steering. */
    public float rocketMaxAccel = 7F;
    /** Original rocket {@code onUpdate} lambda, reduced to the three behaviours. */
    public Guidance guidance = Guidance.NONE;
    /** {@code XFactoryAccelerator.breakInPath}: block hardness the projectile destroys along its path, 0 = off. */
    public float breakThreshold = 0F;
    /** Flamethrower impact behaviour of {@code XFactoryFlamer}; {@code NONE} for every other round. */
    public FlamerType flamer = FlamerType.NONE;
    /** Original {@code BulletConfig.casing}: the spent casing ejected per shot, null when none. */
    public SpentCasing casing;
    /** Original flare-round {@code onUpdate} airdrop ({@code XFactory40mm.spawnPlane}); EntityC130 is unported. */
    public Airdrop airdrop = Airdrop.NONE;
    /** {@code XFactory12ga.makeShredderConfig}: the submunition spawned on beam impact (null otherwise). */
    public BulletConfig shredderSubmunition;

    public BulletConfig() {
        this.id = CONFIGS.size();
        CONFIGS.add(this);
    }

    public BulletConfig setItem(Item ammo) { this.ammoItem = ammo; return this; }
    /** Lazy registry lookup under {@code hbm:<id>}; resolved by {@link #getAmmoItem()}. */
    public BulletConfig setAmmoId(String id) { this.ammoId = id; return this; }
    public BulletConfig setAmmo(EnumAmmo ammo) { this.ammoType = ammo; return this; }
    /** The ammo item, resolved lazily because items only exist during the registry event. */
    public Item getAmmoItem() {
        if (this.ammoItem != null) return this.ammoItem;
        if (this.ammoType != null) return this.ammoType.item();
        if (this.ammoId != null) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", this.ammoId));
            return item == null || item == net.minecraft.world.item.Items.AIR ? null : item;
        }
        return null;
    }
    public BulletConfig setVel(float velocity) { this.velocity = velocity; return this; }
    public BulletConfig setSpread(float spread) { this.spread = spread; return this; }
    public BulletConfig setWear(float wear) { this.wear = wear; return this; }
    public BulletConfig setReloadCount(int ammoReloadCount) { this.ammoReloadCount = ammoReloadCount; return this; }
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
    public BulletConfig setCorrupted(boolean corrupted) { this.corrupted = corrupted; return this; }
    public BulletConfig setBeam() { this.beam = true; return this; }
    public BulletConfig setupDamageClass(DamageClass damageClass) { this.damageClass = damageClass; return this; }
    public BulletConfig setBeamImpact(BeamImpact beamImpact) { this.beamImpact = beamImpact; return this; }
    public BulletConfig setImpact(ImpactEffect impactEffect) { this.impactEffect = impactEffect; return this; }
    public BulletConfig setRocket(float rocketMaxAccel, Guidance guidance) {
        this.rocket = true;
        this.rocketMaxAccel = rocketMaxAccel;
        this.guidance = guidance;
        return this;
    }
    /** Original {@code XFactoryAccelerator.breakInPath}: destroys blocks below this hardness. */
    public BulletConfig setBreakThreshold(float breakThreshold) {
        this.breakThreshold = breakThreshold;
        return this;
    }
    /** Original flamethrower impact pair ({@code onImpact}/{@code onRicochet}). */
    public BulletConfig setFlamer(FlamerType flamer) {
        this.flamer = flamer;
        return this;
    }
    /** Original {@code BulletConfig.setCasing(SpentCasing)}. */
    public BulletConfig setCasing(SpentCasing casing) {
        this.casing = casing;
        return this;
    }
    /** Original flare round airdrop hook, kept as data while EntityC130 is unported. */
    public BulletConfig setAirdrop(Airdrop airdrop) {
        this.airdrop = airdrop;
        return this;
    }
    /** {@code XFactory12ga.makeShredderConfig}: stores the original submunition config. */
    public BulletConfig setShredder(BulletConfig submunition) {
        this.shredderSubmunition = submunition;
        return this;
    }

    /** On-impact specials of the original bullet lambdas; only the ported parts are listed. */
    public enum ImpactEffect {
        NONE,
        EXPLODE,
        PHOSPHORUS,
        ANTHRAX,
        /** {@code XFactory762mm.LAMBDA_TINY_EXPLODE}: {@code Lego.tinyExplode(..., 1.5F)}. */
        TINY_EXPLODE,
        /** {@code XFactoryRocket.LAMBDA_STANDARD_EXPLODE}: 5 block explosion, no block damage. */
        ROCKET_HE,
        /** {@code LAMBDA_STANDARD_EXPLODE_HEAT}: 3.5 block explosion plus 3x direct damage. */
        ROCKET_HEAT,
        /** {@code LAMBDA_STANDARD_EXPLODE_DEMO}: 5 block explosion with the standard block allocator. */
        ROCKET_DEMO,
        /** {@code LAMBDA_STANDARD_EXPLODE_INC}: 3 block explosion and 300 ticks of diesel fire. */
        ROCKET_INC,
        /** {@code LAMBDA_STANDARD_EXPLODE_PHOSPHORUS}: 3 block explosion and 600 ticks of WP fire. */
        ROCKET_PHOSPHORUS,
        /** {@code LAMBDA_MICRO_EXPLODE}: {@code Lego.tinyExplode(..., 1.5F)}. */
        ROCKET_MICRO,
        /** {@code XFactory75Bolt.LAMBDA_TINY_EXPLODE}: {@code Lego.tinyExplode(..., 2F)}. */
        B75_TINY,
        /** {@code XFactory75Bolt.LAMBDA_STANDARD_EXPLODE}: 5 block explosion. */
        B75_STANDARD,
        /** {@code XFactoryFlamer.flame_daybreaker_diesel}: 5 block explosion and 6x2x200 diesel fire. */
        DAYBREAKER_DIESEL,
        /** {@code XFactoryFlamer.flame_daybreaker_gas}: 5 block explosion. */
        DAYBREAKER_GAS,
        /** {@code XFactoryFlamer.flame_daybreaker_napalm}: 7.5 block explosion and 6x2x300 diesel fire. */
        DAYBREAKER_NAPALM,
        /** {@code XFactoryFlamer.flame_daybreaker_balefire}: 5 block explosion and 7.5x2.5x400 balefire fire. */
        DAYBREAKER_BALEFIRE,
        /** {@code XFactoryTurret.shell_normal} / {@code Lego.standardExplode(..., 10F)}: entity damage only. */
        SHELL_STANDARD,
        /** {@code XFactoryTurret.shell_explosive}: 10 block exploding shell. */
        SHELL_EXPLOSIVE,
        /** {@code XFactoryCatapult.LAMBDA_NUKE_STANDARD}: 10 block entity blast, 1 radiation unit, mushroom. */
        NUKE_STANDARD,
        /** {@code XFactoryCatapult.LAMBDA_NUKE_DEMO}: 15 block blast with fire, 1.5 radiation units. */
        NUKE_DEMO,
        /** {@code XFactoryCatapult.LAMBDA_NUKE_HIGH}: full 35 radius {@code EntityNukeExplosionMK5}. */
        NUKE_HIGH,
        /** {@code XFactoryCatapult.LAMBDA_NUKE_TINYTOT}: 5 block blast, 0.25 radiation units. */
        NUKE_TINYTOT,
        /** {@code XFactoryCatapult.LAMBDA_NUKE_HIVE}: 5 block blast, no radiation. */
        NUKE_HIVE,
        /** {@code XFactoryCatapult.LAMBDA_NUKE_BALEFIRE}: 10 block balefire blast, 1.5 radiation units. */
        NUKE_BALEFIRE,
        /** {@code XFactoryCatapult.LAMBDA_SUBMUNITION}: the 7.5 block cluster submunition blast. */
        SUBMUNITION,
        /** {@code XFactoryFolly.LAMBDA_NUKE_IMPACT}: the 100 radius Folly nuclear round. */
        FOLLY_NUKE,
        /** {@code XFactory50.LAMBDA_STANDARD_EXPLODE}: 2 block tiny-explosion for the .50 BMG HE round. */
        BMG50_HE,
        /** {@code XFactory40mm.LAMBDA_STANDARD_EXPLODE}: 5 block standard explosion. */
        G40_HE,
        /** {@code XFactory40mm.LAMBDA_STANDARD_EXPLODE_HEAT}: 3.5 block blast plus 3x direct damage. */
        G40_HEAT,
        /** {@code XFactory40mm.LAMBDA_STANDARD_EXPLODE_DEMO}: 5 block standard explosive blast. */
        G40_DEMO,
        /** {@code XFactory40mm.LAMBDA_STANDARD_EXPLODE_INC}: 3 block blast and 5x2x200 diesel fire. */
        G40_INC,
        /** {@code XFactory40mm.LAMBDA_STANDARD_EXPLODE_PHOSPHORUS}: 3 block blast and 5x2x400 WP fire. */
        G40_PHOSPHORUS,
        /** {@code XFactory40mm.LAMBDA_STANDARD_IGNITE}: sets the hit living entity on fire for 200 ticks. */
        IGNITE,
        /** {@code XFactoryTool.LAMBDA_HOOK}: sticks the charge-thrower hook into the hit block. */
        CT_HOOK,
        /** {@code XFactoryTool.LAMBDA_MORTAR}: 5 block charge-thrower mortar blast. */
        CT_MORTAR,
        /** {@code XFactoryTool.LAMBDA_MORTAR_CHARGE}: 15 block heavy demolition charge blast. */
        CT_MORTAR_CHARGE,
        /** {@code XFactoryTool.LAMBDA_WATER_HIT}: extinguishes fire/foam and the hit block entity. */
        FIREEXT_WATER,
        /** {@code XFactoryTool.LAMBDA_FOAM_HIT}: extinguishes fire; foam layer placement is unported. */
        FIREEXT_FOAM,
        /** {@code XFactoryTool.LAMBDA_SAND_HIT}: extinguishes fire; sand layer placement is unported. */
        FIREEXT_SAND,
        /** {@code XFactory44.LAMBDA_BOXCAR}: EntityBoxcar spawn is unported; the round is inert. */
        EQUESTRIAN_BOXCAR,
        /** {@code XFactory44.LAMBDA_TORPEDO}: EntityTorpedo spawn is unported; the round is inert. */
        EQUESTRIAN_TORPEDO,
        /** {@code XFactory12ga.LAMBDA_BOAT}: EntityDuchessGambit spawn is unported; the round is inert. */
        EQUESTRIAN_BOAT,
        /** {@code XFactory50.LAMBDA_BUILDING}: EntityBuilding spawn is unported; the round is inert. */
        EQUESTRIAN_BUILDING
    }

    /** {@code XFactory40mm.spawnPlane} payload of the two supply/weapon flare rounds (EntityC130 is unported). */
    public enum Airdrop {
        NONE,
        SUPPLIES,
        WEAPONS
    }

    /**
     * Port of the {@code XFactoryFlamer} on-impact/on-ricochet pair. The original {@code onImpact}
     * lambda ignited the entity for 100 ({@code fire}) or 200 ({@code balefire}) custom burn ticks,
     * while {@code onRicochet} ran on the block hit and either set the neighbouring block on fire or
     * spawned diesel/napalm/balefire {@code EntityFireLingering}; the gas fuel only ignites blocks.
     */
    public enum FlamerType {
        NONE,
        DIESEL,
        GAS,
        NAPALM,
        BALEFIRE
    }

    /**
     * Port of the rocket {@code onUpdate} lambdas of {@code XFactoryRocket}. {@code NONE} is the
     * absent lambda (the fliegerfaust rocket), {@code LOCKON} is the quadro rocket's
     * {@code LAMBDA_STEERING_ACCELERATE} crosshair steering and {@code AIM} names the shared
     * {@code EntityBulletBaseMK4} lock-on homing.
     */
    public enum Guidance {
        NONE,
        LOCKON,
        AIM
    }

    /** The nine Sedna damage classes; only stored, since the 1.7.10 armor handler is not ported. */
    public enum DamageClass {
        PHYSICAL,
        FIRE,
        EXPLOSIVE,
        ELECTRIC,
        LASER,
        SUBATOMIC,
        /** Original values appended to keep the earlier ordinals stable. */
        PLASMA,
        MICROWAVE,
        OTHER
    }

    /**
     * Port of the {@code onImpactBeam} lambdas used by {@code XFactoryEnergy}. {@code STANDARD} is
     * {@code BulletConfig.LAMBDA_STANDARD_BEAM_HIT}, {@code LIGHTNING} is
     * {@code XFactoryEnergy.LAMBDA_LIGHTNING_HIT}, {@code LIGHTNING_SPLIT} is
     * {@code LAMBDA_LIGHTNING_SPLIT} (chain lightning) and {@code FIRE} is
     * {@code XFactoryEnergy.LAMBDA_IR_HIT}.
     */
    public enum BeamImpact {
        STANDARD,
        LIGHTNING,
        LIGHTNING_SPLIT,
        FIRE,
        /** {@code XFactoryRocket.LAMBDA_LASER_HIT}: 1 block explosion, ufoBlast sound and plasma. */
        ROCKET_LASER,
        /**
         * {@code XFactoryFolly.folly_sm}: the pseudo-entity's {@code onUpdate} lambda, which carved a
         * 3x3x3 tunnel along the first 50 ticks and contaminated the shooter. No beam impact is run
         * for this config; {@code BeamBulletEntity} performs the tunnel scan once on spawn.
         */
        FOLLY,
        /**
         * {@code XFactory35800.LAMBDA_BLACK_IMPACT}: the .35-800 black-lightning round applies the
         * standard hit and leaves a black-fire lingering (the original {@code blackFire} living NBT
         * is unported, so the lingering fire uses the port's {@code TYPE_BLACK} marker).
         */
        BLACK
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
        clone.ammoId = this.ammoId;
        clone.ammoType = this.ammoType;
        clone.velocity = this.velocity;
        clone.spread = this.spread;
        clone.wear = this.wear;
        clone.ammoReloadCount = this.ammoReloadCount;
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
        clone.corrupted = this.corrupted;
        clone.beam = this.beam;
        clone.damageClass = this.damageClass;
        clone.beamImpact = this.beamImpact;
        clone.impactEffect = this.impactEffect;
        clone.rocket = this.rocket;
        clone.rocketMaxAccel = this.rocketMaxAccel;
        clone.guidance = this.guidance;
        clone.breakThreshold = this.breakThreshold;
        clone.flamer = this.flamer;
        clone.casing = this.casing;
        clone.airdrop = this.airdrop;
        clone.shredderSubmunition = this.shredderSubmunition;
        return clone;
    }
}
