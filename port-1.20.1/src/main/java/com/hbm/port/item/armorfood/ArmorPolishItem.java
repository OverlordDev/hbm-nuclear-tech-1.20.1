package com.hbm.port.item.armorfood;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * Port of {@code ItemModPolish} ({@code armor_polish}): extra-slot mod for every armor type,
 * blue "5% chance to nullify damage" tooltip and the original {@code modDamage} roll
 * ({@code rand.nextInt(20) == 0} zeroes the hurt amount).
 */
public class ArmorPolishItem extends ArmorModItem {
    public ArmorPolishItem() {
        super(ArmorModHandler.extra, true, true, true, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("5% chance to nullify damage").withStyle(ChatFormatting.BLUE));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString()
                + " (5% chance to nullify damage)").withStyle(ChatFormatting.BLUE));
    }

    @Override
    public void modDamage(LivingHurtEvent event, ItemStack armor) {
        if (event.getEntity().getRandom().nextInt(20) == 0) event.setAmount(0F);
    }
}
