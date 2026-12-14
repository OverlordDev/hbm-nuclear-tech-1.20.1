package com.hbm.port.machine.slopperradiolysis;

import java.util.Locale;

/**
 * Port of {@code ItemBedrockOreNew.BedrockOreType} without the material outputs, which belong to
 * the bedrock ore processing chain and not to the slopper. The enum order, the two tint colours and
 * the NBT suffix are the original ones; the suffix is also the key used by
 * {@code ItemBedrockOreBase.getOreAmount}.
 */
public enum BedrockOreType {
    LIGHT_METAL(0xFFFFFF, 0x353535, "light"),
    HEAVY_METAL(0x868686, 0x000000, "heavy"),
    RARE_EARTH(0xE6E6B6, 0x1C1C00, "rare"),
    ACTINIDE(0xC1C7BD, 0x2B3227, "actinide"),
    NON_METAL(0xAFAFAF, 0x0F0F0F, "nonmetal"),
    CRYSTALLINE(0xE2FFFA, 0x1E8A77, "crystal");

    /** {@code BedrockOreGrade.BASE.ordinal() << 4 | type.ordinal()}; only BASE exists in this slice. */
    public static final int BASE_GRADE_ORDINAL = 0;

    public final int light;
    public final int dark;
    public final String suffix;

    BedrockOreType(int light, int dark, String suffix) {
        this.light = light;
        this.dark = dark;
        this.suffix = suffix;
    }

    /** {@code BedrockOreGrade.BASE} metadata of this type, the original {@code make(BASE, type)} value. */
    public int baseMeta() {
        return BASE_GRADE_ORDINAL << 4 | this.ordinal();
    }

    /** Type of a {@code bedrock_ore} metadata value, clamped into the BASE range. */
    public static BedrockOreType fromMeta(int meta) {
        BedrockOreType[] values = values();
        return values[Math.floorMod(meta, values.length)];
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
