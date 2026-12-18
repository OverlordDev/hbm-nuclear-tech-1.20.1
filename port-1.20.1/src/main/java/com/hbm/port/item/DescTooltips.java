package com.hbm.port.item;

import com.hbm.port.HbmPort;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.locale.Language;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The generic half of {@code ItemCustomLore.addInformation}: an hbm item or block shows the lines of its
 * "<description id>.desc" language key, split on '$', right under its name. A line that the item's own
 * tooltip already shows is not added a second time.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DescTooltips {
    private DescTooltips() { }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace())) return;
        String langKey = stack.getDescriptionId() + ".desc";
        if (!Language.getInstance().has(langKey)) return;
        MutableComponent text = Component.translatable(langKey);
        var tooltip = event.getToolTip();
        int at = Math.min(1, tooltip.size());
        for (String line : text.getString().split("\\$")) {
            if (line.isEmpty()) continue;
            boolean present = false;
            for (Component existing : tooltip) {
                if (existing.getString().equals(line)) { present = true; break; }
            }
            if (!present) tooltip.add(at++, Component.literal(line));
        }
    }
}
