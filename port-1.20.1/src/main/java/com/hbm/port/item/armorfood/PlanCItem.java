package com.hbm.port.item.armorfood;

import com.hbm.port.item.med.MedDamage;
import com.hbm.port.material.medical.PillItem;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.plan_c = new ItemPill(0)}: {@code onFoodEaten} hits the player ten
 * times with the 1000-damage euthanized self sources. The port's merged {@code hbm:euthanized}
 * damage type deals the same absolute 1000 damage; the loop keeps the original ten calls.
 */
public class PlanCItem extends PillItem {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            if (!level.isClientSide) {
                for (int i = 0; i < 10; i++) {
                    player.hurt(MedDamage.euthanized(level, player), 1000F);
                }
            }
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        ArmorFoodTooltips.addDesc(lines, "item.hbm.plan_c.desc");
    }
}
