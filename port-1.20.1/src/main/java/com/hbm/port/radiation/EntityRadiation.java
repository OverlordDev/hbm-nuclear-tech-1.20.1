package com.hbm.port.radiation;

import com.hbm.port.config.HbmConfig;

import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Per-entity radiation data, the capability replacement for the radiation part of
 * {@code HbmLivingProps}.
 *
 * <p>The original stored the value in an {@code IExtendedEntityProperties} compound under the
 * entity NBT key {@code HbmLivingProps}, with the float key {@code hfr_radiation}. A Forge
 * capability is the 1.20.1 equivalent and is serialized by the capability dispatcher whenever
 * the entity is saved; the provider writes the same {@code hfr_radiation} key. The original did
 * not save {@code radEnv}/{@code radBuf}, so neither does this port: both buffers are transient
 * and restart at zero after a reload.</p>
 *
 * <p>The API clamps radiation to {@code 0..2500}. The original {@code setRadiation} assigned the
 * raw value and only {@code incrementRadiation} clamped; every in-scope original caller passed
 * either 0 or 2500, so clamping the setter keeps the same observable range and enforces the
 * documented bounds.</p>
 */
public final class EntityRadiation implements ICapabilitySerializable<CompoundTag> {
    public static final String NBT_RADIATION = "hfr_radiation";
    public static final float MAX_RADIATION = RadiationConfig.MAX_ENTITY_RADIATION;

    public static final Capability<EntityRadiation> CAPABILITY =
            CapabilityManager.get(new CapabilityToken<>() { });

    private float radiation;
    private float radEnv;
    private float radBuf;

    /** The capability, or {@code null} for entities without one (non-living entities). */
    @Nullable
    public static EntityRadiation get(Entity entity) {
        if (entity == null) return null;
        return entity.getCapability(CAPABILITY).orElse(null);
    }

    /** {@code HbmLivingProps.getRadiation}. */
    public static float getRadiation(Entity entity) {
        if (!HbmConfig.enableContamination()) return 0F;
        EntityRadiation data = get(entity);
        return data == null ? 0F : data.radiation;
    }

    /** {@code HbmLivingProps.setRadiation}, clamped to the original 0..2500 range. */
    public static void setRadiation(Entity entity, float rad) {
        if (!HbmConfig.enableContamination()) return;
        EntityRadiation data = get(entity);
        if (data != null) data.setRadiationValue(rad);
    }

    /** {@code HbmLivingProps.incrementRadiation}. */
    public static void incrementRadiation(Entity entity, float rad) {
        if (!HbmConfig.enableContamination()) return;
        EntityRadiation data = get(entity);
        if (data != null) data.setRadiationValue(data.radiation + rad);
    }

    /** {@code HbmLivingProps.getRadEnv}; not gated by the contamination config. */
    public static float getRadEnv(Entity entity) {
        EntityRadiation data = get(entity);
        return data == null ? 0F : data.radEnv;
    }

    public static void setRadEnv(Entity entity, float rad) {
        EntityRadiation data = get(entity);
        if (data != null) data.radEnv = rad;
    }

    /** {@code HbmLivingProps.getRadBuf}; not gated by the contamination config. */
    public static float getRadBuf(Entity entity) {
        EntityRadiation data = get(entity);
        return data == null ? 0F : data.radBuf;
    }

    public static void setRadBuf(Entity entity, float rad) {
        EntityRadiation data = get(entity);
        if (data != null) data.radBuf = rad;
    }

    public float getRadiationValue() {
        return radiation;
    }

    public void setRadiationValue(float rad) {
        radiation = Math.max(0F, Math.min(rad, MAX_RADIATION));
    }

    public float getRadEnvValue() {
        return radEnv;
    }

    public void setRadEnvValue(float rad) {
        radEnv = rad;
    }

    public float getRadBufValue() {
        return radBuf;
    }

    public void setRadBufValue(float rad) {
        radBuf = rad;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return capability == CAPABILITY ? LazyOptional.of(() -> this).cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat(NBT_RADIATION, radiation);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        setRadiationValue(tag.getFloat(NBT_RADIATION));
    }
}
