package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.machine.bedrock.BedrockMaterial;
import java.util.Locale;

/**
 * Port of {@code ItemBedrockOreNew.BedrockOreType}: enum order, tint colours, NBT suffix and
 * the eleven material outputs per type (primary pair, then the sulfuric, solvent and rad
 * byproduct triples, each with its original amount) are the original ones.
 */
public enum BedrockOreType {
    LIGHT_METAL(0xFFFFFF, 0x353535, "light",
            BedrockOreOutput.o(BedrockMaterial.IRON, 9), BedrockOreOutput.o(BedrockMaterial.COPPER, 9),
            BedrockOreOutput.o(BedrockMaterial.ILMENITE, 6), BedrockOreOutput.o(BedrockMaterial.BAUXITE, 9), BedrockOreOutput.o(BedrockMaterial.CRYOLITE, 3),
            BedrockOreOutput.o(BedrockMaterial.CHLOROCALCITE, 5), BedrockOreOutput.o(BedrockMaterial.LITHIUM, 5), BedrockOreOutput.o(BedrockMaterial.SODIUM, 3),
            BedrockOreOutput.o(BedrockMaterial.CHLOROCALCITE, 6), BedrockOreOutput.o(BedrockMaterial.LITHIUM, 6), BedrockOreOutput.o(BedrockMaterial.SODIUM, 6)),
    HEAVY_METAL(0x868686, 0x000000, "heavy",
            BedrockOreOutput.o(BedrockMaterial.TUNGSTEN, 9), BedrockOreOutput.o(BedrockMaterial.LEAD, 9),
            BedrockOreOutput.o(BedrockMaterial.GOLD, 2), BedrockOreOutput.o(BedrockMaterial.GOLD, 2), BedrockOreOutput.o(BedrockMaterial.BERYLLIUM, 3),
            BedrockOreOutput.o(BedrockMaterial.TUNGSTEN, 9), BedrockOreOutput.o(BedrockMaterial.LEAD, 9), BedrockOreOutput.o(BedrockMaterial.GOLD, 5),
            BedrockOreOutput.o(BedrockMaterial.BISMUTH, 2), BedrockOreOutput.o(BedrockMaterial.TANTALIUM, 2), BedrockOreOutput.o(BedrockMaterial.GOLD, 6)),
    RARE_EARTH(0xE6E6B6, 0x1C1C00, "rare",
            BedrockOreOutput.o(BedrockMaterial.COBALT, 5), BedrockOreOutput.o(BedrockMaterial.RAREEARTH, 5),
            BedrockOreOutput.o(BedrockMaterial.BORON, 5), BedrockOreOutput.o(BedrockMaterial.LANTHANIUM, 3), BedrockOreOutput.o(BedrockMaterial.NIOBIUM, 4),
            BedrockOreOutput.o(BedrockMaterial.NEODYMIUM, 3), BedrockOreOutput.o(BedrockMaterial.STRONTIUM, 3), BedrockOreOutput.o(BedrockMaterial.ZIRCONIUM, 3),
            BedrockOreOutput.o(BedrockMaterial.NIOBIUM, 5), BedrockOreOutput.o(BedrockMaterial.NEODYMIUM, 5), BedrockOreOutput.o(BedrockMaterial.STRONTIUM, 3)),
    ACTINIDE(0xC1C7BD, 0x2B3227, "actinide",
            BedrockOreOutput.o(BedrockMaterial.URANIUM, 4), BedrockOreOutput.o(BedrockMaterial.THORIUM, 4),
            BedrockOreOutput.o(BedrockMaterial.RADIUM, 2), BedrockOreOutput.o(BedrockMaterial.RADIUM, 2), BedrockOreOutput.o(BedrockMaterial.POLONIUM, 2),
            BedrockOreOutput.o(BedrockMaterial.RADIUM, 2), BedrockOreOutput.o(BedrockMaterial.RADIUM, 2), BedrockOreOutput.o(BedrockMaterial.TECHNETIUM, 2),
            BedrockOreOutput.o(BedrockMaterial.TECHNETIUM, 1), BedrockOreOutput.o(BedrockMaterial.TECHNETIUM, 1), BedrockOreOutput.o(BedrockMaterial.U238, 1)),
    NON_METAL(0xAFAFAF, 0x0F0F0F, "nonmetal",
            BedrockOreOutput.o(BedrockMaterial.COAL, 9), BedrockOreOutput.o(BedrockMaterial.SULFUR, 9),
            BedrockOreOutput.o(BedrockMaterial.LIGNITE, 9), BedrockOreOutput.o(BedrockMaterial.KNO, 6), BedrockOreOutput.o(BedrockMaterial.FLUORITE, 6),
            BedrockOreOutput.o(BedrockMaterial.PHOSPHORUS, 5), BedrockOreOutput.o(BedrockMaterial.FLUORITE, 6), BedrockOreOutput.o(BedrockMaterial.SULFUR, 6),
            BedrockOreOutput.o(BedrockMaterial.CHLOROCALCITE, 6), BedrockOreOutput.o(BedrockMaterial.SILICON, 2), BedrockOreOutput.o(BedrockMaterial.SILICON, 2)),
    CRYSTALLINE(0xE2FFFA, 0x1E8A77, "crystal",
            BedrockOreOutput.o(BedrockMaterial.REDSTONE, 9), BedrockOreOutput.o(BedrockMaterial.CINNABAR, 4),
            BedrockOreOutput.o(BedrockMaterial.SODALITE, 9), BedrockOreOutput.o(BedrockMaterial.ASBESTOS, 6), BedrockOreOutput.o(BedrockMaterial.DIAMOND, 3),
            BedrockOreOutput.o(BedrockMaterial.CINNABAR, 3), BedrockOreOutput.o(BedrockMaterial.ASBESTOS, 5), BedrockOreOutput.o(BedrockMaterial.EMERALD, 3),
            BedrockOreOutput.o(BedrockMaterial.BORAX, 3), BedrockOreOutput.o(BedrockMaterial.MOLYSITE, 3), BedrockOreOutput.o(BedrockMaterial.SODALITE, 9));

