package com.hbm.port.block.rails;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * Port of {@code RailStandardBuffer}: Standard Gauge Buffer Stop Rail (5m). The original Z-axis
 * collision comparison {@code buffer != vec.xCoord} (a copy of the X branch) is kept verbatim.
 */
public class RailStandardBuffer extends RailDummyBlock {
    public RailStandardBuffer(Properties properties) {
        super(properties, RailVisual.BUFFER);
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
    protected RailVec3 snapAndMove(Level world, BlockPos pos, double trainX, double trainY, double trainZ,
            double motionX, double motionY, double motionZ, double speed, RailContext info, MoveContext context) {
        BlockPos core = findCore(world, pos);
        if (core == null) return new RailVec3(trainX, trainY, trainZ);
        int cX = core.getX();
        int cZ = core.getZ();
        Direction dir = world.getBlockState(core).getValue(FACING);
        Direction rot = dir.getClockWise();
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
            vec.y = y + 0.1875D;
            vec.z = cZ + 0.5D + rot.getStepZ() * 0.5D;

            double nX = dir == Direction.EAST ? -1.0D - context.collisionBogieDistance : 2.0D;
            double pX = dir == Direction.WEST ? 0.0D - context.collisionBogieDistance : 3.0D;
            double buffer = RailMath.clamp(targetX, cX - nX, cX + pX);

            if (buffer != vec.x) {
                context.collision = true;
                context.overshoot = Math.abs(buffer - vec.x);
                vec.x = buffer;
                return vec;
            }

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
            vec.x = cX + 0.5D + rot.getStepX() * 0.5D;
            vec.y = y + 0.1875D;
            vec.z = RailMath.clamp(targetZ, cZ - 2.0D, cZ + 3.0D);

            double nZ = dir == Direction.SOUTH ? -1.0D - context.collisionBogieDistance : 2.0D;
            double pZ = dir == Direction.NORTH ? 0.0D - context.collisionBogieDistance : 3.0D;
            double buffer = RailMath.clamp(targetZ, cZ - nZ, cZ + pZ);

            // Verbatim original condition; the X branch is checked against vec.x.
            if (buffer != vec.x) {
                context.collision = true;
                context.overshoot = Math.abs(buffer - vec.z);
                vec.z = buffer;
                return vec;
            }

            info.dist(Math.abs(targetZ - vec.z) * Math.signum(speed));
            info.pos(new BlockPos(cX, pos.getY(), cZ + (motionZ * speed > 0.0D ? 3 : -3)));
        }
        return vec;
    }
}
