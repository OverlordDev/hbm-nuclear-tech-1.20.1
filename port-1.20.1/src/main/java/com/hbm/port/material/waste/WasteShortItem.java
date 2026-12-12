package com.hbm.port.material.waste;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemWasteShort}. The original kept eight {@link WasteShortClass} values in one
 * metadata item with a 64 stack size; this port registers one item per subtype. The only behaviour
 * in {@code ItemWasteShort} was the italic class-name tooltip, reproduced here. Unlike
 * {@code ItemWasteLong} the original did not extend {@code ItemNuclearWaste}, so it had no custom
 * dropped-item entity either.
 */
public class WasteShortItem extends Item {
    private final WasteShortClass wasteClass;

    public WasteShortItem(Properties properties, WasteShortClass wasteClass) {
        super(properties);
        this.wasteClass = wasteClass;
    }

    public WasteShortClass wasteClass() {
        return wasteClass;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal(wasteClass.name).withStyle(ChatFormatting.ITALIC));
    }
}
