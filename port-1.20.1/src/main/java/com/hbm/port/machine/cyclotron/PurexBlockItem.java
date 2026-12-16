package com.hbm.port.machine.cyclotron;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Item form of {@code machine_purex}. The tooltip is the original
 * {@code ITooltipProvider.addStandardInfo}: the {@code tile.machine_purex.desc} lines while LSHIFT
 * is held, the usual dark-grey hint otherwise. The original used {@code $} as the line separator;
 * the fragment keeps that separator so the values stay the original ones.
 */
public class PurexBlockItem extends BlockItem {
    public PurexBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
            com.hbm.port.client.tesr.Render2Items.attach(this, consumer);
        }
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (!Screen.hasShiftDown()) {
            tooltip.add(Component.literal("Hold <").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)
                    .append(Component.literal("LSHIFT").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC))
                    .append(Component.literal("> to display more info").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
            return;
        }
        String id = BuiltInRegistries.BLOCK.getKey(this.getBlock()).getPath();
        String key = "block.hbm." + id + ".desc";
        String description = Component.translatable(key).getString();
        if (description.equals(key)) return;
        for (String line : description.split("\\$")) {
            if (!line.isEmpty()) tooltip.add(Component.literal(line).withStyle(ChatFormatting.YELLOW));
        }
    }
}
