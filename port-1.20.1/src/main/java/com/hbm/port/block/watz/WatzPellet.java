package com.hbm.port.block.watz;

import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;

public final class WatzPellet extends Item {
    static final double YIELD = 500_000_000D;
    final Type type;
    final boolean depleted;

    enum Type {
        SCHRABIDIUM(2000, 20, .01, 1.5, 10), HES(1750, 20, .005, 1.25, 15),
        MES(1500, 15, .0025, 1.15, 15), LES(1250, 15, .00125, 1, 20),
        HEN(0, 10, .0005, 100, 10), MEU(0, 10, .0005, 75, 10), MEP(0, 15, .0005, 150, 10),
        LEAD(0, 0, .0025, 10, 0), BORON(0, 0, .0025, 10, 0), DU(0, 0, .0025, 1, 0),
        NQD(2000, 20, .01, 2, 25), NQR(2500, 30, .01, 1.5, 25);

        final double passive, emission, mud, factor, fall;
        RegistryObject<Item> fresh, spent;

        Type(double passive, double emission, double mud, double factor, double fall) {
            this.passive = passive;
            this.emission = emission;
            this.mud = mud / 2;
            this.factor = factor;
            this.fall = fall;
        }

        String getSerializedName() { return name().toLowerCase(Locale.ROOT); }

        // FunctionSqrt uses BobMathUtil.squirt, including the correction near zero.
        static double squirt(double x) {
            return Math.sqrt(x + 1D / ((x + 2D) * (x + 2D))) - 1D / (x + 2D);
        }

        double rate(double input, int heat) {
            return switch (this) {
                case LEAD -> squirt(input) * factor;
                case BORON -> input * factor;
                case DU -> (input / 100) * (input / 100) + 1;
                default -> (passive == 0 ? squirt(input) : input) * factor / (squirt(heat + fall * fall) * (1 / fall));
            };
        }
    }

    WatzPellet(Type type, boolean depleted) {
        super(new Properties().stacksTo(16));
        this.type = type;
        this.depleted = depleted;
    }

    static double remaining(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains("yield") ? stack.getTag().getDouble("yield") : YIELD;
    }

    @Override public boolean isBarVisible(ItemStack stack) { return !depleted && remaining(stack) < YIELD; }
    @Override public int getBarWidth(ItemStack stack) { return (int) Math.round(13 * remaining(stack) / YIELD); }
    @Override public void onCraftedBy(ItemStack stack, Level level, Player player) {
        if (!depleted) stack.getOrCreateTag().putDouble("yield", YIELD);
    }

    private static Component label(String key, String value) {
        return Component.literal(key + ": ").withStyle(ChatFormatting.GOLD).append(Component.literal(value).withStyle(ChatFormatting.RESET));
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        if (depleted) return;
        lines.add(Component.literal(String.format(Locale.US, "Depletion: %.1f%%", (1 - remaining(stack) / YIELD) * 100)).withStyle(ChatFormatting.GREEN));
        if (type.passive > 0) {
            lines.add(label("Base fission rate", Double.toString(type.passive)));
            lines.add(Component.literal("Self-igniting!").withStyle(ChatFormatting.RED));
        }
        if (type.emission > 0) {
            lines.add(label("Heat per flux", type.emission + " TU"));
            boolean linear = type.passive > 0;
            lines.add(label("Reaction function", String.format(Locale.US, linear ? "x * %,.1f" : "sqrt(x) * %,.3f", type.factor)));
            lines.add(label("Fuel type", linear ? ChatFormatting.RED + "DANGEROUS / LINEAR" : ChatFormatting.YELLOW + "MEDIUM / SQUARE ROOT"));
            lines.add(label("Thermal multiplier", String.format(Locale.US, "sqrt(x + %,.1f) * %,.3f TU⁻¹", type.fall * type.fall, 1 / type.fall)));
        } else {
            lines.add(label("Flux capture", switch (type) {
                case LEAD -> "sqrt(x) * 10.000";
                case BORON -> "x * 10.0";
                case DU -> "x / 100.0² * 1.0 + 1.0";
                default -> throw new IllegalStateException(type.name());
            }));
        }
    }
}
