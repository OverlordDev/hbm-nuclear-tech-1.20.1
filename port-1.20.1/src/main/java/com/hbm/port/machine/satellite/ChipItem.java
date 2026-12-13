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
 * Port of {@code com.hbm.items.machine.ItemSatChip}: stack size 1, a frequency and the original
 * {@code satchip.frequency} line. The legacy satellite items ({@code sat_mapper} ... {@code
 * sat_lunar_miner}), {@code sat_gerald}, {@code sat_relay} and {@code sat_chip} are all this item
 * with an optional extra description key, which reproduces the {@code this == ModItems.sat_*}
 * branches of the original tooltip.
 */
public class ChipItem extends Item implements SatChip {
    @Nullable
    private final String descriptionKey;

    public ChipItem(Properties properties, @Nullable String descriptionKey) {
        super(properties.stacksTo(1));
        this.descriptionKey = descriptionKey;
    }

    public ChipItem(Properties properties) {
        this(properties, null);
    }

    @Nullable public String descriptionKey() { return this.descriptionKey; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("satchip.frequency").append(Component.literal(": " + this.getFreq(stack)))
                .withStyle(ChatFormatting.AQUA));
        if (this.descriptionKey != null) tooltip.add(Component.translatable(this.descriptionKey));
    }
}
