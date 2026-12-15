package com.hbm.port.block.rails;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Port of {@code RailStandardCurveBase}: Standard Gauge Curve Rail (5m), radius 4, 13 fill
 * cells. Wide7 and Wide9 subclass this with their original widths and cell tables.
 */
public class RailStandardCurveBase extends RailDummyBlock {
    /** {a, b, kind}: cell = d*a + r*b with d = opposite(core facing), r = clockwise(core facing); kind 0 = faces d, 1 = faces r. */
    protected static final int[][] BASE_5M = {
            {1, 0, 0}, {0, 1, 1}, {1, 1, 1}, {1, 2, 1}, {2, 1, 0}, {2, 2, 0}, {3, 1, 0},
            {3, 2, 0}, {2, 3, 1}, {3, 3, 1}, {4, 3, 0}, {3, 4, 1}, {4, 4, 1}
    };

    protected final int width;

    public RailStandardCurveBase(Properties properties) {
        this(properties, 4, RailVisual.CURVE);
    }

    protected RailStandardCurveBase(Properties properties, int width, RailVisual visual) {
        super(properties, visual);
        this.width = width;
    }

    public int width() {
        return width;
    }

    @Override
    protected int[] dimensions() {
        return new int[] {0, 0, width, 0, width, 0};
    }

    @Override
    protected int placementOffset() {
        return 0;
    }

    @Override
    public TrackGauge getGauge(Level world, BlockPos pos) {
        return TrackGauge.STANDARD;
    }

    protected int[][] fillDefs() {
        return BASE_5M;
    }

    protected int[][] checkDefs() {
        return fillDefs();
    }

    @Override
    protected boolean checkRequirement(Level level, BlockPos placed, Direction dir, int offset) {
        // Original curve checkRequirement ignores the offset and uses the placed position directly.
        Direction d = dir.getOpposite();
        Direction r = dir.getClockWise();
        for (int[] def : checkDefs()) {
            BlockPos cell = placed.offset(d.getStepX() * def[0] + r.getStepX() * def[1], 0,
                    d.getStepZ() * def[0] + r.getStepZ() * def[1]);
            if (!level.getBlockState(cell).canBeReplaced()) return false;
        }
        return true;
    }

    @Override
    protected List<DummyCell> fillCells(Level level, BlockPos placed, BlockPos core, Direction dir) {
        Direction d = dir.getOpposite();
        Direction r = dir.getClockWise();
        List<DummyCell> cells = new ArrayList<>();
        for (int[] def : fillDefs()) {
            BlockPos cell = placed.offset(d.getStepX() * def[0] + r.getStepX() * def[1], 0,
                    d.getStepZ() * def[0] + r.getStepZ() * def[1]);
            cells.add(new DummyCell(cell, def[2] == 0 ? d : r));
        }
        return cells;
    }

    @Override
    protected RailVec3 snapAndMove(Level world, BlockPos pos, double trainX, double trainY, double trainZ,
            double motionX, double motionY, double motionZ, double speed, RailContext info, MoveContext context) {
        BlockPos core = findCore(world, pos);
        if (core == null) return new RailVec3(trainX, trainY, trainZ);
        int cX = core.getX();
        int cZ = core.getZ();
        Direction dir = world.getBlockState(core).getValue(FACING);
        Direction rot = dir.getClockWise();

        double turnRadius = width;
        double axisDist = width + 0.5D;

        RailVec3 vec = new RailVec3(trainX, trainY, trainZ);
        double axisX = cX + 0.5D + dir.getStepX() * 0.5D + rot.getStepX() * axisDist;
        double axisZ = cZ + 0.5D + dir.getStepZ() * 0.5D + rot.getStepZ() * axisDist;

        RailVec3 dist = new RailVec3(vec.x - axisX, 0.0D, vec.z - axisZ);
        dist = dist.normalize();
        dist.x *= turnRadius;
        dist.z *= turnRadius;

        double moveAngle = Math.atan2(motionX, motionZ) * 180.0D / Math.PI + 90.0D;
        double y = pos.getY();

        if (speed == 0.0D) {
            info.dist(0.0D).pos(new BlockPos(pos.getX(), pos.getY(), pos.getZ())).yaw((float) moveAngle);
            return new RailVec3(axisX + dist.x, y, axisZ + dist.z);
        }

        double angleDeg = Math.atan2(dist.x, dist.z) * 180.0D / Math.PI + 90.0D;
        if (dir == Direction.WEST) angleDeg -= 90.0D;
        if (dir == Direction.EAST) angleDeg += 90.0D;
        if (dir == Direction.SOUTH) angleDeg += 180.0D;
        angleDeg = RailMath.wrapAngleTo180(angleDeg);
        double length90Deg = turnRadius * Math.PI / 2.0D;
        double angularChange = speed / length90Deg * 90.0D;

        Direction moveDir;
        if (Math.abs(motionX) > Math.abs(motionZ)) {
            moveDir = motionX > 0 ? Direction.EAST : Direction.WEST;
        } else {
            moveDir = motionZ > 0 ? Direction.SOUTH : Direction.NORTH;
        }

        if (moveDir == dir || moveDir == rot.getOpposite()) {
            angularChange *= -1.0D;
        }

        double effAngle = angleDeg + angularChange;
        moveAngle += angularChange;

        if (effAngle > 90.0D) {
            double angleOvershoot = effAngle - 90.0D;
            moveAngle -= angleOvershoot;
            double lengthOvershoot = angleOvershoot * length90Deg / 90.0D;
            info.dist(lengthOvershoot * Math.signum(speed * angularChange))
                    .pos(new BlockPos(cX - dir.getStepX() * width + rot.getStepX() * (width + 1), pos.getY(),
                            cZ - dir.getStepZ() * width + rot.getStepZ() * (width + 1)))
                    .yaw((float) moveAngle);
            return new RailVec3(axisX - dir.getStepX() * turnRadius, y + 0.1875D, axisZ - dir.getStepZ() * turnRadius);
        }

        if (effAngle < 0.0D) {
            double angleOvershoot = -effAngle;
            moveAngle -= angleOvershoot;
            double lengthOvershoot = angleOvershoot * length90Deg / 90.0D;
            info.dist(-lengthOvershoot * Math.signum(speed * angularChange))
                    .pos(new BlockPos(cX + dir.getStepX(), pos.getY(), cZ + dir.getStepZ()))
                    .yaw((float) moveAngle);
            return new RailVec3(axisX - rot.getStepX() * turnRadius, y + 0.1875D, axisZ - rot.getStepZ() * turnRadius);
        }

        double radianChange = angularChange * Math.PI / 180.0D;
        dist.rotateAroundY((float) radianChange);
        return new RailVec3(axisX + dist.x, y + 0.1875D, axisZ + dist.z);
    }
}
