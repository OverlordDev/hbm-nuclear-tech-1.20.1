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
 * fields (seeds 2114043 and 2082127 + type ordinal) at the chunk-centre-snapped position.
 * {@link #getOreLevel} ports that 1.7.10 noise verbatim: {@code NoiseGeneratorPerlin} is a stack of
 * {@code NoiseGeneratorSimplex} octaves built from one {@link java.util.Random} (three discarded
 * offset doubles, then the permutation shuffle, per octave), sampled by {@code func_151601_a} with
 * the octave factor halved each step. World placement of {@code ore_bedrock} blocks lives in
 * {@code com.hbm.port.machine.bedrock.BedrockOreGeneration}.</p>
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

    /** {@code ItemBedrockOreBase.setOreAmount(stack, x, z, mult)}: sampled levels times the multiplier. */
    public static void setOreAmount(ItemStack stack, int x, int z, double mult) {
        for (BedrockOreType type : BedrockOreType.values()) {
            stack.getOrCreateTag().putDouble(type.suffix, getOreLevel(x, z, type) * mult);
        }
    }

    /**
     * {@code ItemBedrockOreBase.getOreLevel}: the shared field (seed 2114043) times the per-type
     * field (seed 2082127 + ordinal), both 4-octave, sampled at scale 0.01 after snapping to the
     * chunk centre, clamped to [0, 2] after the 0.05 factor.
     */
    public static double getOreLevel(int x, int z, BedrockOreType type) {
        double scale = 0.01D;
        int snappedX = ((x >> 4) << 4) + 8;
        int snappedZ = ((z >> 4) << 4) + 8;
        double level = LEVEL_NOISE.noise(snappedX * scale, snappedZ * scale);
        double ore = TYPE_NOISE[type.ordinal()].noise(snappedX * scale, snappedZ * scale);
        double value = Math.abs(level * ore) * 0.05;
        return Math.max(0D, Math.min(2D, value));
    }

    private static final VanillaPerlin LEVEL_NOISE = new VanillaPerlin(2114043L, 4);
    private static final VanillaPerlin[] TYPE_NOISE = new VanillaPerlin[BedrockOreType.values().length];

    static {
        for (BedrockOreType type : BedrockOreType.values()) {
            TYPE_NOISE[type.ordinal()] = new VanillaPerlin(2082127L + type.ordinal(), 4);
        }
    }

    /**
     * Verbatim port of 1.7.10 {@code NoiseGeneratorPerlin.func_151601_a}: one
     * {@code NoiseGeneratorSimplex} per octave, all built from the single seeded Random in order.
     */
    private static final class VanillaPerlin {
        private final Simplex[] octaves;

        VanillaPerlin(long seed, int octaveCount) {
            java.util.Random random = new java.util.Random(seed);
            this.octaves = new Simplex[octaveCount];
            for (int i = 0; i < octaveCount; i++) this.octaves[i] = new Simplex(random);
        }

        double noise(double x, double z) {
            double result = 0D;
            double factor = 1D;
            for (Simplex octave : this.octaves) {
                result += octave.noise(x * factor, z * factor) / factor;
                factor /= 2D;
            }
            return result;
        }
    }

    /** Verbatim port of 1.7.10 {@code NoiseGeneratorSimplex} (the 2D {@code func_151605_a}). */
    private static final class Simplex {
        private static final int[][] GRADIENTS = {{1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0},
                {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
                {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}};
        private static final double SQRT_3 = Math.sqrt(3.0D);

        private final int[] permutations = new int[512];
        // The 1.7.10 constructor draws the three offsets before shuffling; the 2D sampler itself
        // never reads them, but the draws advance the shared Random and so set every later octave.
        private final double offsetX;
        private final double offsetY;
        private final double offsetZ;

        Simplex(java.util.Random random) {
            this.offsetX = random.nextDouble() * 256.0D;
            this.offsetY = random.nextDouble() * 256.0D;
            this.offsetZ = random.nextDouble() * 256.0D;
            for (int i = 0; i < 256; i++) this.permutations[i] = i;
            for (int i = 0; i < 256; i++) {
                int j = random.nextInt(256 - i) + i;
                int swap = this.permutations[i];
                this.permutations[i] = this.permutations[j];
                this.permutations[j] = swap;
                this.permutations[i + 256] = this.permutations[i];
            }
        }

        double noise(double x, double y) {
            double skew = (x + y) * (0.5D * (SQRT_3 - 1.0D));
            int i = floor(x + skew);
            int j = floor(y + skew);
            double unskew = (3.0D - SQRT_3) / 6.0D;
            double d8 = (double) (i + j) * unskew;
            double x0 = (double) i - d8;
            double y0 = (double) j - d8;
            double x1 = x - x0;
            double y1 = y - y0;
            int stepX;
            int stepY;
            if (x1 > y1) { stepX = 1; stepY = 0; } else { stepX = 0; stepY = 1; }
            double x2 = x1 - (double) stepX + unskew;
            double y2 = y1 - (double) stepY + unskew;
            double x3 = x1 - 1.0D + 2.0D * unskew;
            double y3 = y1 - 1.0D + 2.0D * unskew;
            int k = i & 255;
            int l = j & 255;
            int gi = this.permutations[k + this.permutations[l]] % 12;
            int gj = this.permutations[k + stepX + this.permutations[l + stepY]] % 12;
            int gk = this.permutations[k + 1 + this.permutations[l + 1]] % 12;
            double t0 = 0.5D - x1 * x1 - y1 * y1;
            double c0 = 0D;
            if (t0 >= 0D) { t0 *= t0; c0 = t0 * t0 * dot(gi, x1, y1); }
            double t1 = 0.5D - x2 * x2 - y2 * y2;
            double c1 = 0D;
            if (t1 >= 0D) { t1 *= t1; c1 = t1 * t1 * dot(gj, x2, y2); }
            double t2 = 0.5D - x3 * x3 - y3 * y3;
            double c2 = 0D;
            if (t2 >= 0D) { t2 *= t2; c2 = t2 * t2 * dot(gk, x3, y3); }
            return 70.0D * (c0 + c1 + c2);
        }

        private static int floor(double value) {
            return value > 0.0D ? (int) value : (int) value - 1;
        }

        private static double dot(int gradient, double x, double y) {
            return (double) GRADIENTS[gradient][0] * x + (double) GRADIENTS[gradient][1] * y;
        }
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
