package com.hbm.port.block.rails;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Port of {@code com.hbm.blocks.rail.IRailNTM}, the rail geometry contract of the original train system. */
public interface IRailNTM {
    RailVec3 getSnappingPos(Level world, BlockPos pos, double trainX, double trainY, double trainZ);

    RailVec3 getTravelLocation(Level world, BlockPos pos, double trainX, double trainY, double trainZ,
            double motionX, double motionY, double motionZ, double speed, RailContext info, MoveContext context);

    TrackGauge getGauge(Level world, BlockPos pos);

    enum TrackGauge { STANDARD, NARROW }

    /** Wrapper for the exit data of one rail segment. */
    final class RailContext {
        public float yaw;
        public double overshoot;
        public BlockPos pos;

        public RailContext yaw(float y) {
            this.yaw = y;
            return this;
        }

        public RailContext dist(double d) {
            this.overshoot = d;
            return this;
        }

        public RailContext pos(BlockPos p) {
            this.pos = p;
            return this;
        }
    }

    /** Additional movement state such as buffer-stop collisions. */
    final class MoveContext {
        public RailCheckType type;
        public double collisionBogieDistance;
        public boolean collision = false;
        public double overshoot;

        public MoveContext(RailCheckType type, double collisionBogieDistance) {
            this.type = type;
            this.collisionBogieDistance = collisionBogieDistance;
        }
    }

    enum RailCheckType { CORE, FRONT, BACK, OTHER }
}
