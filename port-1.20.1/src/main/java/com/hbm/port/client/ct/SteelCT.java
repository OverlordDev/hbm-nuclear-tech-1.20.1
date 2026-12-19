package com.hbm.port.client.ct;

/**
 * Port of the fragment selection of {@code com.hbm.render.block.ct.CT} and {@code CTContext}.
 *
 * <p>For each face the eight neighbours are tested in lexical order
 * {@code TL, TC, TR, CL, CR, BL, BC, BR}; every corner then picks one fragment family from its
 * two edge neighbours and the diagonal. The family decides which quarter of the connected
 * texture is used: {@code F} (unconnected) comes from the 2x2 split of the base tile, the other
 * families from the 4x4 connected layout ({@code C} corner, {@code V} vertical, {@code H}
 * horizontal, {@code J} junction).</p>
 */
public final class SteelCT {
    public static final int F = 0;
    public static final int C = 4;
    public static final int J = 8;
    public static final int H = 12;
    public static final int V = 16;

    /** {@code CTContext.cornerType}. */
    public static int cornerType(boolean horizontal, boolean corner, boolean vertical) {
        if (vertical && horizontal && corner) return C;
        if (vertical && horizontal) return J;
        if (vertical) return V;
        if (horizontal) return H;
        return F;
    }

    /**
     * The four corner fragments of one face as the original's {@code itl, itr, ibl, ibr}:
     * the corner position bits are OR-ed in ({@code t|l}, {@code t|r}, {@code b|l}, {@code b|r}).
     */
    public static int[] faceFragments(boolean[] neighbours) {
        int tl = cornerType(neighbours[3], neighbours[0], neighbours[1]);
        int tr = cornerType(neighbours[4], neighbours[2], neighbours[1]);
        int bl = cornerType(neighbours[3], neighbours[5], neighbours[6]);
        int br = cornerType(neighbours[4], neighbours[7], neighbours[6]);
        return new int[]{tl, tr | 1, bl | 2, br | 3};
    }

    /** {@code CT.isF}/{@code isC}/{@code isJ}/{@code isH}/{@code isV} as one family index. */
    public static int family(int fragment) {
        if (fragment >= V && fragment < V + 4) return 4;
        if (fragment >= H && fragment < H + 4) return 3;
        if (fragment >= J && fragment < J + 4) return 2;
        if (fragment >= C && fragment < C + 4) return 1;
        return 0;
    }

    public static boolean right(int fragment) { return (fragment & 1) != 0; }
    public static boolean bottom(int fragment) { return (fragment & 2) != 0; }

    private SteelCT() { }
}
