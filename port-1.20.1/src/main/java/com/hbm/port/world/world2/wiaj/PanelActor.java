package com.hbm.port.world.world2.wiaj;

import java.util.ArrayList;
import java.util.List;

/**
 * Headless data port of {@code com.hbm.wiaj.actors.ActorFancyPanel}: position, raw panel lines
 * (translation keys, item stacks or markers), autowrap width, orientation, the four colour
 * values and line distance/consistent-height flags. The original client font wrapping and
 * OpenGL drawing are not ported; the raw lines and autowrap value are kept so the scene data is
 * exact and testable.
 */
public final class PanelActor implements WiajActor {
    public enum Orientation { TOP, BOTTOM, LEFT, RIGHT, CENTER }

    public static final int STACK_HEIGHT = 18;

    private final int x;
    private final int y;
    private final int autowrap;
    private final List<Object[]> lines = new ArrayList<>();
    private boolean consistentHeight = false;
    private int lineDist = 2;
    private Orientation orientation = Orientation.CENTER;
    private int colorBrighter = 0xFFCCCCCC;
    private int colorDarker = 0xFF7D7D7D;
    private int colorFrame = 0xFFA0A0A0;
    private int colorBg = 0xFF302E36;

    public PanelActor(int x, int y, Object[][] raw, int autowrap) {
        this.x = x;
        this.y = y;
        this.autowrap = autowrap;
        for (Object[] line : raw) this.lines.add(line);
    }

    public PanelActor enforceConsistentHeight() {
        this.consistentHeight = true;
        return this;
    }

    public PanelActor setLineDist(int dist) {
        this.lineDist = dist;
        return this;
    }

    public PanelActor setOrientation(Orientation orientation) {
        this.orientation = orientation;
        return this;
    }

    public PanelActor setColors(int brighter, int frame, int darker, int background) {
        this.colorBrighter = brighter;
        this.colorFrame = frame;
        this.colorDarker = darker;
        this.colorBg = background;
        return this;
    }

    public PanelActor setColors(int[] colors) {
        return setColors(colors[0], colors[1], colors[2], colors[3]);
    }

    public int x() { return this.x; }
    public int y() { return this.y; }
    public int autowrap() { return this.autowrap; }
    public List<Object[]> lines() { return this.lines; }
    public boolean consistentHeight() { return this.consistentHeight; }
    public int lineDist() { return this.lineDist; }
    public Orientation orientation() { return this.orientation; }
    public int colorBrighter() { return this.colorBrighter; }
    public int colorFrame() { return this.colorFrame; }
    public int colorDarker() { return this.colorDarker; }
    public int colorBg() { return this.colorBg; }

    /** All String elements of the panel lines in order (the translation keys in practice). */
    public List<String> textKeys() {
        List<String> keys = new ArrayList<>();
        for (Object[] line : this.lines) {
            for (Object element : line) if (element instanceof String s) keys.add(s);
        }
        return keys;
    }
}
