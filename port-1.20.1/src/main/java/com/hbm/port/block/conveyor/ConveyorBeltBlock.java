package com.hbm.port.block.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code BlockConveyor} / {@code BlockConveyorExpress} / {@code BlockConveyorDouble} /
 * {@code BlockConveyorTriple}: one class, four {@link ConveyorKind}s.
 *
 * <p>The three variants only differ in the original in the travel speed (express, 3x) and the
 * snapping lane (double and triple). Both are the original formulas:
 * {@code BlockConveyorExpress.getTravelLocation} passed {@code speed * 3} to the base, and the
 * double/triple {@code getClosestSnappingPosition} offset the snapping point perpendicular to the
 * travel direction by 0.25 and by 0.3125 (with the triple's 0.15 dead zone in the middle).</p>
 */
public class ConveyorBeltBlock extends BendableConveyorBlock {
    private final ConveyorKind kind;

    public ConveyorBeltBlock(Properties properties, ConveyorKind kind) {
        super(properties);
        this.kind = kind;
    }

    public ConveyorKind kind() {
        return this.kind;
    }

    @Override
    protected boolean bendsIntoLift() {
        return this.kind.snakesAndLadders;
    }

    /** {@code BlockConveyorExpress.getTravelLocation}: the base location at three times the speed. */
    @Override
    public Vec3 getTravelLocation(BlockGetter level, BlockPos pos, Vec3 itemPos, double speed) {
        return super.getTravelLocation(level, pos, itemPos, speed * this.kind.speedMultiplier);
    }

    @Override
    public Vec3 getClosestSnappingPosition(BlockGetter level, BlockPos pos, Vec3 itemPos) {
        if (this.kind != ConveyorKind.DOUBLE && this.kind != ConveyorKind.TRIPLE) {
            return super.getClosestSnappingPosition(level, pos, itemPos);
        }

        Direction dir = this.getTravelDirection(level, pos, itemPos);
        Vec3 clamped = clampToBlock(pos, itemPos);

        double posX = pos.getX() + 0.5D;
        double posZ = pos.getZ() + 0.5D;

        if (this.kind == ConveyorKind.DOUBLE) {
            if (dir.getStepX() != 0) {
                posX = clamped.x;
                posZ += clamped.z > posZ ? 0.25D : -0.25D;
            }
            if (dir.getStepZ() != 0) {
                posZ = clamped.z;
                posX += clamped.x > posX ? 0.25D : -0.25D;
            }
        } else {
            if (dir.getStepX() != 0) {
                posX = clamped.x;
                posZ += clamped.z > posZ + 0.15D ? 0.3125D : clamped.z < posZ - 0.15D ? -0.3125D : 0.0D;
            }
            if (dir.getStepZ() != 0) {
                posZ = clamped.z;
                posX += clamped.x > posX + 0.15D ? 0.3125D : clamped.x < posX - 0.15D ? -0.3125D : 0.0D;
            }
        }

        return new Vec3(posX, pos.getY() + 0.25D, posZ);
    }
}
