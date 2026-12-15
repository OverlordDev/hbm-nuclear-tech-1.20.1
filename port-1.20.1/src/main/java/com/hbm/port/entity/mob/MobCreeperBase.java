package com.hbm.port.entity.mob;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;

/**
 * Shared fuse handling of the five creeper variants.
 *
 * <p>The originals set the 1.7.10 {@code fuseTime} field (75 nuclear, 20 phosgene, 30 the rest).
 * In 1.20.1 the creeper fuse is the private {@code maxSwell} field, written from the {@code Fuse}
 * NBT short, and the explosion itself is the private {@code explodeCreeper()} the variants cannot
 * override. This base therefore applies the fuse through the same NBT round-trip the ported tesla
 * coil uses for the powered flag (with {@code ExplosionRadius} 0 as a safety net so a missed
 * intercept fizzles instead of firing the vanilla explosion) and intercepts the swell one tick
 * before {@code maxSwell}: at tick start {@code getSwelling(0)} is
 * {@code oldSwell / (maxSwell - 2)}, which reaches 1.0 exactly when the vanilla tick would swell
 * to {@code maxSwell - 1} and explode on the next increment. The intercept calls
 * {@link #explodeVariant()} and discards the creeper, like {@code func_146077_cc} in every
 * original (setDead first, then the variant explosion).</p>
 */
public abstract class MobCreeperBase extends Creeper {
    /** Original {@code fuseTime}; 30 is the vanilla default. */
    protected int fuseTicks = 30;
    private boolean fuseApplied;

    protected MobCreeperBase(EntityType<? extends MobCreeperBase> type, Level level) {
        super(type, level);
    }

    /** The variant explosion of {@code func_146077_cc}, without the setDead half. */
    protected abstract void explodeVariant();

    /** Test and ignition entry point: the variant explosion plus removal. */
    public final void triggerExplosion() {
        if (this.level().isClientSide) return;
        explodeVariant();
        discard();
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            applyFuse();
            if (getSwellDir() > 0 && getSwelling(0.0F) >= 1.0F) {
                explodeVariant();
                discard();
                return;
            }
        }
        super.tick();
    }

    /** Writes {@code Fuse} (and a zero safety {@code ExplosionRadius}) through an NBT round-trip. */
    private void applyFuse() {
        if (this.fuseApplied) return;
        this.fuseApplied = true;
        CompoundTag tag = new CompoundTag();
        addAdditionalSaveData(tag);
        if (this.fuseTicks != 30) tag.putShort("Fuse", (short) this.fuseTicks);
        // Safety net for every variant: a missed intercept must fizzle, not fire vanilla.
        tag.putByte("ExplosionRadius", (byte) 0);
        readAdditionalSaveData(tag);
    }
}
