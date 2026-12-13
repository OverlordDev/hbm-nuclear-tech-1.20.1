package com.hbm.port.radiation.contamination;

import net.minecraft.nbt.CompoundTag;

/**
 * Port of {@code HbmLivingProps.ContaminationEffect}: a timed source of radiation that is carried
 * by a living entity and applied once per tick by {@link Contamination#tick}.
 *
 * <p>The original fields were public and mutable. The port keeps the same observable contract
 * through getters, with {@link #getRad()} implementing the original linear decay
 * {@code maxRad * (time / maxTime)}: the first tick applies the full {@code maxRad}, the last
 * applies {@code maxRad / maxTime}, and the effect is removed once {@code time} reaches zero.
 * There is no aggregate cap on the list in the original and none here; the radiation the effects
 * add is capped at the original 2500 RAD by {@code EntityRadiation}.</p>
 *
 * <p>NBT keys are the original per-effect ones ({@code maxRad}, {@code maxTime}, {@code time},
 * {@code ignoreArmor}) and are stored in the numbered {@code cont_<i>} compound, exactly where
 * {@code ContaminationEffect.save} wrote them.</p>
 */
public final class ContaminationEffect {
    public static final String NBT_MAX_RAD = "maxRad";
    public static final String NBT_MAX_TIME = "maxTime";
    public static final String NBT_TIME = "time";
    public static final String NBT_IGNORE_ARMOR = "ignoreArmor";

    private final float maxRad;
    private final int maxTime;
    private final boolean ignoreArmor;
    private int time;

    /** {@code new ContaminationEffect(rad, time, ignoreArmor)}. */
    public ContaminationEffect(float rad, int time, boolean ignoreArmor) {
        this.maxRad = rad;
        this.maxTime = time;
        this.time = time;
        this.ignoreArmor = ignoreArmor;
    }

    /** {@code ContaminationEffect.maxRad}. */
    public float getMaxRad() {
        return maxRad;
    }

    /** {@code ContaminationEffect.maxTime}. */
    public int getMaxTime() {
        return maxTime;
    }

    /** {@code ContaminationEffect.time}, the remaining ticks. */
    public int getTime() {
        return time;
    }

    /** {@code ContaminationEffect.ignoreArmor}. */
    public boolean ignoresArmor() {
        return ignoreArmor;
    }

    /** {@code ContaminationEffect.getRad()}: the amount applied on the current tick. */
    public float getRad() {
        return maxRad * ((float) time / (float) maxTime);
    }

    /** One tick of the original {@code con.time--}; returns {@code true} once the effect expires. */
    public boolean tick() {
        time--;
        return time <= 0;
    }

    /** {@code ContaminationEffect.save(nbt, index)}'s inner compound. */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat(NBT_MAX_RAD, maxRad);
        tag.putInt(NBT_MAX_TIME, maxTime);
        tag.putInt(NBT_TIME, time);
        tag.putBoolean(NBT_IGNORE_ARMOR, ignoreArmor);
        return tag;
    }

    /**
     * {@code ContaminationEffect.load(nbt, index)}, reading the four keys from the per-effect
     * compound. The original read {@code maxTime}, {@code time} and {@code ignoreArmor} from the
     * parent props tag instead of the {@code cont_<i>} tag, so every reloaded effect collapsed to
     * zero time; that is documented as a deviation in {@code merge/contam/NOTES.md}. Returns
     * {@code null} for an effect without a positive duration, which the original could not use.
     */
    public static ContaminationEffect load(CompoundTag tag) {
        int maxTime = tag.getInt(NBT_MAX_TIME);
        if (maxTime <= 0) return null;
        ContaminationEffect effect = new ContaminationEffect(tag.getFloat(NBT_MAX_RAD), maxTime,
                tag.getBoolean(NBT_IGNORE_ARMOR));
        effect.time = tag.getInt(NBT_TIME);
        return effect;
    }
}
