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
 * Port of {@code ItemWasteLong}. The original kept five {@link WasteLongClass} values in one
 * metadata item with a 64 stack size; this port registers one item per subtype instead, exactly
 * like the other metadata families of the mod. {@code addInformation} only added the italic class
 * name, so that is the only tooltip here. The {@code EntityItemWaste} replacement of
 * {@code ItemNuclearWaste#createEntity} is not part of this slice (see the package notes).
 */
public class WasteLongItem extends Item {
    private final WasteLongClass wasteClass;

    public WasteLongItem(Properties properties, WasteLongClass wasteClass) {
        super(properties);
        this.wasteClass = wasteClass;
    }

    public WasteLongClass wasteClass() {
        return wasteClass;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal(wasteClass.name).withStyle(ChatFormatting.ITALIC));
    }
}
