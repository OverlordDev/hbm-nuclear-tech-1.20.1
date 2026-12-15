package com.hbm.port.block.rails;

/**
 * Port of {@code RailStandardCurveWide7}: Standard Gauge Curve Rail (7m), radius 6. The original
 * checkRequirement was left at the 5m 13-cell table while fillSpace places 21 cells; both tables
 * are kept verbatim.
 */
public class RailStandardCurveWide7 extends RailStandardCurveBase {
    private static final int[][] WIDE7 = {
            {1, 0, 0}, {2, 0, 0}, {0, 1, 1}, {1, 1, 1}, {2, 1, 1}, {3, 1, 0}, {4, 1, 0},
            {2, 2, 1}, {3, 2, 0}, {4, 2, 0}, {5, 2, 0}, {3, 3, 1}, {4, 3, 0}, {5, 3, 0},
            {4, 4, 1}, {5, 4, 0}, {6, 4, 0}, {5, 5, 1}, {5, 6, 1}, {6, 5, 1}, {6, 6, 1}
    };

    public RailStandardCurveWide7(Properties properties) {
        super(properties, 6, RailVisual.CURVE_WIDE7);
    }

    @Override
    protected int[][] fillDefs() {
        return WIDE7;
    }

    @Override
    protected int[][] checkDefs() {
        return BASE_5M;
    }
}
