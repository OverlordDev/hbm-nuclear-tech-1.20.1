package com.hbm.port.pollution;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModDamageSource.lead}: absolute damage bypassing armor. 1.20.1 damage types
 * are data-driven, so the type lives in {@code data/hbm/damage_type/lead.json} with message id
 * {@code lead}; the original {@code death.attack.lead} translations are reused by that id.
 */
public final class LeadDamageSource {
    public static final ResourceKey<DamageType> LEAD = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(HbmPort.MOD_ID, "lead"));

    public static DamageSource of(Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(LEAD));
    }

    private LeadDamageSource() { }
}
