package com.hbm.port.machine.epresschamber;

import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;

/**
 * Footprints of the two machines of this slice.
 *
 * <p>The electric press is {@code MachineEPress.getDimensions() == {2, 0, 0, 0, 0, 0}} with
 * {@code getOffset() == 0}: the clicked block is the core and the two cells above it are the shell,
 * a 1 x 3 x 1 column.</p>
 *
 * <p>The exposure chamber is the five by eleven by five hull of
 * {@code MachineExposureChamber}: {@code getDimensions() == {4, 0, 2, 2, 2, 2}} is the 5 x 5 x 5
 * tower around the core, and the overridden {@code fillSpace}/{@code getAllDimensions} pair adds the
 * five further boxes of the original table. The six boxes are the original ones; the two axes are
 * exchanged because the original calls {@code MultiblockHandlerXR.fillSpace} with the rotated
 * {@code dir}, so the table's {@code west/east} axis is the one running perpendicular to the
 * placement facing. Written in this class's frame (local {@code +X} is the facing, local
 * {@code +Z} is {@code facing.getClockWise()}) that is exactly:</p>
 *
 * <ul>
 *   <li>{@code {4, 0, 2, 2, 2, 2}}: the 5 x 5 x 5 tower;</li>
 *   <li>{@code {3, 0, 0, 0, -3, 8}} rotated: the 6 x 4 x 1 spine at local {@code z -8 .. -3};</li>
 *   <li>{@code {0, 0, 1, -1, -3, 6}} rotated, at {@code y + 2}: the left plate at local {@code x -1},
 *       {@code z -6 .. -3};</li>
 *   <li>{@code {0, 0, -1, 1, -3, 6}} rotated, at {@code y + 2}: the right plate at local {@code x +1};</li>
 *   <li>{@code {3, 0, 1, -1, 0, 1}} rotated, at {@code 7} blocks out: the left end cap at local
 *       {@code x -1}, {@code z -8 .. -7};</li>
 *   <li>{@code {3, 0, -1, 1, 0, 1}} rotated, at {@code 7} blocks out: the right end cap at local
 *       {@code x +1}.</li>
 * </ul>
 *
 * <p>The union is 173 cells, 172 of them shells, and spans 5 x 5 x 11, the same box as the original
 * {@code exposure_chamber.obj} ({@code x -2.5 .. 2.5}, {@code y 0 .. 5}, {@code z -8.5 .. 2.5}) and
 * the original render bounding box ({@code x - 8 .. x + 9}). {@code getOffset() == 2}, so the core
 * sits two blocks behind the clicked cell.</p>
 */
public final class EPressChamberLayout {
    /** {@code MachineEPress.getDimensions()}. */
    public static final int[] EPRESS_DIMENSIONS = {2, 0, 0, 0, 0, 0};
    /** {@code MachineEPress.getOffset()}: the clicked block is the core. */
    public static final int EPRESS_OFFSET = 0;
    public static final int EPRESS_PART_COUNT = 2;

    /** {@code MachineExposureChamber.getDimensions()}. */
    public static final int[] CHAMBER_DIMENSIONS = {4, 0, 2, 2, 2, 2};
    /** {@code MachineExposureChamber.getOffset()}: the core is two blocks behind the click. */
    public static final int CHAMBER_OFFSET = 2;
    /** 173 cells, the core included. */
    public static final int CHAMBER_CELL_COUNT = 173;
    public static final int CHAMBER_PART_COUNT = CHAMBER_CELL_COUNT - 1;
    public static final int CHAMBER_RADIUS_X = 2;
    public static final int CHAMBER_RADIUS_Z = 8;
    public static final int CHAMBER_ABOVE = 4;

    public static final EPressChamberShape EPRESS = buildPress();
    public static final EPressChamberShape CHAMBER = buildChamber();

    private EPressChamberLayout() { }

    private static EPressChamberShape buildPress() {
        Set<BlockPos> cells = new LinkedHashSet<>();
        EPressChamberShape.add(cells, BlockPos.ZERO, EPressChamberShape.box(2, 0, 0, 0, 0, 0));
        return new EPressChamberShape(EPRESS_OFFSET, 0, 0, 0, 2, cells);
    }

    private static EPressChamberShape buildChamber() {
        Set<BlockPos> cells = new LinkedHashSet<>();
        EPressChamberShape.add(cells, BlockPos.ZERO, EPressChamberShape.box(4, 0, 2, 2, 2, 2));
        EPressChamberShape.add(cells, BlockPos.ZERO, EPressChamberShape.box(3, 0, 8, -3, 0, 0));
        EPressChamberShape.add(cells, new BlockPos(0, 2, 0), EPressChamberShape.box(0, 0, 6, -3, 1, -1));
        EPressChamberShape.add(cells, new BlockPos(0, 2, 0), EPressChamberShape.box(0, 0, 6, -3, -1, 1));
        EPressChamberShape.add(cells, BlockPos.ZERO, EPressChamberShape.box(3, 0, 8, -7, 1, -1));
        EPressChamberShape.add(cells, BlockPos.ZERO, EPressChamberShape.box(3, 0, 8, -7, -1, 1));
        return new EPressChamberShape(CHAMBER_OFFSET, CHAMBER_RADIUS_X, CHAMBER_RADIUS_Z, 0, CHAMBER_ABOVE, cells);
    }
}
