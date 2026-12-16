package com.hbm.port.item.armorfood;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemModShackles} ({@code shackles}): leggings-only extra-slot mod with the
 * original three red lines and the gold infinity revive count. The revive handler is in
 * {@link ArmorFoodEvents#onLivingDeath}: a lethal hit while radiation is below 1000 RAD is
 * cancelled, the wearer healed to full and the shackle damage (revive count) incremented, adding
 * {@code damage * damage} RAD.
 */
public class ShacklesItem extends ArmorModItem {
    public ShacklesItem() {
        super(ArmorModHandler.extra, false, false, true, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("You will speak when I ask you to.").withStyle(ChatFormatting.RED));
        lines.add(Component.literal("You will eat when I tell you to.").withStyle(ChatFormatting.RED));
        lines.add(Component.literal("You will die when I allow you to.")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        lines.add(Component.literal(""));
        lines.add(Component.literal("\u221e revives left").withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (\u221e revives left)")
                .withStyle(ChatFormatting.GOLD));
    }
}
