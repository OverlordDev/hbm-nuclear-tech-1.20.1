package com.hbm.port.machine.slopperradiolysis;

/**
 * Port of {@code ItemBedrockOreNew.BedrockOreGrade} (and its nested {@code ProcessingTrait}):
 * enum order, grade tint, icon prefix and processing traits are the original ones. The grade
 * of a stack is {@code BedrockOreItem.meta(stack) >> 4}, exactly like the 1.7.10 metadata.
 */
public enum BedrockOreGrade {
    BASE(0xFFFFFF, "base"),
    BASE_ROASTED(0xCFCFCF, "base", ProcessingTrait.ROASTED),
    BASE_WASHED(0xDBE2CB, "base", ProcessingTrait.WASHED),
    PRIMARY(0xFFFFFF, "primary", ProcessingTrait.CENTRIFUGED),
    PRIMARY_ROASTED(0xCFCFCF, "primary", ProcessingTrait.ROASTED),
    PRIMARY_SULFURIC(0xFFFFD3, "primary", ProcessingTrait.SULFURIC),
    PRIMARY_NOSULFURIC(0xD3D4FF, "primary", ProcessingTrait.CENTRIFUGED, ProcessingTrait.SULFURIC),
    PRIMARY_SOLVENT(0xD3F0FF, "primary", ProcessingTrait.SOLVENT),
    PRIMARY_NOSOLVENT(0xFFDED3, "primary", ProcessingTrait.CENTRIFUGED, ProcessingTrait.SOLVENT),
    PRIMARY_RAD(0xECFFD3, "primary", ProcessingTrait.RAD),
    PRIMARY_NORAD(0xEBD3FF, "primary", ProcessingTrait.CENTRIFUGED, ProcessingTrait.RAD),
    PRIMARY_FIRST(0xFFD3D4, "primary", ProcessingTrait.CENTRIFUGED),
    PRIMARY_SECOND(0xD3FFEB, "primary", ProcessingTrait.CENTRIFUGED),
    CRUMBS(0xFFFFFF, "crumbs", ProcessingTrait.CENTRIFUGED),
    SULFURIC_BYPRODUCT(0xFFFFFF, "sulfuric", ProcessingTrait.CENTRIFUGED, ProcessingTrait.SULFURIC),
    SULFURIC_ROASTED(0xCFCFCF, "sulfuric", ProcessingTrait.ROASTED, ProcessingTrait.SULFURIC),
    SULFURIC_ARC(0xC3A2A2, "sulfuric", ProcessingTrait.ARC, ProcessingTrait.SULFURIC),
    SULFURIC_WASHED(0xDBE2CB, "sulfuric", ProcessingTrait.WASHED, ProcessingTrait.SULFURIC),
    SOLVENT_BYPRODUCT(0xFFFFFF, "solvent", ProcessingTrait.CENTRIFUGED, ProcessingTrait.SOLVENT),
    SOLVENT_ROASTED(0xCFCFCF, "solvent", ProcessingTrait.ROASTED, ProcessingTrait.SOLVENT),
    SOLVENT_ARC(0xC3A2A2, "solvent", ProcessingTrait.ARC, ProcessingTrait.SOLVENT),
    SOLVENT_WASHED(0xDBE2CB, "solvent", ProcessingTrait.WASHED, ProcessingTrait.SOLVENT),
    RAD_BYPRODUCT(0xFFFFFF, "rad", ProcessingTrait.CENTRIFUGED, ProcessingTrait.RAD),
    RAD_ROASTED(0xCFCFCF, "rad", ProcessingTrait.ROASTED, ProcessingTrait.RAD),
    RAD_ARC(0xC3A2A2, "rad", ProcessingTrait.ARC, ProcessingTrait.RAD),
    RAD_WASHED(0xDBE2CB, "rad", ProcessingTrait.WASHED, ProcessingTrait.RAD);

    public final int tint;
    public final String prefix;
    public final ProcessingTrait[] traits;

    BedrockOreGrade(int tint, String prefix, ProcessingTrait... traits) {
        this.tint = tint;
        this.prefix = prefix;
        this.traits = traits;
    }

    /** {@code EnumUtil.grabEnumSafely(BedrockOreGrade.class, meta >> 4)}. */
    public static BedrockOreGrade fromMeta(int meta) {
        BedrockOreGrade[] values = values();
        return values[Math.abs((meta >> 4) % values.length)];
    }

    /** {@code item.bedrock_ore.grade.<name>.name}. */
    public String translationKey() {
        return "item.bedrock_ore.grade." + name().toLowerCase(java.util.Locale.US) + ".name";
    }

    /** The seven processing steps of {@code ItemBedrockOreNew.ProcessingTrait}, in order. */
    public enum ProcessingTrait {
        ROASTED, ARC, WASHED, CENTRIFUGED, SULFURIC, SOLVENT, RAD
    }
}
