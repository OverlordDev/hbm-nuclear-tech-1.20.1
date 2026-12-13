package com.hbm.port.block.bomb.nuke;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemCustomLore}: adds the {@code <item>.desc} strings from the language files,
 * split on {@code $} like the original tooltip helper. Used by {@code igniter} and
 * {@code custom_fall}; the other custom parts have no description line.
 */
public class NukeLoreItem extends Item {
    public NukeLoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        String key = this.getDescriptionId() + ".desc";
        Language language = Language.getInstance();
        if (!language.has(key)) return;
        for (String line : language.getOrDefault(key).split("\\$")) {
            tooltip.add(Component.literal(line));
        }
    }
}
