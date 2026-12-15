package com.hbm.port.block.conveyor;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.item.EntityMovingConveyorObject}, the shared base of
 * {@link EntityMovingItem} and {@link EntityMovingPackage}.
 *
 * <p>The belt does not move items itself: it converts them into one of these entities, which
 * follows the belt line at {@code 0.0625} blocks per tick. Every piece of the original update
 * loop is here: the five tick wait before the first move, the 25 object / 400 tick cram cleanup
 * (which counts moving items <em>and</em> packages, exactly like the original), the support
 * check, the per tick travel target and the {@code enterBlock} hand-off to
 * {@link IEnterableBlock}s (including the block-below fallback). The original's cosmetic tiny
 * explosion on a cram is not ported, as before: no damage was ever dealt by it.</p>
 */
public abstract class EntityMovingConveyorObject extends Entity {
    /** {@code ServerConfig.CONVEYOR_CRAM_MAX}: the default of the unported config wrapper. */
    public static final int CRAM_MAX = 25;
    /** {@code ServerConfig.CONVEYOR_CRAM_EXPLODE}: the default of the unported config wrapper. */
    public static final boolean CRAM_EXPLODE = true;
    /** {@code EntityMovingConveyorObject.getMoveSpeed()}. */
    public static final double MOVE_SPEED = 0.0625D;

    protected int conveyorTicks;

    protected EntityMovingConveyorObject(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    /** The package carries no synced data (the original had no data watcher entry for it). */
    @Override
    protected void defineSynchedData() { }

    /** The original {@code ticksExisted} counter, incremented in {@link #tick()}. */
    public int conveyorTicks() {
        return this.conveyorTicks;
    }

    public double getMoveSpeed() {
        return MOVE_SPEED;
    }

    public abstract void enterBlock(IEnterableBlock enterable, BlockPos pos, Direction dir);

    public void enterBlockFalling(IEnterableBlock enterable, BlockPos pos) {
        this.enterBlock(enterable, pos.below(), Direction.UP);
    }

    /**
     * Drops the carried stacks when the entity leaves the belt.
     *
     * @return true if the update loop should end
     */
    public abstract boolean onLeaveConveyor();

    @Override
    public void tick() {
        this.setOldPosAndRot();

        if (this.level().isClientSide) return;
        if (this.isRemoved()) return;

        this.conveyorTicks++;

        if (this.conveyorTicks <= 5) return;

        // cram check every 20s
        if ((this.conveyorTicks + this.getId()) % 400 == 0) {
            if (this.cramCheck()) return;
        }
        BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
        BlockState state = this.level().getBlockState(pos);
        boolean isOnConveyor = state.getBlock() instanceof IConveyorBelt belt
                && belt.canItemStay(this.level(), pos, this.position());

        if (!isOnConveyor) {
            if (this.onLeaveConveyor()) return;
        } else {
            Vec3 target = ((IConveyorBelt) state.getBlock()).getTravelLocation(this.level(), pos,
                    this.position(), this.getMoveSpeed());
            this.setDeltaMovement(target.x - this.getX(), target.y - this.getY(), target.z - this.getZ());
        }

        BlockPos lastPos = pos;
        this.move(MoverType.SELF, this.getDeltaMovement());
        BlockPos newPos = BlockPos.containing(this.getX(), this.getY(), this.getZ());

        if (!lastPos.equals(newPos)) {
            BlockState newState = this.level().getBlockState(newPos);

            if (newState.getBlock() instanceof IEnterableBlock enterable) {
                this.enterBlock(enterable, newPos, entryDirection(lastPos, newPos));
            } else if (!newState.blocksMotion()) {
                BlockState below = this.level().getBlockState(newPos.below());
                if (below.getBlock() instanceof IEnterableBlock fallTarget) {
                    this.enterBlockFalling(fallTarget, newPos);
                }
            }
        }
    }

    /**
     * The original cram cleanup: at 25 or more moving objects in a 0.125 inflated box every one
     * of them is discarded and, after 400 ticks with {@code CONVEYOR_CRAM_EXPLODE}, the belt
     * block is destroyed.
     *
     * @return true if the update loop should end
     */
    private boolean cramCheck() {
        List<EntityMovingConveyorObject> objs = this.level().getEntitiesOfClass(
                EntityMovingConveyorObject.class, this.getBoundingBox().inflate(0.125D, 0.125D, 0.125D));
        if (objs.size() < CRAM_MAX) return false;

        for (EntityMovingConveyorObject obj : objs) obj.discard();

        BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
        if (CRAM_EXPLODE && this.conveyorTicks > 400
                && this.level().getBlockState(pos).getBlock() instanceof IConveyorBelt) {
            this.level().destroyBlock(pos, false);
        }
        return true;
    }

    /** The 1.7.10 {@code ForgeDirection.UNKNOWN} case; all enterables are horizontal, so UP never matches. */
    private static Direction entryDirection(BlockPos from, BlockPos to) {
        boolean sameX = from.getX() == to.getX();
        boolean sameY = from.getY() == to.getY();
        boolean sameZ = from.getZ() == to.getZ();

        if (from.getX() > to.getX() && sameY && sameZ) return Direction.EAST;
        if (from.getX() < to.getX() && sameY && sameZ) return Direction.WEST;
        if (sameX && from.getY() > to.getY() && sameZ) return Direction.UP;
        if (sameX && from.getY() < to.getY() && sameZ) return Direction.DOWN;
        if (sameX && sameY && from.getZ() > to.getZ()) return Direction.SOUTH;
        if (sameX && sameY && from.getZ() < to.getZ()) return Direction.NORTH;
        return Direction.UP;
    }
}
