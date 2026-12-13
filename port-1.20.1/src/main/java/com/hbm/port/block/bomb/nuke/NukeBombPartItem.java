package com.hbm.port.block.bomb.nuke;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of the {@code ItemFleija}/{@code ItemSolinium}/{@code ItemN2} component items: the original
 * two-line "Used in:" tooltip pointing at the bomb the part belongs to.
 */
public class NukeBombPartItem extends Item {
    private final NukeBomb2Kind bomb;

    public NukeBombPartItem(Properties properties, NukeBomb2Kind bomb) {
        super(properties);
        this.bomb = bomb;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        tooltip.add(Component.translatable("item.bomb_part.used_in"));
        tooltip.add(Component.translatable("block.hbm." + this.bomb.id()));
    }
}
