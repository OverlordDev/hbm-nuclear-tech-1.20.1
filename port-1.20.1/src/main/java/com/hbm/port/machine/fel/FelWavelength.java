package com.hbm.port.machine.fel;

import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Port of {@code com.hbm.items.machine.ItemFELCrystal.EnumWavelengths}, in the original
 * declaration order. The ordinal is the mode value used by the FEL power formula and by the
 * SILEX laser-strength gate, so the order must not change: {@code NULL, IR, VISIBLE, UV, GAMMA,
 * DRX}.
 *
 * <p>{@code name} and {@code wavelengthRange} are the original lang keys; {@code NULL} keeps the
 * original literal strings {@code "la creatura"} and {@code "6 dollar"}. The colours are the
 * original {@code renderedBeamColor}/{@code guiColor} values and the original
 * {@link ChatFormatting} text colours.</p>
 */
public enum FelWavelength {
    /** No crystal: no beam, no power draw, {@code "la creatura"}. */
    NULL("la creatura", "6 dollar", 0x010101, 0x010101, ChatFormatting.WHITE),
    IR("wavelengths.name.ir", "wavelengths.waveRange.ir", 0xBB1010, 0xCC4040, ChatFormatting.RED),
    VISIBLE("wavelengths.name.visible", "wavelengths.waveRange.visible", 0, 0, ChatFormatting.GREEN),
    UV("wavelengths.name.uv", "wavelengths.waveRange.uv", 0x0A1FC4, 0x00EFFF, ChatFormatting.AQUA),
    GAMMA("wavelengths.name.gamma", "wavelengths.waveRange.gamma", 0x150560, 0xEF00FF, ChatFormatting.LIGHT_PURPLE),
    DRX("wavelengths.name.drx", "wavelengths.waveRange.drx", 0xFF0000, 0xFF0000, ChatFormatting.DARK_RED);

    /** {@code TileEntityFEL.powerReq}: the base draw before the 3^ordinal mode scaling. */
    public static final int POWER_REQUIREMENT = 1_250;

    public final String name;
    public final String wavelengthRange;
    public final int renderedBeamColor;
    public final int guiColor;
    public final ChatFormatting textColor;

    FelWavelength(String name, String wavelengthRange, int renderedBeamColor, int guiColor, ChatFormatting textColor) {
        this.name = name;
        this.wavelengthRange = wavelengthRange;
        this.renderedBeamColor = renderedBeamColor;
        this.guiColor = guiColor;
        this.textColor = textColor;
    }

    /** {@code powerReq * (mode.ordinal() == 0 ? 0 : 3^mode.ordinal())}. */
    public int powerRequirement() {
        return this.ordinal() == 0 ? 0 : POWER_REQUIREMENT * (int) Math.pow(3D, this.ordinal());
    }

    /** The original {@code I18nUtil.resolveKey(mode.name)}: a key, or the literal for {@code NULL}. */
    public Component displayName() {
        return this.name.startsWith("wavelengths.") ? Component.translatable(this.name) : Component.literal(this.name);
    }

    /** The original {@code I18nUtil.resolveKey(mode.wavelengthRange)}. */
    public Component range() {
        return this.wavelengthRange.startsWith("wavelengths.")
                ? Component.translatable(this.wavelengthRange) : Component.literal(this.wavelengthRange);
    }

    /**
     * The original {@code EnumWavelengths.valueOf} used by NBT and packet code. A missing or
     * unknown name falls back to {@link #NULL} instead of throwing, so a corrupt tag cannot crash
     * the server; every name written by this port round-trips exactly.
     */
    public static FelWavelength byName(String name) {
        if (name == null) return NULL;
        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return NULL;
        }
    }
}
