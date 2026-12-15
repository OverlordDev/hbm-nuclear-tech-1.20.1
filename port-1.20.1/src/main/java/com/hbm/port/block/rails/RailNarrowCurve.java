package com.hbm.port.block.rails;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Port of {@code RailNarrowCurve}: narrow gauge 90 degree bend, radius 4.5, 5x5 box fill. */
public class RailNarrowCurve extends RailDummyBlock {
    public RailNarrowCurve(Properties properties) {
        super(properties, RailVisual.NARROW_CURVE);
    }

    @Override
    protected int[] dimensions() {
        return new int[] {0, 0, 4, 0, 4, 0};
    }

    @Override
    protected int placementOffset() {
        return 0;
    }

    @Override
    public TrackGauge getGauge(Level world, BlockPos pos) {
        return TrackGauge.NARROW;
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

        double turnRadius = 4.5D;

        RailVec3 vec = new RailVec3(trainX, trainY, trainZ);
        double axisX = cX + 0.5D + dir.getStepX() * 0.5D + rot.getStepX() * turnRadius;
        double axisZ = cZ + 0.5D + dir.getStepZ() * 0.5D + rot.getStepZ() * turnRadius;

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
                    .pos(new BlockPos(cX - dir.getStepX() * 4 + rot.getStepX() * 5, pos.getY(),
                            cZ - dir.getStepZ() * 4 + rot.getStepZ() * 5))
                    .yaw((float) moveAngle);
            return new RailVec3(axisX - dir.getStepX() * turnRadius, y, axisZ - dir.getStepZ() * turnRadius);
        }

        if (effAngle < 0.0D) {
            double angleOvershoot = -effAngle;
            moveAngle -= angleOvershoot;
            double lengthOvershoot = angleOvershoot * length90Deg / 90.0D;
            info.dist(-lengthOvershoot * Math.signum(speed * angularChange))
                    .pos(new BlockPos(cX + dir.getStepX(), pos.getY(), cZ + dir.getStepZ()))
                    .yaw((float) moveAngle);
            return new RailVec3(axisX - rot.getStepX() * turnRadius, y, axisZ - rot.getStepZ() * turnRadius);
        }

        double radianChange = angularChange * Math.PI / 180.0D;
        dist.rotateAroundY((float) radianChange);
        return new RailVec3(axisX + dist.x, y, axisZ + dist.z);
    }
}
