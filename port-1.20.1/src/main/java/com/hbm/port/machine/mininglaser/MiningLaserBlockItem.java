package com.hbm.port.machine.mininglaser;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Item form of {@code machine_mining_laser}. The original {@code ITooltipProvider} added the two
 * hard-coded lines "3x3x3 Multiblock" and "Only placeable on a ceiling."; they stay hard-coded
 * because the original did not localize them either.
 */
public class MiningLaserBlockItem extends BlockItem {
    public MiningLaserBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
            com.hbm.port.client.tesr.Render2Items.attach(this, consumer);
        }
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("3x3x3 Multiblock"));
        tooltip.add(Component.literal("Only placeable on a ceiling."));
    }
}
