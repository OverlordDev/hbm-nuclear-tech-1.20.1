package com.hbm.port.machine.rbmk;

/** The ten control/monitoring blocks of stage 2a and their original registry ids. */
public enum RbmkPanelKind {
    CONSOLE("rbmk_console", "container.rbmkConsole"),
    CRANE("rbmk_crane_console", "container.rbmkCraneConsole"),
    DISPLAY("rbmk_display", "tile.rbmk_display.name"),
    GRAPH("rbmk_graph", "container.rbmkGraph"),
    GAUGE("rbmk_gauge", "container.rbmkGauge"),
    INDICATOR("rbmk_indicator", "container.rbmkIndicator"),
    NUMITRON("rbmk_numitron", "container.rbmkNumitron"),
    LEVER("rbmk_lever", "container.rbmkLever"),
    KEYPAD("rbmk_key_pad", "container.rbmkKeyPad"),
    TERMINAL("rbmk_terminal", "container.rbmkTerminal");

    public final String id;
    public final String titleKey;

    RbmkPanelKind(String id, String titleKey) {
        this.id = id;
        this.titleKey = titleKey;
    }

    public boolean hasGui() {
        return this != DISPLAY;
    }

    public static RbmkPanelKind byId(int id) {
        return values()[Math.floorMod(id, values().length)];
    }
}
