package com.hbm.port.machine.autosawicf;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModDamageSource.turbofan}: {@code new DamageSource("blender")} with
 * {@code setDamageIsAbsolute()} and {@code setDamageBypassesArmor()}, i.e. the autosaw's 100 damage
 * hit. 1.20.1 damage types are data driven, so the type lives in
 * {@code data/hbm/damage_type/blender.json} with the original message id {@code blender} and
 * {@code bypasses_armor}; the original death message {@code death.attack.blender} is reused.
 *
 * <p>1.7.10's {@code setDamageIsAbsolute} has no single 1.20.1 flag; the port keeps
 * {@code bypasses_armor} plus {@code bypasses_enchantments} and {@code bypasses_effects}, which is
 * the reduction the absolute flag removed.</p>
 */
public final class BlenderDamageType {
    public static final ResourceKey<DamageType> BLENDER = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(HbmPort.MOD_ID, "blender"));

    public static DamageSource of(Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BLENDER));
    }

    private BlenderDamageType() { }
}
