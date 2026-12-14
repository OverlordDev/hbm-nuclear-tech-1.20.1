package com.hbm.port.block.conveyor;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Item form of the six conveyors, showing the original {@code ITooltipProvider} description.
 * {@code BlockConveyorBase.addInformation} calls {@code addStandardInfo}, whose unlocalized key is
 * {@code <block>.desc}; the lang fragments keep the original {@code $} line breaks as {@code \n}.
 */
public class ConveyorInfoItem extends BlockItem {
    private final String descKey;

    public ConveyorInfoItem(Block block, Properties properties, String descKey) {
        super(block, properties);
        this.descKey = descKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (!Screen.hasShiftDown()) {
            tooltip.add(Component.literal("Hold <").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)
                    .append(Component.literal("LSHIFT").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC))
                    .append(Component.literal("> to display more info").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
            return;
        }
        for (String line : Component.translatable(this.descKey).getString().split("\n")) {
            if (!line.isEmpty()) tooltip.add(Component.literal(line).withStyle(ChatFormatting.YELLOW));
        }
    }
}
