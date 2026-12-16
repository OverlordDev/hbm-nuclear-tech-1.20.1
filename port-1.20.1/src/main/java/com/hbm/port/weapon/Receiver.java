package com.hbm.port.weapon;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import com.hbm.port.weapon.mods.WeaponModManager;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.Receiver}: the moving parts of a gun. Every getter
 * evaluates installed weapon mods with the original key names, so damage, delays, spreads,
 * fire modes, magazines, sounds, fire hooks and recoil parameters change exactly as they did in
 * 1.7.10.
 */
public class Receiver {
    public static final String F_BASEDAMAGE = "F_BASEDAMAGE";
    public static final String I_DELAYAFTERFIRE = "I_DELAYAFTERFIRE";
    public static final String I_DELAYAFTERDRYFIRE = "I_DELAYAFTERDRYFIRE";
    public static final String I_ROUNDSPERCYCLE = "I_ROUNDSPERCYCLE";
    public static final String F_SPLITPROJECTILES = "F_SPLITPROJECTILES";
    public static final String F_SPREADINNATE = "F_SPREADINNATE";
    public static final String F_SPREADAMMO = "F_SPREADAMMO";
    public static final String F_SPREADHIPFIRE = "F_SPREADHIPFIRE";
    public static final String F_SPREADDURABILITY = "F_SPREADDURABILITY";
    public static final String B_REFIREONHOLD = "B_REFIREONHOLD";
    public static final String B_REFIREAFTERDRY = "B_REFIREAFTERDRY";
    public static final String B_DOESDRYFIRE = "B_DOESDRYFIRE";
    public static final String B_DOESDRYFIREAFTERAUTO = "B_DOESDRYFIREAFTERAUTO";
    public static final String B_RELOADONEMPTY = "B_RELOADONEMPTY";
    public static final String I_RELOADBEGINDURATION = "I_RELOADBEGINDURATION";
    public static final String I_RELOADCYCLEDURATION = "I_RELOADCYCLEDURATION";
    public static final String I_RELOADENDDURATION = "I_RELOADENDDURATION";
    public static final String I_RELOADCOCKONEMPTYPRE = "I_RELOADCOCKONEMPTYPRE";
    public static final String I_RELOADCOCKONEMPTYPOST = "I_RELOADCOCKONEMPTYPOST";
    public static final String I_JAMDURATION = "I_JAMDURATION";
    public static final String S_FIRESOUND = "S_FIRESOUND";
    public static final String F_FIREVOLUME = "F_FIREVOLUME";
    public static final String F_FIREPITCH = "F_FIREPITCH";
    public static final String O_MAGAZINE = "O_MAGAZINE";
    public static final String O_PROJECTILEOFFSET = "O_PROJECTILEOFFSET";
    public static final String O_PROJECTILEOFFSETSCOPED = "O_PROJECTILEOFFSETSCOPED";
    public static final String FUN_CANFIRE = "FUN_CANFIRE";
    public static final String CON_ONFIRE = "CON_ONFIRE";
    public static final String CON_ONRECOIL = "CON_ONRECOIL";

    protected int index;
    protected GunConfig parent;
    protected float baseDamage = 1F;
    protected int delayAfterFire;
    protected int delayAfterDryFire;
    protected int roundsPerCycle = 1;
    protected float splitProjectiles = 1F;
    protected float spreadInnate = 0F;
    protected float spreadMultAmmo = 1F;
    protected float spreadPenaltyHipfire = 0.025F;
    protected float spreadDurability = 0.125F;
    protected boolean refireOnHold;
    protected boolean refireAfterDry;
    protected boolean doesDryFire = true;
    protected boolean doesDryFireAfterAuto;
    protected boolean fireIgnoresWear;
    protected boolean reloadOnEmpty;
    protected int reloadPreDuration;
    protected int reloadBeginDuration;
    protected int reloadCycleDuration;
    protected int reloadEndDuration;
    protected int reloadPostDuration;
    protected int jamDuration;
    protected double offsetForward;
    protected double offsetHeight;
    protected double offsetSide;
    protected double scopedOffsetForward;
    protected double scopedOffsetHeight;
    protected double scopedOffsetSide;
    protected String fireSound;
    protected float fireVolume = 1F;
    protected float firePitch = 1F;
    /** Original {@code recoil(BiConsumer)} lambdas, stored as pitch/yaw gaussian means and deviations. */
    protected float recoilPitchMean;
    protected float recoilPitchDeviation;
    protected float recoilYawMean;
    protected float recoilYawDeviation;
    protected boolean lockon;
    protected boolean lockonRequired;
    protected double lockonRange = 150D;
    protected double lockonAngle = 10D;
    protected IMagazine magazine;
    protected BiFunction<ItemStack, LambdaContext, Boolean> canFire;
    protected BiConsumer<ItemStack, LambdaContext> onFire;

