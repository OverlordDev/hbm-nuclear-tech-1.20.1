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
 * Port of {@code ItemModBandaid} ({@code bandaid}): extra-slot mod for every armor type, red
 * "3% chance for full heal when damaged" tooltip and the original {@code modDamage} branch
 * ({@code rand.nextInt(100) < 3} zeroes the hit and heals to full health).
 */
public class BandaidItem extends ArmorModItem {
    public BandaidItem() {
        super(ArmorModHandler.extra, true, true, true, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("3% chance for full heal when damaged").withStyle(ChatFormatting.RED));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString()
                + " (3% chance for full heal)").withStyle(ChatFormatting.RED));
    }

    @Override
    public void modDamage(LivingHurtEvent event, ItemStack armor) {
        if (event.getEntity().getRandom().nextInt(100) < 3) {
            event.setAmount(0F);
            event.getEntity().heal(event.getEntity().getMaxHealth());
        }
    }
}
