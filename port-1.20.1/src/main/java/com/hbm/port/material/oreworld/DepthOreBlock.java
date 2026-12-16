package com.hbm.port.material.oreworld;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;

/**
 * Port of {@code com.hbm.blocks.generic.BlockDepth}'s base block behaviour for
 * {@code ore_alexandrite} and {@code ore_depth_zirconium}: unbreakable depth rock with the
 * original {@code BlockDepth.addInformation} yellow {@code trait.tile.depth} tooltip. The
 * {@code IDepthRockTool} 1/50 hardness exception has no port counterpart, as with the earlier
 * depth ores.
 */
public class DepthOreBlock extends Block {
    public DepthOreBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("trait.tile.depth").withStyle(ChatFormatting.YELLOW));
    }
}
