package com.hbm.port.item.loot2;

import com.hbm.port.block.gases.GasExposure;
import com.hbm.port.material.medical.PillItem;
import java.util.List;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.siox = new ItemPill(0)}: always edible, 10 tick use. The original
 * {@code onFoodEaten} cleared the asbestos counter, capped black lung at one fifth of its maximum
 * and applied the default-off potion-sickness effect; the pill keeps its original tooltip line.
 * Because ItemPill allows eating regardless of hunger, the port's {@link PillItem}
 * unconditionally starts the 10 tick use.
 */
public class SioxItem extends PillItem {
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            GasExposure.setAsbestos(player, 0);
            GasExposure.setBlackLung(player, Math.min(GasExposure.getBlackLung(player),
                    GasExposure.MAX_BLACKLUNG / 5));
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = "item.hbm.siox.desc";
        Language language = Language.getInstance();
        if (!language.has(key)) return;
        for (String line : language.getOrDefault(key).split("\\$")) tooltip.add(Component.literal(line));
    }
}
