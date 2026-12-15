package com.hbm.port.block.rails;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** Port of {@code RailNarrowStraight}: narrow gauge straight piece, 1x5 cells, 1m model per cell. */
public class RailNarrowStraight extends RailDummyBlock {
    public RailNarrowStraight(Properties properties) {
        super(properties, RailVisual.NARROW_STRAIGHT);
    }

    @Override
    protected int[] dimensions() {
        return new int[] {0, 0, 2, 2, 0, 0};
    }

    @Override
    protected int placementOffset() {
        return 2;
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
        RailVec3 vec = new RailVec3(trainX, trainY, trainZ);
        double y = pos.getY();
        if (dir == Direction.EAST || dir == Direction.WEST) {
            double targetX = trainX;
            if (motionX > 0) {
                targetX += speed;
                info.yaw(-90.0F);
            } else {
                targetX -= speed;
                info.yaw(90.0F);
            }
            vec.x = RailMath.clamp(targetX, cX - 2.0D, cX + 3.0D);
            vec.y = y;
            vec.z = cZ + 0.5D;
            info.dist(Math.abs(targetX - vec.x) * Math.signum(speed));
            info.pos(new BlockPos(cX + (motionX * speed > 0.0D ? 3 : -3), pos.getY(), cZ));
        } else {
            double targetZ = trainZ;
            if (motionZ > 0) {
                targetZ += speed;
                info.yaw(0.0F);
            } else {
                targetZ -= speed;
                info.yaw(180.0F);
            }
            vec.x = cX + 0.5D;
            vec.y = y;
            vec.z = RailMath.clamp(targetZ, cZ - 2.0D, cZ + 3.0D);
            info.dist(Math.abs(targetZ - vec.z) * Math.signum(speed));
            info.pos(new BlockPos(cX, pos.getY(), cZ + (motionZ * speed > 0.0D ? 3 : -3)));
        }
        return vec;
    }
}
