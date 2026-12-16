package com.hbm.port.item.armorfood;

import com.hbm.port.material.medical.PillItem;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.xanax = new ItemPill(0)}: always edible, 10-tick use, stack 64.
 * {@code ItemPill.onFoodEaten}'s xanax branch lowers the digamma dose by 0.5, clamped at zero.
 */
public class XanaxItem extends PillItem {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                DigammaSupport.set(player, Math.max(DigammaSupport.get(player) - 0.5F, 0F));
            }
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        ArmorFoodTooltips.addDesc(lines, "item.hbm.xanax.desc");
    }
}
