package com.hbm.port.block.rails;

/**
 * Client-visible description of one original dummyable rail: the original OBJ, its block icon
 * texture, the optional switch sign texture, whether the original renderer shifts the model by
 * half a block along the facing axis, and whether the original drew the model on every cell.
 */
public enum RailVisual {
    STRAIGHT("blocks/rail_standard", "block/rail_standard_straight", null, true, false),
    STRAIGHT_SHORT("blocks/rail_standard_short", "block/rail_standard_straight", null, true, false),
    CURVE("blocks/rail_standard_bend", "block/rail_standard_straight", null, false, false),
    CURVE_WIDE7("blocks/rail_standard_bend_wide", "block/rail_standard_straight", null, false, false),
    CURVE_WIDE9("blocks/rail_standard_bend_wide9", "block/rail_standard_straight", null, false, false),
    RAMP("blocks/rail_standard_ramp", "block/rail_standard_straight", null, true, false),
    BUFFER("blocks/rail_standard_buffer", "block/rail_standard_buffer", null, true, false),
    SWITCH("blocks/rail_standard_switch", "block/rail_standard_straight", "block/rail_switch_sign", true, false),
    SWITCH_FLIPPED("blocks/rail_standard_switch_flipped", "block/rail_standard_straight", "block/rail_switch_sign_flipped", true, false),
    NARROW_STRAIGHT("blocks/rail_narrow", "block/rail_narrow_neo", null, false, true),
    NARROW_CURVE("blocks/rail_narrow_bend", "block/rail_narrow_neo", null, false, false);

    public final String mesh;
    public final String texture;
    public final String signTexture;
    /** Original renderWorld half-block X/Z shift for straight-like core orientations. */
    public final boolean shift;
    /** Original narrow straight drew its 1m piece on dummies as well as on the core. */
    public final boolean rendersParts;

    RailVisual(String mesh, String texture, String signTexture, boolean shift, boolean rendersParts) {
        this.mesh = mesh;
        this.texture = texture;
        this.signTexture = signTexture;
        this.shift = shift;
        this.rendersParts = rendersParts;
    }

    public boolean isSwitch() {
        return signTexture != null;
    }
}
