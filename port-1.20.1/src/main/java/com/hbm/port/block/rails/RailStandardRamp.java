package com.hbm.port.block.rails;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code RailStandardRamp}: Standard Gauge Ramp Rail (5m). Two stacked 2x5 boxes are
 * filled (the upper layer uses dummy metadata UP, like the original second fillSpace call) and
 * the original five detail collision boxes are rotated around the core and clipped per cell.
 */
public class RailStandardRamp extends RailDummyBlock {
    private static final int[] UPPER = new int[] {1, -1, 2, 2, 1, 0};
    private static final double[][] BOUNDING = {
            {-2.5D, 0.0D, -1.5D, -1.5D, 0.1D, 0.5D},
            {-1.5D, 0.0D, -1.5D, -0.5D, 0.3D, 0.5D},
            {-0.5D, 0.0D, -1.5D, 0.5D, 0.5D, 0.5D},
            {0.5D, 0.0D, -1.5D, 1.5D, 0.7D, 0.5D},
            {1.5D, 0.0D, -1.5D, 2.5D, 0.9D, 0.5D}
    };

    public RailStandardRamp(Properties properties) {
        super(properties, RailVisual.RAMP);
    }

    @Override
    protected int[] dimensions() {
        return new int[] {0, 0, 2, 2, 1, 0};
    }

    @Override
    protected int placementOffset() {
        return 2;
    }

    @Override
    public TrackGauge getGauge(Level world, BlockPos pos) {
        return TrackGauge.STANDARD;
    }

    @Override
    protected boolean checkRequirement(Level level, BlockPos placed, Direction dir, int offset) {
        BlockPos core = placed.relative(dir.getOpposite(), offset);
        return checkBox(level, core, dimensions(), placed, dir) && checkBox(level, core, UPPER, placed, dir);
    }

    @Override
    protected List<DummyCell> fillCells(Level level, BlockPos placed, BlockPos core, Direction dir) {
        List<DummyCell> cells = new ArrayList<>();
        addBox(cells, core, dimensions(), dir);
        addBox(cells, core, UPPER, dir);
        return cells;
    }

    private static void addBox(List<DummyCell> cells, BlockPos core, int[] dims, Direction dir) {
        int[] rot = RailMath.rotate(dims, dir);
        for (int a = core.getX() - rot[4]; a <= core.getX() + rot[5]; a++) {
            for (int b = core.getY() - rot[1]; b <= core.getY() + rot[0]; b++) {
                for (int c = core.getZ() - rot[2]; c <= core.getZ() + rot[3]; c++) {
                    if (a == core.getX() && b == core.getY() && c == core.getZ()) continue;
                    Direction meta;
                    if (b < core.getY()) meta = Direction.DOWN;
                    else if (b > core.getY()) meta = Direction.UP;
                    else if (a < core.getX()) meta = Direction.WEST;
                    else if (a > core.getX()) meta = Direction.EAST;
                    else if (c < core.getZ()) meta = Direction.NORTH;
                    else meta = Direction.SOUTH;
                    cells.add(new DummyCell(new BlockPos(a, b, c), meta));
                    if (cells.size() > 2000) return;
                }
            }
        }
    }

