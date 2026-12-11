package com.hbm.port.machine.woodburner;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Port of the item form of {@code MachineWoodBurner}: offset 0, so the core is the clicked block. */
public class WoodBurnerItem extends BlockItem {
    public WoodBurnerItem(Block block, Properties properties) { super(block, properties); }

    @Override @Nullable public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        return WoodBurnerLayout.canPlace(context.getLevel(), context.getClickedPos()) ? context : null;
    }

    /** ITooltipProvider.addStandardInfo: description while LSHIFT is held, hint otherwise. */
    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (!Screen.hasShiftDown()) {
            tooltip.add(Component.literal("Hold <").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)
                    .append(Component.literal("LSHIFT").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC))
                    .append(Component.literal("> to display more info").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
            return;
        }
        for (String line : Component.translatable("block.hbm.machine_wood_burner.desc").getString().split("\n")) {
            if (!line.isEmpty()) tooltip.add(Component.literal(line).withStyle(ChatFormatting.YELLOW));
        }
    }
}
