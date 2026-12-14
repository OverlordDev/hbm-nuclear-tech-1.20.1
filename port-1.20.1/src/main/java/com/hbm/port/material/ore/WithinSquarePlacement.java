package com.hbm.port.material.ore;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Placement modifier for the australium deposit's original region gate.
 *
 * <p>{@code HbmWorldGen.generateSurface} only places the 50-block australium vein when the random
 * position lies inside {@code -450 <= x <= -350 && -450 <= z <= -350}; that 100x100 square around
 * the documented {@code X:-400; Z:-400} deposit cannot be expressed with a vanilla placement
 * modifier (there is no coordinate predicate), so the port ships this filter. Every other
 * placement value is the original one: {@code count = rand.nextInt(4)} (0-3 attempts per chunk),
 * {@code size = 50}, {@code y = rand.nextInt(15) + 15} (15-29) on {@code minecraft:stone}.</p>
 */
public final class WithinSquarePlacement extends PlacementModifier {
    public static final Codec<WithinSquarePlacement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("min_x").forGetter(modifier -> modifier.minX),
            Codec.INT.fieldOf("max_x").forGetter(modifier -> modifier.maxX),
            Codec.INT.fieldOf("min_z").forGetter(modifier -> modifier.minZ),
            Codec.INT.fieldOf("max_z").forGetter(modifier -> modifier.maxZ)
    ).apply(instance, WithinSquarePlacement::new));

    private final int minX;
    private final int maxX;
    private final int minZ;
    private final int maxZ;

    public WithinSquarePlacement(int minX, int maxX, int minZ, int maxZ) {
        this.minX = minX;
        this.maxX = maxX;
        this.minZ = minZ;
        this.maxZ = maxZ;
    }

    /** Inclusive bounds, exactly like the two comparisons of the original. */
    public boolean contains(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    @Override
    public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos pos) {
        return contains(pos.getX(), pos.getZ()) ? Stream.of(pos) : Stream.empty();
    }

    @Override
    public PlacementModifierType<?> type() {
        return Ores2Registration.WITHIN_SQUARE;
    }

    public int minX() {
        return minX;
    }

    public int maxX() {
        return maxX;
    }

    public int minZ() {
        return minZ;
    }

    public int maxZ() {
        return maxZ;
    }
}
