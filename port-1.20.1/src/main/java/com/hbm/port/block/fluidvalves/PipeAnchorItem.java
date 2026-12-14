package com.hbm.port.block.fluidvalves;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** {@code BasePipeAnchor.addInformation}: the two unconditional connection info lines. */
public class PipeAnchorItem extends BlockItem {
    public PipeAnchorItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Connection Type: ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("Single").withStyle(ChatFormatting.YELLOW)));
        tooltip.add(Component.literal("Connection Range: ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal("10m").withStyle(ChatFormatting.YELLOW)));
    }
}
