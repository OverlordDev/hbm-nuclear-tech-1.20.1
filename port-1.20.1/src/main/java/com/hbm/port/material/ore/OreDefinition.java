package com.hbm.port.material.ore;

/**
 * One original ore block of 1.7.10 HBM, with every value that the port needs.
 *
 * <p>{@code drop} is {@code "self"} for the ores whose 1.7.10 {@code getItemDropped} returned
 * {@code Item.getItemFromBlock(this)} and otherwise the registry id of the dropped item.
 * {@code minDrop}/{@code maxDrop} are the inclusive bounds of {@code quantityDropped}; fortune is
 * applied by the original {@code quantityDroppedWithBonus}, which multiplies the drop by
 * {@code max(rand.nextInt(fortune + 2) - 1, 0) + 1} and is skipped when the ore drops itself. The
 * loot tables use {@code minecraft:ore_drops}, which is the same formula.</p>
 *
 * <p>{@code material} is the {@code HazardRegistry} material name of the ore's RADIATION entry
 * (the ores were registered through {@code DictFrame.ore}, so the value is the material value
 * times {@code HazardRegistry.ore = 1.0}); an empty string means the original ore had no
 * radiation hazard.</p>
 *
 * <p>An empty {@code dimension} means the original never generated the block (the scorched
 * variants are created by the nuclear explosion conversion), so the port registers no feature for
 * it. Otherwise {@code host} is the 1.7.10 target block, {@code veins} the
 * {@code WorldConfig} vein count per chunk, {@code size} the vein size, and {@code minY}/
 * {@code maxY} the inclusive height range from {@code minHeight} + {@code variance}.</p>
 *
 * <p>{@code smelt}/{@code experience} are the original {@code SmeltingRecipes} entry; an empty
 * {@code smelt} means the original had no furnace recipe for that ore.</p>
 */
public record OreDefinition(String id, String drop, int minDrop, int maxDrop, float hardness,
        float resistance, String material, String dimension, String host, int veins, int size,
        int minY, int maxY, String smelt, float experience) {

    /** True when the original generated the block, so the port ships configured and placed features. */
    public boolean hasWorldgen() {
        return !dimension.isEmpty();
    }

    /** True when the original dropped the ore block itself. */
    public boolean selfDrop() {
        return "self".equals(drop);
    }

    /** True when the original had a furnace recipe for the ore. */
    public boolean hasSmelting() {
        return !smelt.isEmpty();
    }

    /** Fortune only applies when the drop differs from the block, exactly like {@code BlockOre}. */
    public boolean hasFortune() {
        return !selfDrop();
    }
}
