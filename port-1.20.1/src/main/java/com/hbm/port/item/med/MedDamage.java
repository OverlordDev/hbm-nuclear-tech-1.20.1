package com.hbm.port.item.med;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Damage types for the medicine items: merged {@code hbm:euthanized} for the poison syringe (the
 * original self/self2/source variants all deal the same bypass-armor 30 damage; only the death
 * message differed) and {@code hbm:taint} for the taint effect tick. Both are data-driven
 * ({@code data/hbm/damage_type/}), scale never and sit in the bypasses-armor tag, matching the
 * original {@code setDamageBypassesArmor} and, for taint, {@code setDamageIsAbsolute}.
 */
public final class MedDamage {
    public static final ResourceKey<DamageType> EUTHANIZED = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(HbmPort.MOD_ID, "euthanized"));
    public static final ResourceKey<DamageType> TAINT = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(HbmPort.MOD_ID, "taint"));

    public static DamageSource euthanized(Level level, Entity source) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(EUTHANIZED), source);
    }

    public static DamageSource taint(Level level, Entity source) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(TAINT), source);
    }

    private MedDamage() { }
}
