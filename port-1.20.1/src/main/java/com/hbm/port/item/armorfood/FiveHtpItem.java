package com.hbm.port.item.armorfood;

import com.hbm.port.armor.CombatRegistration;
import com.hbm.port.material.medical.PillItem;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.five_htp = new ItemPill(0)}: resets the digamma dose to zero and
 * applies the ported stability effect for 10 minutes (same effect registered by the combat
 * slice as {@code hbm:stability}).
 */
public class FiveHtpItem extends PillItem {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                DigammaSupport.set(player, 0F);
                player.addEffect(new MobEffectInstance(CombatRegistration.STABILITY_EFFECT.get(),
                        10 * 60 * 20, 0));
            }
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        ArmorFoodTooltips.addDesc(lines, "item.hbm.five_htp.desc");
    }
}
