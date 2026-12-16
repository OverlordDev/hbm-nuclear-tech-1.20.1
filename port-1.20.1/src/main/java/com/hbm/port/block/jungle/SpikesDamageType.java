package com.hbm.port.block.jungle;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModDamageSource.spikes}: {@code new DamageSource("spikes")} with
 * {@code setDamageBypassesArmor()}. The type is data in
 * {@code data/hbm/damage_type/spikes.json} (message id {@code spikes}) and joins the
 * {@code bypasses_armor} tag; it is not absolute, so effects and enchantments still apply.
 */
public final class SpikesDamageType {
    public static final ResourceKey<DamageType> SPIKES = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(HbmPort.MOD_ID, "spikes"));

    public static DamageSource of(Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SPIKES));
    }

    private SpikesDamageType() { }
}
