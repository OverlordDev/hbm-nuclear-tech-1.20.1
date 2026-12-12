package com.hbm.port.material.zirnox;

import javax.annotation.Nullable;

/**
 * One row of {@code ItemZirnoxRod.EnumZirnoxType} from the 1.7.10 source.
 *
 * <p>{@code maxLife} is the original burn time in ticks (the original NBT key is {@code life}),
 * {@code heat} is the heat added per tick per burning rod, and {@code breeding} marks the two
 * rods that do not burn but transmute instead. {@code outputItem} is the fuel map target from
 * {@code TileEntityReactorZirnox}: a depleted rod for fuel types, the breeding product for
 * TH232 and LITHIUM. {@code outputSubtype} is only set when that product is another
 * {@code EnumZirnoxType} rod (TH232 to THORIUM_FUEL).</p>
 */
public record ZirnoxFuel(String id, String item, int maxLife, int heat, boolean breeding, String texture,
                         String outputItem, @Nullable String outputSubtype) {
    /** Original burn time in ticks, under its item-stat name. */
    public int burnTime() { return maxLife; }

    /** Total heat released over a full burn, {@code maxLife * heat}; 0 for breeding rods. */
    public long totalHeat() { return (long) maxLife * heat; }

    /** The item the reactor swaps in once {@code life > maxLife}. */
    public String depletionTarget() { return outputItem; }

    /** The breeding product, or {@code null} for a plain fuel rod. */
    @Nullable public String breedingOutput() { return breeding ? outputItem : null; }

    public boolean breedsIntoRod() { return outputSubtype != null; }
}
