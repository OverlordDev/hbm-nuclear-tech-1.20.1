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

/** Port of {@code ItemModObsidian}: makes an armor piece dropped as an item entity invulnerable. */
public class ObsidianCladdingItem extends ArmorModItem {
    public ObsidianCladdingItem() {
        super(ArmorModHandler.cladding, true, true, true, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Makes dropped armor indestructible").withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.literal(""));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (Item indestructible)")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
