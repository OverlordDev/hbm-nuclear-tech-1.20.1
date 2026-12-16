package com.hbm.port.item.miscitems;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Port of {@code ItemModCladding}: cladding slot, all pieces, adds {@code rad} to hazmat resistance. */
public class RadCladdingItem extends ArmorModItem {
    public final double rad;

    public RadCladdingItem(double rad) {
        super(ArmorModHandler.cladding, true, true, true, true);
        this.rad = rad;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("+" + rad + " rad-resistance").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal(""));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (+" + rad
                + " radiation resistance)").withStyle(ChatFormatting.YELLOW));
    }
}
