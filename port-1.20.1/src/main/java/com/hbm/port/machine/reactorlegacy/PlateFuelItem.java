package com.hbm.port.machine.reactorlegacy;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemPlateFuel} (and its {@code ItemFuelRod} life counter).
 *
 * <p>{@link #react} is a literal copy of the original switch: non-passive fuels add the incoming
 * flux to their life counter before producing, passive fuels add their reactivity; every result is
 * truncated to an int. {@code getLifeTime} creates the tag on a fresh stack exactly like the
 * original {@code ItemFuelRod.getLifeTime}.</p>
 */
public class PlateFuelItem extends Item {
    public static final String TAG_LIFE = "life";

    private final PlateFuelType type;
    /** {@code ItemFuelRod.lifeTime}. */
    public final int lifeTime;

    public PlateFuelItem(Properties properties, PlateFuelType type) {
        super(properties);
        this.type = type;
        this.lifeTime = type.lifeTime();
    }

    public PlateFuelType type() { return this.type; }

    /** {@code ItemPlateFuel.react(World, ItemStack, int)}; the world argument was unused. */
    public int react(ItemStack stack, int flux) {
        if (this.type.function() != PlateFuelType.Function.PASSIVE) setLifeTime(stack, getLifeTime(stack) + flux);

        return switch (this.type.function()) {
            case LOGARITHM -> (int) (Math.log10(flux + 1) * 0.5D * this.type.reactivity());
            case SQUARE_ROOT -> (int) (Math.sqrt(flux) * this.type.reactivity() / 10D);
            case NEGATIVE_QUADRATIC -> (int) Math.max(
                    (flux - (flux * flux / 10000D)) / 100D * this.type.reactivity(), 0D);
            case LINEAR -> (int) (flux / 100D * this.type.reactivity());
            case PASSIVE -> {
                setLifeTime(stack, getLifeTime(stack) + this.type.reactivity());
                yield this.type.reactivity();
            }
        };
    }

    public static void setLifeTime(ItemStack stack, int time) {
        stack.getOrCreateTag().putInt(TAG_LIFE, time);
    }

    public static int getLifeTime(ItemStack stack) {
        if (!stack.hasTag()) {
            stack.getOrCreateTag();
            return 0;
        }
        return stack.getTag().getInt(TAG_LIFE);
    }

    @Override public boolean isBarVisible(ItemStack stack) {
        return getLifeTime(stack) > 0;
    }

    /** {@code getDurabilityForDisplay} as the vanilla bar width (13 - damage * 13). */
    @Override public int getBarWidth(ItemStack stack) {
        return 13 - (int) Math.round((double) getLifeTime(stack) / (double) this.lifeTime * 13D);
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        tooltip.add(Component.literal("[Research Reactor Plate Fuel]").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("   " + functionDesc()).withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.literal("   Yield of " + shortNumber(this.lifeTime) + " events")
                .withStyle(ChatFormatting.DARK_AQUA));
    }

    /** {@code ItemPlateFuel.getFunctionDesc}, formulas and spacing unchanged. */
    public String functionDesc() {
        return switch (this.type.function()) {
            case LOGARITHM -> "f(x) = log10(x + 1) * 0.5 * " + this.type.reactivity();
            case SQUARE_ROOT -> "f(x) = sqrt(x) * " + this.type.reactivity() + " / 10";
            case NEGATIVE_QUADRATIC -> "f(x) = [x - (x\u00B2 / 10000)] / 100 * " + this.type.reactivity();
            case LINEAR -> "f(x) = x / 100 * " + this.type.reactivity();
            case PASSIVE -> "f(x) = " + this.type.reactivity();
        };
    }

    /** {@code BobMathUtil.getShortNumber} for the life-time ranges used by plate fuel. */
    static String shortNumber(long value) {
        if (value >= 1_000_000L) return trim(value / 1_000_000D) + "M";
        if (value >= 1_000L) return trim(value / 1_000D) + "k";
        return Long.toString(value);
    }

    private static String trim(double value) {
        return String.valueOf(Math.round(value * 100D) / 100D);
    }
}
