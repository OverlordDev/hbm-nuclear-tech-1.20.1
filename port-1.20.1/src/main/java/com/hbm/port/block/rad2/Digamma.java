package com.hbm.port.block.rad2;

import com.hbm.port.HbmPort;
import com.hbm.port.armor.ArmorUtil;
import com.hbm.port.entity.mob2.EntityDuck;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The digamma half of {@code ContaminationUtil}, {@code HbmLivingProps} and
 * {@code ModDamageSource.digamma}.
 *
 * <p>The original kept a float {@code digamma} on the living properties, clamped to 0..10 by
 * {@code incrementDigamma}. Every change applied a persistent max-health modifier with UUID
 * {@code 2a3d8aec-5ab9-4218-9b8b-ca812bdf378b} named "digamma" and amount
 * {@code pow(0.5, digamma) - 1} with operation 2 (multiply total), clamped the current health to
 * the new maximum and killed the entity at digamma >= 10 or non-positive max health with 500
 * points of digamma damage after clearing absorption.</p>
 *
 * <p>The port stores the dose in Forge's per-entity persistent data under the original NBT key
 * {@code hfr_digamma}. The original health attribute modifier and its UUID are kept, including
 * Forge's NBT persistence of the modifier. The fau and dns armour sets and the stability effect
 * are looked up by their original ids so this block slice loads independently; if another slice
 * registers them later, their protection works without changes. The robes plus iron cladding
 * condition of {@code checkForDigamma2} is delegated to the ported {@link ArmorUtil}, including
 * its armor-mod cladding test.</p>
 */
public final class Digamma {
    static final UUID MODIFIER_ID = UUID.fromString("2a3d8aec-5ab9-4218-9b8b-ca812bdf378b");
    static final String NBT_KEY = "hfr_digamma";
    static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation(HbmPort.MOD_ID, "digamma"));
    static final float MAX = 10F;

    private Digamma() { }

    public static float get(LivingEntity entity) {
        return entity.getPersistentData().getFloat(NBT_KEY);
    }

    static DamageSource damage(Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DAMAGE_TYPE));
    }

    /** {@code HbmLivingProps.setDigamma}. */
    public static void set(LivingEntity entity, float digamma) {
        if (entity.level().isClientSide) return;
        // Original HbmLivingProps.setDigamma: ducks always clamp their dose to zero.
        if (entity instanceof EntityDuck) digamma = 0.0F;
        CompoundTag data = entity.getPersistentData();
        data.putFloat(NBT_KEY, digamma);
        AttributeInstance health = entity.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(MODIFIER_ID);
            health.addPermanentModifier(new AttributeModifier(MODIFIER_ID, "digamma",
                    (float) Math.pow(0.5D, digamma) - 1F, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        if (entity.getHealth() > entity.getMaxHealth() && entity.getMaxHealth() > 0F) {
            entity.setHealth(entity.getMaxHealth());
        }
        if ((entity.getMaxHealth() <= 0F || digamma >= MAX) && entity.isAlive()) {
            entity.setAbsorptionAmount(0F);
            DamageSource source = damage(entity.level());
            entity.hurt(source, 500F);
            if (entity.isAlive()) {
                entity.setHealth(0F);
                entity.die(source);
            }
        }
    }

    /** {@code HbmLivingProps.incrementDigamma}. */
    public static void increment(LivingEntity entity, float amount) {
        if (entity instanceof EntityDuck) amount = 0.0F;
        float dose = get(entity) + amount;
        if (dose > MAX) dose = MAX;
        if (dose < 0F) dose = 0F;
        set(entity, dose);
    }

    /**
     * {@code ContaminationUtil.applyDigammaData}: the original per-tick digamma accumulation of
     * the digamma particle. Creative players, players in their 200-tick join grace and wearers
     * of a full digamma suit, the stability effect or the robes-plus-iron-cladding check are
     * immune; see {@link #contaminate(LivingEntity, float)}.
     */
    public static void applyData(LivingEntity entity, float amount) {
        if (entity == null) return;
        if (entity instanceof Player player) {
            if (player.isCreative()) return;
            if (player.tickCount < 200) return;
            if (checkForDigamma(player)) return;
        }
        increment(entity, amount);
    }

    /** {@code ArmorUtil.checkForDigamma}: full fau or dns suit, or the stability effect. */
    static boolean checkForDigamma(Player player) {
        return ArmorUtil.checkForDigamma(player);
    }

    /** {@code ArmorUtil.checkForDigamma2}: full robes, stability, iron cladding only, health < 3. */
    static boolean checkForDigamma2(Player player) {
        return ArmorUtil.checkForDigamma2(player);
    }

    /**
     * {@code ContaminationUtil.contaminate(entity, HazardType.DIGAMMA,
     * ContaminationType.DIGAMMA, amount)}. Players are protected by the digamma suits/stability,
     * creative mode and the 200 tick join grace; every other living entity is contaminated.
     */
    public static boolean contaminate(LivingEntity entity, float amount) {
        if (entity instanceof Player player) {
            if (checkForDigamma(player)) return false;
            if (checkForDigamma2(player)) return false;
            if (player.isCreative()) return false;
            if (player.tickCount < 200) return false;
        }
        increment(entity, amount);
        return true;
    }

    /** {@code ContaminationUtil.contaminate(..., HazardType.DIGAMMA, ContaminationType.DIGAMMA2, amount)}. */
    public static boolean contaminate2(LivingEntity entity, float amount) {
        if (entity instanceof Player player) {
            if (checkForDigamma2(player)) return false;
            if (player.isCreative()) return false;
            if (player.tickCount < 200) return false;
        }
        increment(entity, amount);
        return true;
    }
}
