package com.hbm.port.machine.autosawicf;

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
 * Item form of the two machines, showing the original {@code ITooltipProvider} description lines
 * while LSHIFT is held: {@code MachineAutosaw.addInformation} calls {@code addStandardInfo}, and
 * {@code MachineICFPress.addInformation} prints its {@code .desc} lines. Both originals resolve
 * {@code $} into a line break, which the lang fragment already contains.
 */
public class MachineInfoItem extends BlockItem {
    private final String descKey;

    public MachineInfoItem(Block block, Properties properties, String descKey) {
        super(block, properties);
        this.descKey = descKey;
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
        for (String line : Component.translatable(this.descKey).getString().split("\n")) {
            if (!line.isEmpty()) tooltip.add(Component.literal(line).withStyle(ChatFormatting.YELLOW));
        }
    }
}
