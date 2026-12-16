package com.hbm.port.item.kits;

import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.HbmArmorMaterial;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.armor.ArmorEuphemium}: four undamageable epic armor pieces using
 * the original {@code MainRegistry.aMatEuph} material (factor 15,000,000, defense 3/8/6/3,
 * enchantability 100, no repair item), textures {@code euphemium_1}/{@code euphemium_2}, and
 * the full-set Regeneration/Resistance/Fire Resistance/Saturation level CXXVII plus the
 * {@code motionY >= -0.25} slow-fall clamp. 1.7.10 swallowed all damage through a no-op
 * {@code setDamage}; the port expresses that as {@link #canBeDepleted()} = false.
 */
public class EuphemiumArmorItem extends HbmArmorItem {
    public static final HbmArmorMaterial EUPHEMIUM = new HbmArmorMaterial("euphemium", 15_000_000,
            Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8,
                    ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.BOOTS, 3),
            100, SoundEvents.ARMOR_EQUIP_IRON, null, 0F, 0F);

    public EuphemiumArmorItem(ArmorItem.Type type) {
        super(EUPHEMIUM, type, "hbm:textures/armor/euphemium_1.png", "hbm:textures/armor/euphemium_2.png",
                ArmorAbilities.NONE, new net.minecraft.world.item.Item.Properties().stacksTo(1));
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }

    @Override
    public Rarity getRarity(ItemStack stack) {
        return Rarity.EPIC;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        if (ArmorAbilities.wornSet(player) == null) return;
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 5, 127, true, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 5, 127, true, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 5, 127, true, true, true));
        player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 5, 127, true, true, true));
        if (player.getDeltaMovement().y < -0.25D) {
            var motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, -0.25D, motion.z);
            player.resetFallDistance();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
