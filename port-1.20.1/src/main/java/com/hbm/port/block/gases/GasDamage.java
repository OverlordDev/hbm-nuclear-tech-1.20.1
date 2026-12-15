package com.hbm.port.block.gases;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModDamageSource.monoxide}, {@code .asbestos} and {@code .blacklung}: all three
 * were {@code new DamageSource(id).setDamageIsAbsolute().setDamageBypassesArmor()}. In 1.20.1
 * they are data-driven {@code hbm:monoxide}/{@code hbm:asbestos}/{@code hbm:blacklung} types in
 * {@code data/hbm/damage_type/} and sit in the {@code bypasses_armor} and {@code bypasses_effects}
 * tags, the same mapping the ported {@code hbm:cloud} uses.
 */
public final class GasDamage {
    public static final ResourceKey<DamageType> MONOXIDE = key("monoxide");
    public static final ResourceKey<DamageType> ASBESTOS = key("asbestos");
    public static final ResourceKey<DamageType> BLACKLUNG = key("blacklung");

    public static DamageSource monoxide(Level level) { return source(level, MONOXIDE); }
    public static DamageSource asbestos(Level level) { return source(level, ASBESTOS); }
    public static DamageSource blacklung(Level level) { return source(level, BLACKLUNG); }

    private static ResourceKey<DamageType> key(String id) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(HbmPort.MOD_ID, id));
    }

    private static DamageSource source(Level level, ResourceKey<DamageType> key) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }

    private GasDamage() { }
}
