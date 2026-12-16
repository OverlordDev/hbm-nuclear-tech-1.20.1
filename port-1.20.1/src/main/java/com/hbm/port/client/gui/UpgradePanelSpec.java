package com.hbm.port.client.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * Exact positions and tooltip texts of the upgrade info panels the original machine screens drew
 * with {@code GuiInfoContainer.drawInfoPanel(..., 8)} (small blue asterisk of {@code gui_utility.png}).
 * Server-safe: only the client screen turns a {@link Panel} into pixels; the GameTests pin the
 * coordinates, anchors, keys and literal lines against the 1.7.10 sources.
 */
public final class UpgradePanelSpec {
    /**
     * @param iconX/iconY   panel top-left inside the GUI
     * @param type          {@code drawInfoPanel} sprite type (8 = small blue *)
     * @param mouseAnchor   true when the original passed mouseX/mouseY as tooltip position
     * @param anchorX/anchorY fixed tooltip anchor inside the GUI when {@code mouseAnchor} is false
     * @param keys          translation keys (drawn with {@code Component.translatable})
     * @param literalLines  hardcoded original English lines (mutually exclusive with keys)
     * @param dynamic       true for the three original {@code getUpgradeInfo(tile)} panels
     */
    public record Panel(int iconX, int iconY, int size, int type, boolean mouseAnchor,
                        int anchorX, int anchorY, String[] keys, String[] literalLines, boolean dynamic) {
        public List<Component> lines() {
            List<Component> lines = new ArrayList<>();
            if (keys != null) for (String key : keys) lines.add(Component.translatable(key));
            if (literalLines != null) for (String line : literalLines) lines.add(Component.literal(line));
            return lines;
        }
    }

    public static final int SMALL_BLUE_STAR = 8;

    public static final Panel ARC_WELDER = new Panel(78, 67, 8, SMALL_BLUE_STAR, false, 78, 67,
            new String[0], new String[0], true);
    public static final Panel SOLDERING_STATION = new Panel(78, 67, 8, SMALL_BLUE_STAR, false, 78, 67,
            new String[0], new String[0], true);
    public static final Panel PYRO_OVEN = new Panel(108, 76, 8, SMALL_BLUE_STAR, false, 108, 76,
            new String[0], new String[0], true);

    public static final String[] STATIC_MIXER = {
            "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.power", "desc.gui.upgrade.overdrive"
    };
    public static final String[] STATIC_CRYSTALLIZER = {
            "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.effectiveness", "desc.gui.upgrade.overdrive"
    };
    public static final String[] STATIC_CENTRIFUGE = {
            "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.power", "desc.gui.upgrade.overdrive"
    };
    public static final String[] STATIC_CYCLOTRON = {
            "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.effectiveness", "desc.gui.upgrade.power"
    };
    public static final String[] STATIC_ELECTRIC_FURNACE = {
            "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.power"
    };
    public static final String[] STATIC_OIL_WELL = {
            "desc.gui.upgrade", "desc.gui.upgrade.speed", "desc.gui.upgrade.power",
            "desc.gui.upgrade.afterburner", "desc.gui.upgrade.overdrive"
    };

    public static final Panel MIXER = new Panel(152, 55, 8, SMALL_BLUE_STAR, true, 0, 0,
            STATIC_MIXER, null, false);
    public static final Panel CRYSTALLIZER = new Panel(117, 22, 8, SMALL_BLUE_STAR, false, 200, 45,
            STATIC_CRYSTALLIZER, null, false);
    public static final Panel CENTRIFUGE = new Panel(160, 16, 8, SMALL_BLUE_STAR, true, 0, 0,
            STATIC_CENTRIFUGE, null, false);
    public static final Panel CYCLOTRON = new Panel(49, 85, 8, SMALL_BLUE_STAR, true, 0, 0,
            STATIC_CYCLOTRON, null, false);
    public static final Panel ELECTRIC_FURNACE = new Panel(115, 19, 8, SMALL_BLUE_STAR, true, 0, 0,
            STATIC_ELECTRIC_FURNACE, null, false);
    public static final Panel OIL_WELL = new Panel(160, 21, 8, SMALL_BLUE_STAR, true, 0, 0,
            STATIC_OIL_WELL, null, false);

    public static final String[] MINING_LASER_LINES = {
            "Acceptable upgrades:",
            " -Speed (stacks to level 12)",
            " -Effectiveness (stacks to level 12)",
            " -Overdrive (stacks to level 3)",
            " -Fortune (stacks to level 3)",
            " -Smelter (exclusive)",
            " -Shredder (exclusive)",
            " -Centrifuge (exclusive)",
            " -Crystallizer (exclusive)",
            " -Nullifier"
    };
    public static final Panel MINING_LASER = new Panel(87, 31, 8, SMALL_BLUE_STAR, false, 141, 55,
            null, MINING_LASER_LINES, false);

    /** Shredder: large red exclamation panel left of the GUI when either blade is missing/broken. */
    public static final Panel SHREDDER_WARNING = new Panel(-16, 36, 16, 6, false, -8, 52,
            null, new String[]{"Error: Shredder blades are broken or missing!"}, false);

    private UpgradePanelSpec() { }
}
