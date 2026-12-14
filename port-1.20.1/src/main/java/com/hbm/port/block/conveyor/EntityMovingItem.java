package com.hbm.port.block.conveyor;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.item.EntityMovingItem} and its abstract base
 * {@code EntityMovingConveyorObject}.
 *
 * <p>The belt does not move dropped items itself: it converts them into this entity, which follows
 * the belt line at exactly {@code 0.0625} blocks per tick (the classic speed; express belts
 * multiply that inside their own {@code getTravelLocation}). Every piece of the original update
 * loop is here: the five tick wait before the first move, the 25 item / 400 tick cram cleanup, the
 * support check, the per tick travel target, the {@code enterBlock} hand-off to
 * {@link IEnterableBlock}s (including the block-below fallback), the drop-off item and the NBT
 * {@code Item} tag.</p>
 *
 * <p>1.20.1 differences that do not alter the movement contract: the client side no longer
 * interpolates by hand (the entity renderer does it from the old position), {@code MoverType.SELF}
 * with {@code noPhysics} replaces {@code moveEntity}, and {@code EntityDataSerializers.ITEM_STACK}
 * replaces the 1.7.10 data watcher slot 10.</p>
 */
public class EntityMovingItem extends Entity implements IConveyorItem {
    private static final EntityDataAccessor<ItemStack> DATA_ITEM =
            SynchedEntityData.defineId(EntityMovingItem.class, EntityDataSerializers.ITEM_STACK);

    /** {@code ServerConfig.CONVEYOR_CRAM_MAX}: the default of the unported config wrapper. */
    public static final int CRAM_MAX = 25;
    /** {@code ServerConfig.CONVEYOR_CRAM_EXPLODE}: the default of the unported config wrapper. */
    public static final boolean CRAM_EXPLODE = true;
    /** {@code EntityMovingConveyorObject.getMoveSpeed()}. */
    public static final double MOVE_SPEED = 0.0625D;

    private int conveyorTicks;

    public EntityMovingItem(EntityType<? extends EntityMovingItem> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
    }

    public EntityMovingItem(Level level) {
        this(ConveyorRegistration.MOVING_ITEM.get(), level);
    }

    public void setItemStack(ItemStack stack) {
        this.entityData.set(DATA_ITEM, stack, true);
    }

    @Override
    public ItemStack getItemStack() {
        return this.entityData.get(DATA_ITEM);
    }

    /** The original {@code ticksExisted} counter, incremented in the overridden update. */
    public int conveyorTicks() {
        return this.conveyorTicks;
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ITEM, ItemStack.EMPTY);
    }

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
     * {@code EntityMovingConveyorObject.onUpdate}'s cram cleanup. The original played a tiny
     * cosmetic explosion and, after 400 ticks, destroyed the belt; no damage was ever dealt because
     * its {@code ExplosionVNT} had no entity or block processor. The sound and the particle packet
     * pipeline are not part of this slice, so only the entity removal and the belt destruction are
     * kept.
     *
     * @return true if the update loop should end
     */
    private boolean cramCheck() {
        List<EntityMovingItem> objs = this.level().getEntitiesOfClass(EntityMovingItem.class,
                this.getBoundingBox().inflate(0.125D, 0.125D, 0.125D));
        if (objs.size() < CRAM_MAX) return false;

        for (EntityMovingItem obj : objs) obj.discard();

        BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
        if (CRAM_EXPLODE && this.conveyorTicks > 400
                && this.level().getBlockState(pos).getBlock() instanceof IConveyorBelt) {
            this.level().destroyBlock(pos, false);
        }
        return true;
    }

    public double getMoveSpeed() {
        return MOVE_SPEED;
    }

    public void enterBlock(IEnterableBlock enterable, BlockPos pos, Direction dir) {
        if (this.isRemoved()) return;

        if (enterable.canItemEnter(this.level(), pos, dir, this)) {
            enterable.onItemEnter(this.level(), pos, dir, this);
            this.discard();
        }
    }

    public void enterBlockFalling(IEnterableBlock enterable, BlockPos pos) {
        this.enterBlock(enterable, pos.below(), Direction.UP);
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

    /**
     * {@code EntityMovingItem.onLeaveConveyor}: the item is dropped at twice the current motion,
     * with the original lifespan and the {@code 0.1} upward nudge.
     *
     * @return true if the update loop should end
     */
    public boolean onLeaveConveyor() {
        if (this.isRemoved()) return true;

        Vec3 motion = this.getDeltaMovement();
        ItemStack stack = this.getItemStack();
        this.discard();

        ItemEntity item = new ItemEntity(this.level(), this.getX() + motion.x * 2.0D,
                this.getY() + motion.y * 2.0D, this.getZ() + motion.z * 2.0D, stack);
        item.lifespan = 60 * 20;
        item.setDeltaMovement(motion.x * 2.0D, 0.1D, motion.z * 2.0D);
        item.hurtMarked = true;
        this.level().addFreshEntity(item);

        return true;
    }

    /** {@code EntityMovingItem.interactFirst}: the item goes into the player's inventory. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.level().isClientSide || this.isRemoved()) return InteractionResult.PASS;

        if (player.getInventory().add(this.getItemStack().copy())) {
            player.containerMenu.broadcastChanges();
            this.discard();
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    /** {@code EntityMovingItem.hitByEntity}: any hit knocks the item off the belt as a drop. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isRemoved()) {
            this.discard();
            this.level().addFreshEntity(new ItemEntity(this.level(), this.getX(), this.getY(),
                    this.getZ(), this.getItemStack()));
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.setItemStack(ItemStack.of(tag.getCompound("Item")));

        if (this.getItemStack().isEmpty()) {
            this.discard();
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("Item", this.getItemStack().save(new CompoundTag()));
    }
}