    @Override
    protected VoxelShape shapeAt(BlockState state, BlockGetter level, BlockPos pos) {
        BlockPos core = findCore(level, pos);
        if (core == null) return FLAT;
        Direction rot = level.getBlockState(core).getValue(FACING).getClockWise();
        double ox = core.getX() + 0.5D;
        double oy = core.getY();
        double oz = core.getZ() + 0.5D;
        VoxelShape shape = Shapes.empty();
        for (double[] b : BOUNDING) {
            double x0;
            double z0;
            double x1;
            double z1;
            switch (rot) {
                case NORTH -> {
                    x0 = b[0];
                    z0 = b[2];
                    x1 = b[3];
                    z1 = b[5];
                }
                case EAST -> {
                    x0 = -b[5];
                    z0 = b[0];
                    x1 = -b[2];
                    z1 = b[3];
                }
                case SOUTH -> {
                    x0 = -b[3];
                    z0 = -b[5];
                    x1 = -b[0];
                    z1 = -b[2];
                }
                case WEST -> {
                    x0 = b[2];
                    z0 = -b[3];
                    x1 = b[5];
                    z1 = -b[0];
                }
                default -> {
                    continue;
                }
            }
            double wx0 = ox + x0;
            double wy0 = oy + b[1];
            double wz0 = oz + z0;
            double wx1 = ox + x1;
            double wy1 = oy + b[4];
            double wz1 = oz + z1;
            double cx0 = Math.max(wx0, pos.getX());
            double cy0 = Math.max(wy0, pos.getY());
            double cz0 = Math.max(wz0, pos.getZ());
            double cx1 = Math.min(wx1, pos.getX() + 1.0D);
            double cy1 = Math.min(wy1, pos.getY() + 1.0D);
            double cz1 = Math.min(wz1, pos.getZ() + 1.0D);
            if (cx1 > cx0 && cy1 > cy0 && cz1 > cz0) {
                shape = Shapes.or(shape, Shapes.box(cx0 - pos.getX(), cy0 - pos.getY(), cz0 - pos.getZ(),
                        cx1 - pos.getX(), cy1 - pos.getY(), cz1 - pos.getZ()));
            }
        }
        return shape.optimize();
    }

    @Override
    protected RailVec3 snapAndMove(Level world, BlockPos pos, double trainX, double trainY, double trainZ,
            double motionX, double motionY, double motionZ, double speed, RailContext info, MoveContext context) {
        BlockPos core = findCore(world, pos);
        if (core == null) return new RailVec3(trainX, trainY, trainZ);
        int cX = core.getX();
        int cY = core.getY();
        int cZ = core.getZ();
        Direction dir = world.getBlockState(core).getValue(FACING);
        Direction rot = dir.getClockWise();
        RailVec3 vec = new RailVec3(trainX, trainY, trainZ);
        if (dir == Direction.EAST || dir == Direction.WEST) {
            double targetX = trainX;
            if (motionX > 0) {
                targetX += speed;
                info.yaw(-90.0F);
            } else {
                targetX -= speed;
                info.yaw(90.0F);
            }
            double dist = (cX + 0.5D - targetX + 2.5D) / 5.0D;
            vec.x = RailMath.clamp(targetX, cX - 2.0D, cX + 3.0D);
            vec.y = RailMath.clamp(dir == Direction.EAST ? cY + dist : cY + 1.0D - dist, cY, cY + 1.0D) + 0.1875D;
            vec.z = cZ + 0.5D + rot.getStepZ() * 0.5D;
            info.dist(Math.abs(targetX - vec.x) * Math.signum(speed));
            info.pos(new BlockPos(cX + (motionX * speed > 0.0D ? 3 : -3),
                    cY + ((motionX * speed > 0.0D) ^ (dir == Direction.EAST) ? 1 : 0), cZ));
        } else {
            double targetZ = trainZ;
            if (motionZ > 0) {
                targetZ += speed;
                info.yaw(0.0F);
            } else {
                targetZ -= speed;
                info.yaw(180.0F);
            }
            double dist = (cZ + 0.5D - targetZ + 2.5D) / 5.0D;
            vec.x = cX + 0.5D + rot.getStepX() * 0.5D;
            vec.y = RailMath.clamp(dir == Direction.SOUTH ? cY + dist : cY + 1.0D - dist, cY, cY + 1.0D) + 0.1875D;
            vec.z = RailMath.clamp(targetZ, cZ - 2.0D, cZ + 3.0D);
            info.dist(Math.abs(targetZ - vec.z) * Math.signum(speed));
            info.pos(new BlockPos(cX,
                    cY + ((motionZ * speed > 0.0D) ^ (dir == Direction.SOUTH) ? 1 : 0),
                    cZ + (motionZ * speed > 0.0D ? 3 : -3)));
        }
        return vec;
    }
}
