package com.hbm.port.material.ore;

/**
 * One ore block of the second ore pass of 1.7.10 HBM, with every value the port needs.
 *
 * <p>{@code drop} is {@code "self"} when the 1.7.10 {@code getItemDropped} returned the block item
 * and otherwise the registry id of the dropped item. {@code minDrop}/{@code maxDrop} are the
 * inclusive bounds of {@code quantityDropped}; the original {@code quantityDroppedWithBonus}
 * multiplies the drop by {@code max(rand.nextInt(fortune + 2) - 1, 0) + 1}, which is the
 * {@code minecraft:ore_drops} formula. Self-dropping ores ignore fortune, exactly like
 * {@code BlockOre.quantityDroppedWithBonus}; the basalt ores are the second exception because
 * {@code BlockOreBasalt.getDrops} calls {@code ModBlocks.getDropsWithoutDamage}, which only reads
 * {@code quantityDropped} and never applies the fortune bonus.</p>
 *
 * <p>{@code material} is the {@code HazardRegistry} material of the ore dictionary entry
 * ({@code DictFrame.ore} value: material times {@code HazardRegistry.ore = 1.0}); an empty string
 * means the original ore had no radiation hazard. {@code ore_schrabidium} additionally kept the
 * deprecated {@code BlockOre(mat, 0.1F, 0.5F)} chunk-radiation tick, which is represented by
 * {@link RadioactiveOreBlock}; no other ore used that constructor.</p>
 *
 * <p>{@code dimension}/{@code host}/{@code veins}/{@code size}/{@code minY}/{@code maxY} are the
 * {@code HbmWorldGen} values for the ores that generated in the original, with
 * {@code y = minY..minY + variance - 1}. {@code minVeins} differs from {@code veins} only for the
 * australium deposit, whose original loop ran {@code rand.nextInt(4)} times (0-3 veins).
 * {@code generate} is false for every ore the original never generated as a vein: the schrabidium
 * ores (created by the nuclear explosion conversion), the depth ores ({@code DepthDeposit}, whose
 * {@code stone_depth} host stratum is not ported) and the basalt and meteor ores (created by the
 * volcanic and meteorite features, not by {@code HbmWorldGen}).</p>
 *
 * <p>{@code smelt}/{@code smeltCount}/{@code experience} are the original {@code SmeltingRecipes}
 * entry; an empty {@code smelt} means the original had no furnace recipe for that ore.</p>
 */
public record Ore2Definition(String id, String drop, int minDrop, int maxDrop, float hardness,
        float resistance, String material, String dimension, String host, int minVeins, int veins,
        int size, int minY, int maxY, String smelt, int smeltCount, float experience,
        boolean generate) {

    /** True when the original generated this block with a {@code HbmWorldGen} vein. */
    public boolean hasWorldgen() {
        return generate;
    }

    /** True when the original dropped the ore block itself. */
    public boolean selfDrop() {
        return "self".equals(drop);
    }

    /** True when the original had a furnace recipe for the ore. */
    public boolean hasSmelting() {
        return !smelt.isEmpty();
    }

    /** {@code BlockDepth} made the depth ores unbreakable and gave them resistance 10. */
    public boolean unbreakable() {
        return hardness < 0F;
    }

    /** Fortune applies exactly where the original applied {@code quantityDroppedWithBonus}. */
    public boolean hasFortune() {
        return !selfDrop() && !"basalt".equals(group());
    }

    /** The original ore family, used for the count table and the audit notes. */
    public String group() {
        if (id.startsWith("ore_basalt_")) return "basalt";
        if (id.startsWith("ore_meteor_")) return "meteor";
        if (id.startsWith("ore_depth_")) return "depth";
        if (id.equals("ore_australium")) return "australium";
        if (id.equals("ore_gneiss_lithium")) return "lithium";
        if (id.equals("ore_gneiss_gas")) return "gas";
        if (id.endsWith("schrabidium")) return "schrabidium";
        return "other";
    }
}