    public Receiver(int index) { this.index = index; }

    public Receiver dmg(float dmg) { this.baseDamage = dmg; return this; }
    public Receiver delay(int delay) { this.delayAfterFire = this.delayAfterDryFire = delay; return this; }
    public Receiver dry(int delay) { this.delayAfterDryFire = delay; return this; }
    public Receiver rounds(int rounds) { this.roundsPerCycle = rounds; return this; }
    public Receiver split(float split) { this.splitProjectiles = split; return this; }
    public Receiver spread(float spread) { this.spreadInnate = spread; return this; }
    public Receiver spreadAmmo(float spread) { this.spreadMultAmmo = spread; return this; }
    public Receiver spreadHipfire(float spread) { this.spreadPenaltyHipfire = spread; return this; }
    public Receiver spreadDurability(float spread) { this.spreadDurability = spread; return this; }
    public Receiver auto(boolean auto) { this.refireOnHold = auto; return this; }
    public Receiver autoAfterDry(boolean auto) { this.refireAfterDry = auto; return this; }
    public Receiver dryfire(boolean dryfire) { this.doesDryFire = dryfire; return this; }
    /** Original {@code dryfireAfterAuto(boolean)}: whether a held auto trigger dry-fires on an empty magazine. */
    public Receiver dryfireAfterAuto(boolean dryfire) { this.doesDryFireAfterAuto = dryfire; return this; }
    /** Original {@code LAMBDA_NOWEAR_FIRE}: the fire path skips adding bullet wear. */
    public Receiver nowear(boolean ignore) { this.fireIgnoresWear = ignore; return this; }
    public Receiver reloadOnEmpty(boolean reload) { this.reloadOnEmpty = reload; return this; }
    public Receiver mag(IMagazine magazine) { this.magazine = magazine; return this; }
    public Receiver jam(int jam) { this.jamDuration = jam; return this; }
    /** Original {@code offset(forward, height, side)} muzzle offset, in blocks. */
    public Receiver offset(double forward, double height, double side) {
        this.offsetForward = forward;
        this.offsetHeight = height;
        this.offsetSide = side;
        /* the original offset() also reset the scoped side offset to zero */
        this.scopedOffsetForward = forward;
        this.scopedOffsetHeight = height;
        this.scopedOffsetSide = 0D;
        return this;
    }
    /** Original {@code offsetScoped(forward, height, side)}. */
    public Receiver offsetScoped(double forward, double height, double side) {
        this.scopedOffsetForward = forward;
        this.scopedOffsetHeight = height;
        this.scopedOffsetSide = side;
        return this;
    }
    public Receiver canFire(BiFunction<ItemStack, LambdaContext, Boolean> lambda) { this.canFire = lambda; return this; }
    public Receiver fire(BiConsumer<ItemStack, LambdaContext> lambda) { this.onFire = lambda; return this; }

