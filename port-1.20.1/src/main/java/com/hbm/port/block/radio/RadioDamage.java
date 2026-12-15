package com.hbm.port.block.radio;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/** Port of the {@code ModDamageSource.broadcast} and {@code enervation} entries. */
final class RadioDamage {
    static final ResourceKey<DamageType> BROADCAST = key("broadcast");
    static final ResourceKey<DamageType> ENERVATION = key("enervation");

    private RadioDamage() { }

    private static ResourceKey<DamageType> key(String id) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(HbmPort.MOD_ID, id));
    }

    static DamageSource source(Level level, ResourceKey<DamageType> key) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }
}
