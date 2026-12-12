package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModDamageSource.radiation}. 1.20.1 damage types are data-driven, so the type
 * lives in {@code data/hbm/damage_type/radiation.json} with message id {@code radiation}; the
 * original {@code death.attack.radiation} translations are reused by that message id.
 */
public final class RadiationDamageSource {
    public static final ResourceKey<DamageType> RADIATION = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(HbmPort.MOD_ID, "radiation"));

    public static DamageSource of(Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(RADIATION));
    }

    private RadiationDamageSource() { }
}
