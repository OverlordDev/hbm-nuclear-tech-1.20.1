package com.hbm.port.block.bombs2;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class BombEffect extends Entity {
    static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(BombEffect.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> LETTER = SynchedEntityData.defineId(BombEffect.class, EntityDataSerializers.INT);
    static final EntityDataAccessor<Integer> AGE = SynchedEntityData.defineId(BombEffect.class, EntityDataSerializers.INT);

    BombEffect(EntityType<? extends BombEffect> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    @Override protected void defineSynchedData() {
        entityData.define(COLOR, 0);
        entityData.define(LETTER, 0);
        entityData.define(AGE, 0);
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) {
        return getType() == Bombs2Registration.ROCKET.get() ? distance <= 300 * 300 : super.shouldRenderAtSqrDistance(distance);
    }

    void letter(int color, int character) {
        entityData.set(COLOR, color);
        entityData.set(LETTER, character);
    }

    @Override public void tick() {
        int age = entityData.get(AGE);
        if (getType() == Bombs2Registration.WAVE.get()) {
            if (!level().isClientSide) {
                entityData.set(AGE, age + 1);
                if (age + 1 >= 50) discard();
            }
            return;
        }
        if (age <= 30) {
            move(MoverType.SELF, new Vec3(0, 3, 0));
            level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, -0.3, 0);
            level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, -0.2, 0);
        }
        if (level().isClientSide) return;
        entityData.set(AGE, ++age);
        if (age == 31) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.BLOCKS,
                    20, 1 + random.nextFloat() * 0.2F);
            level().broadcastEntityEvent(this, (byte) 31);
        }
        if (age >= 31 + 30) discard();
    }

    @Override public void handleEntityEvent(byte event) {
        if (event == 31 && level().isClientSide) Bombs2Client.sparks(this);
        else super.handleEntityEvent(event);
    }

    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("ticksExisted", entityData.get(AGE));
        tag.putInt("char", entityData.get(LETTER));
        tag.putInt("color", entityData.get(COLOR));
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(AGE, tag.getInt("ticksExisted"));
        letter(tag.getInt("color"), tag.getInt("char"));
    }
}
