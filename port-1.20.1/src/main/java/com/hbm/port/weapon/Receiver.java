package com.hbm.port.weapon;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import com.hbm.port.weapon.ItemGunBase.LambdaContext;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.Receiver}: the moving parts of a gun. The original had
 * one receiver per barrel/chamber; the B92 has a single receiver fed by its built-in energy store.
 *
 * <p>Damage stays in {@code baseDamage} and is multiplied by the ammo's {@code damageMult} and its
 * {@code dmgMin..dmgMax} roll, exactly like the Sedna fire path multiplied the receiver damage by
 * the bullet config's multiplier.</p>
 */
public class Receiver {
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
    protected boolean reloadOnEmpty;
    protected int reloadBeginDuration;
    protected int reloadCycleDuration;
    protected int reloadEndDuration;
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
        this.reloadBeginDuration = begin;
        this.reloadCycleDuration = cycle;
        this.reloadEndDuration = end;
        return this;
    }

    public Receiver sound(String sound, float volume, float pitch) {
        this.fireSound = sound;
        this.fireVolume = volume;
        this.firePitch = pitch;
        return this;
    }

    /**
     * Original {@code setupLockonFire()}: the receiver can only fire while the gun is locked on.
     * The original got the lock-on target from the unported aim/secondary keybind; the port acquires
     * it on the trigger pull, see {@code ItemGunBase.use}.
     */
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

    public int getIndex() { return index; }
    public GunConfig getParent() { return parent; }
    public float getBaseDamage(ItemStack stack) { return baseDamage; }
    public int getDelayAfterFire(ItemStack stack) { return delayAfterFire; }
    public int getDelayAfterDryFire(ItemStack stack) { return delayAfterDryFire; }
    public int getRoundsPerCycle(ItemStack stack) { return roundsPerCycle; }
    public float getSplitProjectiles(ItemStack stack) { return splitProjectiles; }
    public float getInnateSpread(ItemStack stack) { return spreadInnate; }
    public float getAmmoSpread(ItemStack stack) { return spreadMultAmmo; }
    public float getHipfireSpread(ItemStack stack) { return spreadPenaltyHipfire; }
    public float getDurabilitySpread(ItemStack stack) { return spreadDurability; }
    public boolean getRefireOnHold(ItemStack stack) { return refireOnHold; }
    public boolean getRefireAfterDry(ItemStack stack) { return refireAfterDry; }
    public boolean getDoesDryFire(ItemStack stack) { return doesDryFire; }
    public boolean getReloadOnEmpty(ItemStack stack) { return reloadOnEmpty; }
    public int getReloadBeginDuration(ItemStack stack) { return reloadBeginDuration; }
    public int getReloadCycleDuration(ItemStack stack) { return reloadCycleDuration; }
    public int getReloadEndDuration(ItemStack stack) { return reloadEndDuration; }
    public int getJamDuration(ItemStack stack) { return jamDuration; }
    public double getOffsetForward(ItemStack stack) { return offsetForward; }
    public double getOffsetHeight(ItemStack stack) { return offsetHeight; }
    public double getOffsetSide(ItemStack stack) { return offsetSide; }
    public double getScopedOffsetForward(ItemStack stack) { return scopedOffsetForward; }
    public double getScopedOffsetHeight(ItemStack stack) { return scopedOffsetHeight; }
    public double getScopedOffsetSide(ItemStack stack) { return scopedOffsetSide; }
    public String getFireSound(ItemStack stack) { return fireSound; }
    public float getFireVolume(ItemStack stack) { return fireVolume; }
    public float getFirePitch(ItemStack stack) { return firePitch; }
    public boolean getLockon(ItemStack stack) { return lockon; }
    public boolean getLockonRequired(ItemStack stack) { return lockonRequired; }
    public double getLockonRange(ItemStack stack) { return lockonRange; }
    public double getLockonAngle(ItemStack stack) { return lockonAngle; }
    public IMagazine getMagazine(ItemStack stack) { return magazine; }
    public BiFunction<ItemStack, LambdaContext, Boolean> getCanFire(ItemStack stack) { return canFire; }
    public BiConsumer<ItemStack, LambdaContext> getOnFire(ItemStack stack) { return onFire; }
}
