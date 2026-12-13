package com.hbm.port.machine.satellite;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.special.ItemSatellite}: stack size 1, the original
 * {@code EnumSatType} metadata carried by {@link SatelliteType}, and the single original tooltip
 * line {@code satchip.frequency + ": " + freq} in aqua.
 */
public class SatelliteItem extends Item implements SatChip {
    public final SatelliteType type;

    public SatelliteItem(SatelliteType type, Properties properties) {
        super(properties.stacksTo(1));
        this.type = type;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("satchip.frequency").append(Component.literal(": " + this.getFreq(stack)))
                .withStyle(ChatFormatting.AQUA));
    }
}
