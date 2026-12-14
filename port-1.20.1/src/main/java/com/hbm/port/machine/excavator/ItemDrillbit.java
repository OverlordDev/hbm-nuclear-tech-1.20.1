package com.hbm.port.machine.excavator;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemDrillbit}. The 1.7.10 item used one registry entry with
 * ten damage values; the port registers one item per subtype, exactly like the other ported
 * {@code ItemEnumMulti} entries, so ids, textures and stack sizes stay the same. Every subtype has
 * a max stack of one ({@code ModItems.drillbit.setMaxStackSize(1)}).
 *
 * <p>The original tooltip lines are hardcoded English strings in {@code addInformation}; they are
 * reproduced verbatim. The drill bits are never damaged or consumed by the excavator, exactly like
 * the original, where the item is only read from the drill slot.</p>
 */
public class ItemDrillbit extends Item {
    private final DrillType type;

    public ItemDrillbit(Properties properties, DrillType type) {
        super(properties.stacksTo(1));
        this.type = type;
    }

    public DrillType type() { return this.type; }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal(ChatFormatting.YELLOW + "Speed: " + ((int) (this.type.speed * 100)) + "%"));
        tooltip.add(Component.literal(ChatFormatting.YELLOW + "Tier: " + this.type.tier));
        if (this.type.fortune > 0) tooltip.add(Component.literal(ChatFormatting.LIGHT_PURPLE + "Fortune " + this.type.fortune));
        if (this.type.vein) tooltip.add(Component.literal(ChatFormatting.GREEN + "Vein miner"));
        if (this.type.silk) tooltip.add(Component.literal(ChatFormatting.GREEN + "Silk touch"));
    }
}
