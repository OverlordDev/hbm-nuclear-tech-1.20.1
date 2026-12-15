package com.hbm.port.block.rails;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Port of {@code RailStandardSwitch}: Standard Gauge Switch Rail (15m, Left). */
public class RailStandardSwitch extends RailWaypointBlock {
    public RailStandardSwitch(Properties properties) {
        super(properties, RailVisual.SWITCH);

        RailDef main = new RailDef("main");
        RailDef side = new RailDef("side");
        railDefs.add(main);
        railDefs.add(side);

        main.nodes.add(node(-8.5D, 0.5D));
        main.nodes.add(node(-7.5D, 0.5D));
        main.nodes.add(node(6.5D, 0.5D));
        main.nodes.add(node(7.5D, 0.5D));
        main.nodes.add(node(8.5D, 0.5D));

        side.nodes.add(node(-8.5D, 4.5D));
        side.nodes.add(node(-7.5D, 4.5D));
        side.nodes.add(node(-6.5D, 4.5D));
        side.nodes.add(node(-5.5D, 4.5D));
        side.nodes.add(node(-4.5D, 4.5D));
        side.nodes.add(node(-3.5D, 4.5D));
        side.nodes.add(node(-2.5D, 4.5D));
        side.nodes.add(node(-1.5D, 4.5D));
        side.nodes.add(node(-0.5D, 4.25D));
        side.nodes.add(node(0.5D, 3.9375D));
        side.nodes.add(node(1.5D, 3.375D));
        side.nodes.add(node(2.5D, 2.4625D));
        side.nodes.add(node(3.5D, 1.75D));
        side.nodes.add(node(4.5D, 1.1875D));
        side.nodes.add(node(5.5D, 0.875D));
        side.nodes.add(node(6.5D, 0.625D));
        side.nodes.add(node(7.5D, 0.5D));
        side.nodes.add(node(8.5D, 0.5D));
    }

    @Override
    protected List<DummyCell> fillCells(Level level, BlockPos placed, BlockPos core, Direction dir) {
        List<DummyCell> cells = super.fillCells(level, placed, core, dir);
        Direction d = dir.getOpposite();
        Direction r = dir.getClockWise();
        for (int i = 0; i < 4; i++) cells.add(new DummyCell(branch(placed, d, r, 2 + i, 2), r));
        for (int i = 0; i < 2; i++) cells.add(new DummyCell(branch(placed, d, r, 4 + i, 3), r));
        cells.add(new DummyCell(branch(placed, d, r, 5, 4), r));
        for (int j = 0; j < 2; j++) for (int i = 0; i < 2; i++)
            cells.add(new DummyCell(branch(placed, d, r, 6 + j, 3 + i), d));
        cells.add(new DummyCell(branch(placed, d, r, 7, 5), r));
        for (int j = 0; j < 7; j++) for (int i = 0; i < 2; i++)
            cells.add(new DummyCell(branch(placed, d, r, 8 + j, 4 + i), d));
        return cells;
    }

    @Override
    public boolean canCross(Level world, int x, int y, int z, RailVec3 from, RailVec3 to, RailDef def) {
        if (!(world.getBlockEntity(new BlockPos(x, y, z)) instanceof RailCoreBlockEntity tile)) return true;
        Direction dir = world.getBlockState(new BlockPos(x, y, z)).getValue(FACING);

        if (dir == Direction.EAST && from.x < to.x) return true;
        if (dir == Direction.WEST && from.x > to.x) return true;
        if (dir == Direction.SOUTH && from.z < to.z) return true;
        if (dir == Direction.NORTH && from.z > to.z) return true;

        if (dir == Direction.EAST && to.x < x + 0.5D + 7.0D) return true;
        if (dir == Direction.WEST && to.x > x + 0.5D - 7.0D) return true;
        if (dir == Direction.SOUTH && to.z < z + 0.5D + 7.0D) return true;
        if (dir == Direction.NORTH && to.z > z + 0.5D - 7.0D) return true;

        if (tile.isSwitched) {
            if ("side".equals(def.name)) return true;
        } else {
            if ("main".equals(def.name)) return true;
        }
        return false;
    }
}
