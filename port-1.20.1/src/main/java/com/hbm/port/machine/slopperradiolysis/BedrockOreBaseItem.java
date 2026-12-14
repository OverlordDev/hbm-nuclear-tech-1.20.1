package com.hbm.port.machine.slopperradiolysis;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.special.ItemBedrockOreBase}: the ore slopper's input item.
 *
 * <p>The original stores one double per {@link BedrockOreType} in the stack NBT under the type
 * suffix ({@code light}, {@code heavy}, {@code rare}, {@code actinide}, {@code nonmetal},
 * {@code crystal}) and returns 0 for a missing key, which is exactly what {@link #getOreAmount}
 * does. {@code setOreAmount(stack, x, z, mult)} sampled two 4-octave {@code NoiseGeneratorPerlin}
 * fields at the chunk position; that world-gen sampling belongs to the bedrock ore chunk generator,
 * which is not part of this slice, so the port exposes the NBT contract directly through
 * {@link #setOreAmount(ItemStack, Map)} instead of inventing a replacement noise function.</p>
 */
public class BedrockOreBaseItem extends Item {
    public BedrockOreBaseItem(Properties properties) {
        super(properties);
    }

    /** {@code ItemBedrockOreBase.getOreAmount}: 0 when the stack has no tag or the key is absent. */
    public static double getOreAmount(ItemStack stack, BedrockOreType type) {
        if (!stack.hasTag()) return 0;
        return stack.getTag().getDouble(type.suffix);
    }

    /** Writes the given amounts under the original suffix keys; untouched types keep their value. */
    public static void setOreAmount(ItemStack stack, Map<BedrockOreType, Double> amounts) {
        if (amounts.isEmpty()) return;
        for (Map.Entry<BedrockOreType, Double> entry : amounts.entrySet()) {
            stack.getOrCreateTag().putDouble(entry.getKey().suffix, entry.getValue());
        }
    }

    /** Convenience factory for tests, creative helpers and the future bedrock ore miner. */
    public static ItemStack make(Map<BedrockOreType, Double> amounts) {
        ItemStack stack = new ItemStack(SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get());
        setOreAmount(stack, amounts);
        return stack;
    }

    /** Every type's stored amount, in the original enum order. */
    public static Map<BedrockOreType, Double> amounts(ItemStack stack) {
        Map<BedrockOreType, Double> amounts = new LinkedHashMap<>();
        for (BedrockOreType type : BedrockOreType.values()) amounts.put(type, getOreAmount(stack, type));
        return amounts;
    }

    /** {@code addInformation}: one line per type, truncated like the original {@code (int)(a*100)/100D}. */
    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (BedrockOreType type : BedrockOreType.values()) {
            double amount = getOreAmount(stack, type);
            tooltip.add(Component.literal(Component.translatable(type.translationKey()).getString() + ": "
                    + ((int) (amount * 100)) / 100D).withStyle(ChatFormatting.GRAY));
        }
    }
}
