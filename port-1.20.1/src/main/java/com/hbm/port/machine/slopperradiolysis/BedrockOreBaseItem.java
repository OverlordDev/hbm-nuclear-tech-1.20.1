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
 * fields (seeds 2114043 and 2082127 + type ordinal) at the chunk-centre-snapped position;
 * {@link #getOreLevel} keeps the seeds, octaves, scale, snap and clamp, but the noise core is a
 * local 2D Perlin implementation, so absolute values differ from 1.7.10. Placing
 * {@code ore_bedrock} blocks in the world ({@code BedrockOre.generateAuto}) stays unported
 * because that block is not ported.</p>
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

    private static final Perlin2D LEVEL_NOISE = new Perlin2D(2114043L);
    private static final Perlin2D[] TYPE_NOISE = new Perlin2D[BedrockOreType.values().length];

    static {
        for (BedrockOreType type : BedrockOreType.values()) {
            TYPE_NOISE[type.ordinal()] = new Perlin2D(2082127L + type.ordinal());
        }
    }

    /** Small deterministic 2D Perlin field: four octaves, lacunarity 2, gain 1/2, normalised. */
    private static final class Perlin2D {
        private final int[] perm = new int[512];

        Perlin2D(long seed) {
            int[] p = new int[256];
            for (int i = 0; i < 256; i++) p[i] = i;
            java.util.Random random = new java.util.Random(seed);
            for (int i = 255; i > 0; i--) {
                int j = random.nextInt(i + 1);
                int swap = p[i];
                p[i] = p[j];
                p[j] = swap;
            }
            for (int i = 0; i < 512; i++) perm[i] = p[i & 255];
        }

        double noise(double x, double z) {
            double total = 0D;
            double amplitude = 1D;
            double frequency = 1D;
            double norm = 0D;
            for (int octave = 0; octave < 4; octave++) {
                total += amplitude * value(x * frequency, z * frequency);
                norm += amplitude;
                amplitude *= 0.5;
                frequency *= 2D;
            }
            return total / norm;
        }

        private double value(double x, double z) {
            int xi = (int) Math.floor(x) & 255;
            int zi = (int) Math.floor(z) & 255;
            double xf = x - Math.floor(x);
            double zf = z - Math.floor(z);
            double u = fade(xf);
            double v = fade(zf);
            int aa = perm[perm[xi] + zi];
            int ab = perm[perm[xi] + zi + 1];
            int ba = perm[perm[xi + 1] + zi];
            int bb = perm[perm[xi + 1] + zi + 1];
            double x1 = lerp(grad(aa, xf, zf), grad(ba, xf - 1, zf), u);
            double x2 = lerp(grad(ab, xf, zf - 1), grad(bb, xf - 1, zf - 1), u);
            return lerp(x1, x2, v);
        }

        private static double fade(double t) {
            return t * t * t * (t * (t * 6 - 15) + 10);
        }

        private static double lerp(double a, double b, double t) {
            return a + t * (b - a);
        }

        private static double grad(int hash, double x, double z) {
            return switch (hash & 7) {
                case 0 -> x + z;
                case 1 -> x - z;
                case 2 -> -x + z;
                case 3 -> -x - z;
                case 4 -> x;
                case 5 -> -x;
                case 6 -> z;
                default -> -z;
            };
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
