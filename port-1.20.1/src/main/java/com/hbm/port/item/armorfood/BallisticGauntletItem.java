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
 * Port of {@code ItemModTwoKick} ({@code ballistic_gauntlet}): chestplate servo mod with the
 * original italic quote and yellow effect line. The punch handler is in
 * {@link ArmorFoodEvents#onAttackEntity}: a bare-handed attack consumes one 12 gauge shell from
 * the main inventory in {@code XFactory12ga} order and fires that config's projectile spread
 * with damage 15 at the original offsets, playing the shotgun sound.
 */
public class BallisticGauntletItem extends ArmorModItem {
    public BallisticGauntletItem() {
        super(ArmorModHandler.servos, false, true, false, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("\"I've had worse\"").withStyle(ChatFormatting.ITALIC));
        lines.add(Component.literal("Punches fire 12 gauge shells").withStyle(ChatFormatting.YELLOW));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (Shotgun punches)")
                .withStyle(ChatFormatting.YELLOW));
    }
}
