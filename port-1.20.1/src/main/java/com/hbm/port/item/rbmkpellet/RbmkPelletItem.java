package com.hbm.port.item.rbmkpellet;

import com.hbm.port.radiation.source.HazardRegistry;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemRBMKPellet}.
 *
 * <p>The original item id is kept for each of the 32 families; the 1.7.10 item damage value
 * (0..9, or 0..4 for the five {@code disableXenon()} families) is stored in the stack tag
 * {@value #TAG_DAMAGE} together with a matching {@code CustomModelData} value that selects the
 * layered state model, the same NBT-variant convention as {@code BedrockOreItem} and
 * {@code RtgPelletDepletedItem}. Damage 0 is a plain stack with no tag. The full name, the
 * "Pellet for recycling" line, the five depletion labels, the xenon line and both static helpers
 * ({@code rectify}, {@code hasXenon}) are copied from the original; the radiation formula is the
 * original {@code HazardModifierRBMKRadiation} pellet branch.</p>
 *
 * <p>Like the port's other waste items, the original {@code ItemNuclearWaste} dropped-item
 * replacement ({@code EntityItemWaste}, non-despawning drop) is not ported.</p>
 */
public class RbmkPelletItem extends Item {
    public static final String TAG_DAMAGE = "RbmkPelletDamage";
    private final RbmkPelletType type;

    public RbmkPelletItem(Properties properties, RbmkPelletType type) {
        super(properties);
        this.type = type;
    }

    public RbmkPelletType type() {
        return type;
    }

    public static ItemStack make(RbmkPelletType type, int damage) {
        return make(type, damage, 1);
    }

    public static ItemStack make(RbmkPelletType type, int damage, int count) {
        ItemStack stack = new ItemStack(RbmkPelletRegistration.item(type), count);
        if (damage != 0) {
            stack.getOrCreateTag().putInt(TAG_DAMAGE, damage);
            stack.getOrCreateTag().putInt("CustomModelData", damage);
        }
        return stack;
    }

    /** Original {@code rectify}: {@code abs(meta) % 10}. */
    public static int rectify(int meta) {
        return Math.abs(meta) % 10;
    }

    /** Original {@code hasXenon}: {@code rectify(meta) >= 5}. */
    public static boolean hasXenon(int meta) {
        return rectify(meta) >= 5;
    }

    /** Original metadata value read from the stack tag; 0 when absent. */
    public static int state(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(TAG_DAMAGE) ? rectify(stack.getTag().getInt(TAG_DAMAGE)) : 0;
    }

    /**
     * Original {@code HazardModifierRBMKRadiation} pellet branch:
     * {@code level + (target - level) * ((meta % 5) / 4F)}, plus {@code xe135 * nugget} in the
     * xenon states 5..9.
     */
    public float radiation(ItemStack stack) {
        int meta = state(stack);
        float level = type.baseRadiation;
        level = level + (type.depletedRadiation - level) * ((meta % 5) / 4F);
        if (meta >= 5) level += HazardRegistry.XE135 * HazardRegistry.NUGGET;
        return level;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal(ChatFormatting.ITALIC + type.fullName));
        tooltip.add(Component.literal(ChatFormatting.DARK_GRAY + "" + ChatFormatting.ITALIC + "Pellet for recycling"));
        int meta = state(stack);
        switch (meta % 5) {
            case 0 -> tooltip.add(Component.literal(ChatFormatting.GOLD + "Brand New"));
            case 1 -> tooltip.add(Component.literal(ChatFormatting.YELLOW + "Barely Depleted"));
            case 2 -> tooltip.add(Component.literal(ChatFormatting.GREEN + "Moderately Depleted"));
            case 3 -> tooltip.add(Component.literal(ChatFormatting.DARK_GREEN + "Highly Depleted"));
            default -> tooltip.add(Component.literal(ChatFormatting.DARK_GRAY + "Fully Depleted"));
        }
        if (meta >= 5) tooltip.add(Component.literal(ChatFormatting.DARK_PURPLE + "High Xenon Poison"));
    }
}
