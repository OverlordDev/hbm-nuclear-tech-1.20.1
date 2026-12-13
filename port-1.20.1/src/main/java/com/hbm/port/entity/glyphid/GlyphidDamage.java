package com.hbm.port.entity.glyphid;

import com.hbm.port.HbmPort;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * Port of the two acid damage sources of {@code ModDamageSource}: {@code acid} (contact) and
 * {@code s_acid = "acidPlayer"} (projectile, with an attacker for the death message).
 *
 * <p>1.20.1 damage types are data driven, so both live in
 * {@code data/hbm/damage_type/acid.json} and {@code acid_player.json}. Like the original they are
 * ordinary damage that armour applies to; neither bypasses armour.</p>
 */
public final class GlyphidDamage {
    public static final ResourceKey<DamageType> ACID = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(HbmPort.MOD_ID, "acid"));
    public static final ResourceKey<DamageType> ACID_PLAYER = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(HbmPort.MOD_ID, "acid_player"));

    public static DamageSource acid(Level level) {
        return new DamageSource(holder(level, ACID));
    }

    /** {@code EntityDamageSourceIndirect(ModDamageSource.s_acid, direct, attacker)}. */
    public static DamageSource acidPlayer(Level level, Entity direct, Entity attacker) {
        return new DamageSource(holder(level, ACID_PLAYER), direct, attacker);
    }

    public static boolean isAcid(DamageSource source) {
        String id = source.getMsgId();
        return id.equals("acid") || id.equals("acid_player");
    }

    /**
     * {@code EntityDamageUtil.attackEntityFromIgnoreIFrame}: 1.20.1 hides the last damage dealt,
     * so the i-frame window is cleared and the hit repeated at full damage, the same substitution
     * the turret stage uses.
     */
    public static void attackIgnoreIFrame(LivingEntity target, DamageSource source, float amount) {
        if (target.hurt(source, amount)) return;
        if (target.invulnerableTime > target.invulnerableDuration / 2) {
            target.invulnerableTime = 0;
            target.hurt(source, amount);
        }
    }

    private static Holder<DamageType> holder(Level level, ResourceKey<DamageType> key) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
    }

    private GlyphidDamage() { }
}
