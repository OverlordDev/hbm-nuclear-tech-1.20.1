package com.hbm.port.item.loot2;

import com.hbm.port.material.tool.HbmSwordItem;
import com.hbm.port.material.tool.HbmToolMaterial;
import com.hbm.port.material.tool.ToolRegistration;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.bottle_opener = new WeaponSpecial(enumToolMaterialBottleOpener)}: a
 * sword-class item with the original OPENER material (1 harvest level, 250 uses, 1.5 speed,
 * 0.5 damage, 200 enchantability), total attack damage 4.5 and the original 1-in-7 on-hit
 * blindness/slowness/mining-fatigue/nausea roll with the anvil sound. Like the original
 * {@code WeaponSpecial.hitEntity}, hitting does not wear the item. Stack size 1.
 */
public class BottleOpenerItem extends HbmSwordItem {
    /** {@code enumToolMaterialBottleOpener}: OPENER, 1, 250, 1.5F, 0.5F, 200. */
    public static final HbmToolMaterial MATERIAL = new HbmToolMaterial("opener", 250, 1.5F, 200, 1);

    public BottleOpenerItem() {
        super(MATERIAL, 3.5F, ToolRegistration.SWORD_SPEED);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide) {
            int roll = target.getRandom().nextInt(7);
            if (roll == 0) target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 5 * 60 * 20, 0));
            if (roll == 1) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5 * 60 * 20, 2));
            if (roll == 2) target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 5 * 60 * 20, 2));
            if (roll == 3) target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60 * 20, 0));
        }
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ANVIL_LAND,
                SoundSource.PLAYERS, 3.0F, 1.0F);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("My very own bottle opener."));
        tooltip.add(Component.literal("Use with caution!"));
    }
}
