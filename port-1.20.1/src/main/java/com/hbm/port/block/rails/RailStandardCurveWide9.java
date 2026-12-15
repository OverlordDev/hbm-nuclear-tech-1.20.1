package com.hbm.port.block.rails;

/** Port of {@code RailStandardCurveWide9}: Standard Gauge Curve Rail (9m), radius 8, 26 cells. */
public class RailStandardCurveWide9 extends RailStandardCurveBase {
    private static final int[][] WIDE9 = {
            {1, 0, 0}, {2, 0, 0}, {0, 1, 1}, {1, 1, 0}, {2, 1, 0}, {3, 1, 0}, {4, 1, 0},
            {2, 2, 1}, {3, 2, 1}, {4, 2, 1}, {5, 2, 0}, {4, 3, 1}, {5, 3, 1}, {5, 4, 1},
            {6, 3, 0}, {6, 4, 0}, {7, 4, 0}, {6, 5, 1}, {7, 5, 1}, {6, 6, 1}, {7, 6, 1},
            {7, 7, 1}, {7, 8, 1}, {8, 6, 0}, {8, 7, 0}, {8, 8, 0}
    };

    public RailStandardCurveWide9(Properties properties) {
        super(properties, 8, RailVisual.CURVE_WIDE9);
    }

    @Override
    protected int[][] fillDefs() {
        return WIDE9;
    }

    @Override
    protected int[][] checkDefs() {
        return WIDE9;
    }
}
