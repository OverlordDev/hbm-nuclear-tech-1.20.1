package com.hbm.port.entity.fx;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/** Data-driven damage sources used by the ported effect/projectile entities. */
public final class FxDamage {
    public static final ResourceKey<DamageType> BLACKHOLE = key("blackhole");
    public static final ResourceKey<DamageType> BUILDING = key("building");
    public static final ResourceKey<DamageType> EXHAUST = key("exhaust");
    public static final ResourceKey<DamageType> CLOUD = key("cloud");
    public static final ResourceKey<DamageType> PC = key("pc");
    public static final ResourceKey<DamageType> RUBBLE = key("rubble");

    private FxDamage() { }

    private static ResourceKey<DamageType> key(String id) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(HbmPort.MOD_ID, id));
    }

    public static DamageSource source(Level level, ResourceKey<DamageType> key) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key));
    }

    public static DamageSource blackhole(Level level) { return source(level, BLACKHOLE); }
    public static DamageSource building(Level level) { return source(level, BUILDING); }
    public static DamageSource exhaust(Level level) { return source(level, EXHAUST); }
    public static DamageSource cloud(Level level) { return source(level, CLOUD); }
    public static DamageSource pc(Level level) { return source(level, PC); }
    public static DamageSource rubble(Level level) { return source(level, RUBBLE); }
}
