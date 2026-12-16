package com.hbm.port.block.bomb.nuke;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** Port of {@code ItemPrototypeBlock}: the original literal tooltip on the prototype's block item. */
public class NukePrototypeItem extends BlockItem {
    public NukePrototypeItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
            com.hbm.port.client.tesr.Render2Items.attach(this, consumer);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        tooltip.add(Component.literal("It didn't have to be like this."));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("You monster."));
    }
}