    /** {@code BedrockOreGrade.BASE.ordinal() << 4 | type.ordinal()}; only BASE exists in this slice. */
    public static final int BASE_GRADE_ORDINAL = 0;

    public final int light;
    public final int dark;
    public final String suffix;
    public final BedrockOreOutput primary1;
    public final BedrockOreOutput primary2;
    public final BedrockOreOutput byproductAcid1;
    public final BedrockOreOutput byproductAcid2;
    public final BedrockOreOutput byproductAcid3;
    public final BedrockOreOutput byproductSolvent1;
    public final BedrockOreOutput byproductSolvent2;
    public final BedrockOreOutput byproductSolvent3;
    public final BedrockOreOutput byproductRad1;
    public final BedrockOreOutput byproductRad2;
    public final BedrockOreOutput byproductRad3;

    BedrockOreType(int light, int dark, String suffix, BedrockOreOutput p1, BedrockOreOutput p2,
            BedrockOreOutput bA1, BedrockOreOutput bA2, BedrockOreOutput bA3,
            BedrockOreOutput bS1, BedrockOreOutput bS2, BedrockOreOutput bS3,
            BedrockOreOutput bR1, BedrockOreOutput bR2, BedrockOreOutput bR3) {
        this.light = light;
        this.dark = dark;
        this.suffix = suffix;
        this.primary1 = p1;
        this.primary2 = p2;
        this.byproductAcid1 = bA1;
        this.byproductAcid2 = bA2;
        this.byproductAcid3 = bA3;
        this.byproductSolvent1 = bS1;
        this.byproductSolvent2 = bS2;
        this.byproductSolvent3 = bS3;
        this.byproductRad1 = bR1;
        this.byproductRad2 = bR2;
        this.byproductRad3 = bR3;
    }

    /** {@code BedrockOreGrade.BASE} metadata of this type, the original {@code make(BASE, type)} value. */
    public int baseMeta() {
        return BASE_GRADE_ORDINAL << 4 | this.ordinal();
    }

    /** {@code grade.ordinal() << 4 | type.ordinal()}, the original {@code make(grade, type)} metadata. */
    public int meta(BedrockOreGrade grade) {
        return grade.ordinal() << 4 | this.ordinal();
    }

    /** {@code EnumUtil.grabEnumSafely(BedrockOreType.class, meta & 15)}. */
    public static BedrockOreType fromMeta(int meta) {
        BedrockOreType[] values = values();
        return values[Math.abs((meta & 15) % values.length)];
    }

    /** {@code item.bedrock_ore.type.<suffix>.name}. */
    public String translationKey() {
        return "item.bedrock_ore.type." + this.suffix + ".name";
    }

    /** The original low-case suffix is used as-is; kept for tooltip and debug output. */
    public String id() {
        return this.suffix.toLowerCase(Locale.US);
    }
}