    public Receiver reload(int delay) { return reload(0, delay, delay, 0, 0); }
    public Receiver reload(int begin, int cycle, int end, int cock) { return reload(0, begin, cycle, end, cock); }
    public Receiver reload(int pre, int begin, int cycle, int end, int post) {
        this.reloadPreDuration = pre;
        this.reloadBeginDuration = begin;
        this.reloadCycleDuration = cycle;
        this.reloadEndDuration = end;
        this.reloadPostDuration = post;
        return this;
    }
    /**
     * Original {@code recoil(BiConsumer<ItemStack, LambdaContext>)} lambda, reduced to its gaussian
     * parameters: {@code pitch = pitchMean + gaussian * pitchDeviation}, same for yaw.
     */
    public Receiver recoil(float pitchMean, float pitchDeviation, float yawMean, float yawDeviation) {
        this.recoilPitchMean = pitchMean;
        this.recoilPitchDeviation = pitchDeviation;
        this.recoilYawMean = yawMean;
        this.recoilYawDeviation = yawDeviation;
        return this;
    }

    public Receiver sound(String sound, float volume, float pitch) {
        this.fireSound = sound;
        this.fireVolume = volume;
        this.firePitch = pitch;
        return this;
    }

    /** Original {@code setupLockonFire()}: the receiver can only fire while the gun is locked on. */
    public Receiver lockon(double range, double angle) {
        this.lockon = true;
        this.lockonRequired = true;
        this.lockonRange = range;
        this.lockonAngle = angle;
        return this;
    }

    /** {@code XFactoryRocket.LAMBDA_MISSILE_LAUNCHER_PRIMARY_PRESS}: optional lock-on, never gates fire. */
    public Receiver lockonOptional(double range, double angle) {
        this.lockon = true;
        this.lockonRequired = false;
        this.lockonRange = range;
        this.lockonAngle = angle;
        return this;
    }

    private int cfg() { return parent == null ? 0 : parent.index; }

