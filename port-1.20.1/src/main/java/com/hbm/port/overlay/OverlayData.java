package com.hbm.port.overlay;

import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * One crosshair look-overlay: the part of the original {@code ILookOverlay.printGeneric}
 * call that is not rendering. Lines keep the original string form, including the
 * {@code &[color&]} prefix parsed by {@link LookOverlayFormat#parseColorPrefix} and the
 * section-sign colour codes the original built with {@code EnumChatFormatting}.
 */
public record OverlayData(String title, int titleColor, int backgroundColor, List<String> lines) {
    /** The colours used by almost every original {@code printHook}: yellow on dark yellow-green. */
    public static final int STANDARD_TITLE_COLOR = 0xffff00;
    public static final int STANDARD_BACKGROUND_COLOR = 0x404000;
    /** Foundry machines ({@code FoundryCastingBase}, {@code FoundryOutlet}, strand caster). */
    public static final int FOUNDRY_TITLE_COLOR = 0xFF4000;
    public static final int FOUNDRY_BACKGROUND_COLOR = 0x401000;

    public OverlayData {
        lines = lines == null ? List.of() : List.copyOf(lines);
    }

    public static OverlayData standard(String title, List<String> lines) {
        return new OverlayData(title, STANDARD_TITLE_COLOR, STANDARD_BACKGROUND_COLOR, lines);
    }

    public static OverlayData standard(Component title, List<String> lines) {
        return standard(title == null ? "" : title.getString(), lines);
    }

    public static OverlayData foundry(Component title, List<String> lines) {
        return new OverlayData(title == null ? "" : title.getString(), FOUNDRY_TITLE_COLOR, FOUNDRY_BACKGROUND_COLOR, lines);
    }
}
