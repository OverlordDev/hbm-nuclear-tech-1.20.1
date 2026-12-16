package com.hbm.port.item.armorfood;

import com.hbm.port.material.medical.PillItem;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.fmn = new ItemPill(0)}: {@code onFoodEaten} caps the digamma dose at
 * 2.0 and applies blindness 60/0.
 */
public class FmnItem extends PillItem {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                DigammaSupport.set(player, Math.min(DigammaSupport.get(player), 2F));
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0));
            }
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        ArmorFoodTooltips.addDesc(lines, "item.hbm.fmn.desc");
    }
}