    public int getIndex() { return index; }
    public GunConfig getParent() { return parent; }
    public float getBaseDamage(ItemStack stack) { return WeaponModManager.eval(baseDamage, stack, F_BASEDAMAGE, this, cfg()); }
    public int getDelayAfterFire(ItemStack stack) { return WeaponModManager.eval(delayAfterFire, stack, I_DELAYAFTERFIRE, this, cfg()); }
    public int getDelayAfterDryFire(ItemStack stack) { return WeaponModManager.eval(delayAfterDryFire, stack, I_DELAYAFTERDRYFIRE, this, cfg()); }
    public int getRoundsPerCycle(ItemStack stack) { return WeaponModManager.eval(roundsPerCycle, stack, I_ROUNDSPERCYCLE, this, cfg()); }
    public float getSplitProjectiles(ItemStack stack) { return WeaponModManager.eval(splitProjectiles, stack, F_SPLITPROJECTILES, this, cfg()); }
    public float getInnateSpread(ItemStack stack) { return WeaponModManager.eval(spreadInnate, stack, F_SPREADINNATE, this, cfg()); }
    public float getAmmoSpread(ItemStack stack) { return WeaponModManager.eval(spreadMultAmmo, stack, F_SPREADAMMO, this, cfg()); }
    public float getHipfireSpread(ItemStack stack) { return WeaponModManager.eval(spreadPenaltyHipfire, stack, F_SPREADHIPFIRE, this, cfg()); }
    public float getDurabilitySpread(ItemStack stack) { return WeaponModManager.eval(spreadDurability, stack, F_SPREADDURABILITY, this, cfg()); }
    public boolean getRefireOnHold(ItemStack stack) { return WeaponModManager.eval(refireOnHold, stack, B_REFIREONHOLD, this, cfg()); }
    public boolean getRefireAfterDry(ItemStack stack) { return WeaponModManager.eval(refireAfterDry, stack, B_REFIREAFTERDRY, this, cfg()); }
    public boolean getDoesDryFire(ItemStack stack) { return WeaponModManager.eval(doesDryFire, stack, B_DOESDRYFIRE, this, cfg()); }
    public boolean getDoesDryFireAfterAuto(ItemStack stack) { return WeaponModManager.eval(doesDryFireAfterAuto, stack, B_DOESDRYFIREAFTERAUTO, this, cfg()); }
    public boolean getIgnoresWear(ItemStack stack) { return fireIgnoresWear; }
    public boolean getReloadOnEmpty(ItemStack stack) { return WeaponModManager.eval(reloadOnEmpty, stack, B_RELOADONEMPTY, this, cfg()); }
    public int getReloadPreDuration(ItemStack stack) { return WeaponModManager.eval(reloadPreDuration, stack, I_RELOADCOCKONEMPTYPRE, this, cfg()); }
    public int getReloadBeginDuration(ItemStack stack) { return WeaponModManager.eval(reloadBeginDuration, stack, I_RELOADBEGINDURATION, this, cfg()); }
    public int getReloadCycleDuration(ItemStack stack) { return WeaponModManager.eval(reloadCycleDuration, stack, I_RELOADCYCLEDURATION, this, cfg()); }
    public int getReloadEndDuration(ItemStack stack) { return WeaponModManager.eval(reloadEndDuration, stack, I_RELOADENDDURATION, this, cfg()); }
    public int getReloadPostDuration(ItemStack stack) { return WeaponModManager.eval(reloadPostDuration, stack, I_RELOADCOCKONEMPTYPOST, this, cfg()); }
    public int getJamDuration(ItemStack stack) { return WeaponModManager.eval(jamDuration, stack, I_JAMDURATION, this, cfg()); }
    public WeaponModManager.Recoil getRecoil(ItemStack stack) {
        return WeaponModManager.eval(new WeaponModManager.Recoil(recoilPitchMean, recoilPitchDeviation,
                recoilYawMean, recoilYawDeviation), stack, CON_ONRECOIL, this, cfg());
    }
    public float getRecoilPitchMean(ItemStack stack) { return getRecoil(stack).pitchMean(); }
    public float getRecoilPitchDeviation(ItemStack stack) { return getRecoil(stack).pitchDeviation(); }
    public float getRecoilYawMean(ItemStack stack) { return getRecoil(stack).yawMean(); }
    public float getRecoilYawDeviation(ItemStack stack) { return getRecoil(stack).yawDeviation(); }
    public double getOffsetForward(ItemStack stack) { return WeaponModManager.eval(offsetForward, stack, O_PROJECTILEOFFSET, this, cfg()); }
    public double getOffsetHeight(ItemStack stack) { return WeaponModManager.eval(offsetHeight, stack, O_PROJECTILEOFFSET, this, cfg()); }
    public double getOffsetSide(ItemStack stack) { return WeaponModManager.eval(offsetSide, stack, O_PROJECTILEOFFSET, this, cfg()); }
    public double getScopedOffsetForward(ItemStack stack) { return WeaponModManager.eval(scopedOffsetForward, stack, O_PROJECTILEOFFSETSCOPED, this, cfg()); }
    public double getScopedOffsetHeight(ItemStack stack) { return WeaponModManager.eval(scopedOffsetHeight, stack, O_PROJECTILEOFFSETSCOPED, this, cfg()); }
    public double getScopedOffsetSide(ItemStack stack) { return WeaponModManager.eval(scopedOffsetSide, stack, O_PROJECTILEOFFSETSCOPED, this, cfg()); }
    public String getFireSound(ItemStack stack) { return WeaponModManager.eval(fireSound, stack, S_FIRESOUND, this, cfg()); }
    public float getFireVolume(ItemStack stack) { return WeaponModManager.eval(fireVolume, stack, F_FIREVOLUME, this, cfg()); }
    public float getFirePitch(ItemStack stack) { return WeaponModManager.eval(firePitch, stack, F_FIREPITCH, this, cfg()); }
    public boolean getLockon(ItemStack stack) { return lockon; }
    public boolean getLockonRequired(ItemStack stack) { return lockonRequired; }
    public double getLockonRange(ItemStack stack) { return lockonRange; }
    public double getLockonAngle(ItemStack stack) { return lockonAngle; }
    public IMagazine getMagazine(ItemStack stack) { return WeaponModManager.eval(magazine, stack, O_MAGAZINE, this, cfg()); }
    public BiFunction<ItemStack, LambdaContext, Boolean> getCanFire(ItemStack stack) { return WeaponModManager.eval(canFire, stack, FUN_CANFIRE, this, cfg()); }
    public BiConsumer<ItemStack, LambdaContext> getOnFire(ItemStack stack) { return WeaponModManager.eval(onFire, stack, CON_ONFIRE, this, cfg()); }
}
