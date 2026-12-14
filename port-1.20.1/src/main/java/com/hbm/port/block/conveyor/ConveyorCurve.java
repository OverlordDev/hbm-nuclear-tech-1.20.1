package com.hbm.port.block.conveyor;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * The three bend states of the original 1.7.10 metadata: {@code 2..5} straight, {@code 6..9} the
 * left curve and {@code 10..13} the right curve. The port keeps the same three states as a block
 * property instead of packing them into four metadata bits; {@code BlockConveyorBendable}'s
 * {@code getPathDirection(meta)} (0, 1, 2) maps one to one.
 */
public enum ConveyorCurve implements StringRepresentable {
    STRAIGHT,
    LEFT,
    RIGHT;

    /** The original's shift-click screwdriver cycle: straight to left to right to straight. */
    public ConveyorCurve next() {
        return this == STRAIGHT ? LEFT : this == LEFT ? RIGHT : STRAIGHT;
    }

    @Override
    public String getSerializedName() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
