package com.hbm.port.item.armorfood;

import java.util.List;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

/** Splits the original {@code $}-separated item description keys into tooltip lines. */
final class ArmorFoodTooltips {
    private ArmorFoodTooltips() { }

    static void addDesc(List<Component> lines, String key) {
        Language language = Language.getInstance();
        if (!language.has(key)) return;
        for (String line : language.getOrDefault(key).split("\\$")) lines.add(Component.literal(line));
    }
}
