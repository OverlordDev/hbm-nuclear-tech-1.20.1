package com.hbm.port.machine.utilmachines;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;

/**
 * Geometry of the two smokestacks.
 *
 * <p>{@code MachineChimneyBrick.getDimensions()} is {@code {12, 0, 1, 1, 1, 1}} and
 * {@code MachineChimneyIndustrial.getDimensions()} is {@code {22, 0, 1, 1, 1, 1}}, both with
 * {@code getOffset() == 1}: a 3 x 13 x 3 and a 3 x 23 x 3 brick/steel tower whose core is the bottom
 * centre cell. Both blocks override {@code getAllPorts} with the same four horizontal neighbours of
 * the core ({@code TilePortShapes.flare}) and call {@code makeExtra} on exactly those four cells, so
 * only they carry a fluid proxy.</p>
 */
public final class ChimneyLayout {
    /** {@code {up, 0, 1, 1, 1, 1}} with the brick {@code up == 12} and the industrial {@code up == 22}. */
    public static final int OFFSET = 1;
    public static final int RADIUS = 1;

    public static final UtilMachineShape BRICK = build(12);
    public static final UtilMachineShape INDUSTRIAL = build(22);

    private ChimneyLayout() { }

    private static UtilMachineShape build(int up) {
        List<BlockPos> cells = new ArrayList<>(3 * (up + 1) * 3);
        for (int y = 0; y <= up; y++) {
            for (int x = -RADIUS; x <= RADIUS; x++) {
                for (int z = -RADIUS; z <= RADIUS; z++) cells.add(new BlockPos(x, y, z));
            }
        }
        Set<BlockPos> ports = new LinkedHashSet<>();
        ports.add(new BlockPos(1, 0, 0));
        ports.add(new BlockPos(-1, 0, 0));
        ports.add(new BlockPos(0, 0, 1));
        ports.add(new BlockPos(0, 0, -1));
        return new UtilMachineShape(OFFSET, RADIUS, RADIUS, 0, up, cells, ports);
    }
}
