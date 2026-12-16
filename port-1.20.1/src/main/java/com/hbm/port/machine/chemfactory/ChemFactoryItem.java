package com.hbm.port.machine.chemfactory;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Block item of the chemical factory. The original {@code ITooltipProvider} printed
 * {@code tile.machine_chemical_factory.desc}; 1.20.1 items take it from the
 * {@code block.hbm.machine_chemical_factory.desc} key with the original {@code $} breaks stored as
 * newlines.
 */
public class ChemFactoryItem extends BlockItem {
    @Nullable private final String descKey;

    public ChemFactoryItem(Block block, Properties properties, @Nullable String descKey) {
        super(block, properties);
        this.descKey = descKey;
    }

    @Override public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
            com.hbm.port.client.tesr.Render2Items.attach(this, consumer);
        }
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (this.descKey == null) return;
        for (String line : Component.translatable(this.descKey).getString().split("\n")) {
            if (!line.isEmpty()) tooltip.add(Component.literal(line));
        }
    }
}
