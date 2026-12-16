package com.hbm.port.block.jungle;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.book_secret} ({@code ItemCustomLore}): the secret booklet.
 * The original has no right-click GUI; its only behaviour is the lore tooltip split on
 * {@code $} from {@code item.book_secret.desc}, which no shipped locale defines, so the
 * tooltip stays empty exactly as in 1.7.10. (The polaroid {@code .desc.P11} branch of
 * {@code ItemCustomLore} has no port equivalent and no locale defines it either.)
 */
public final class SecretBookItem extends Item {
    public SecretBookItem() {
        super(new Item.Properties());
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = "item.hbm.book_secret.desc";
        String loc = Component.translatable(key).getString();
        if (!loc.equals(key)) {
            for (String line : loc.split("\\$")) tooltip.add(Component.literal(line));
        }
    }
}
