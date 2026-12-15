package com.hbm.port.block.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.item.EntityMovingItem}; the shared belt-following update loop
 * lives in {@link EntityMovingConveyorObject}.
 *
 * <p>Kept from the original: the {@code Item} NBT tag (an empty stack discards the entity on
 * load), the drop-off item with twice the current motion, {@code motionY = 0.1} and a 1200 tick
 * lifespan, the right-click pickup into the player inventory, and any hit knocking the item off
 * the belt as a drop. 1.20.1 replaces the 1.7.10 data watcher slot 10 with
 * {@code EntityDataSerializers.ITEM_STACK}.</p>
 */
public class EntityMovingItem extends EntityMovingConveyorObject implements IConveyorItem {
    private static final EntityDataAccessor<ItemStack> DATA_ITEM =
            SynchedEntityData.defineId(EntityMovingItem.class, EntityDataSerializers.ITEM_STACK);

    public EntityMovingItem(EntityType<? extends EntityMovingItem> type, Level level) {
        super(type, level);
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

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ITEM, ItemStack.EMPTY);
    }

    @Override
    public void enterBlock(IEnterableBlock enterable, BlockPos pos, Direction dir) {
        if (this.isRemoved()) return;

        if (enterable.canItemEnter(this.level(), pos, dir, this)) {
            enterable.onItemEnter(this.level(), pos, dir, this);
            this.discard();
        }
    }

    /**
     * {@code EntityMovingItem.onLeaveConveyor}: the item is dropped at twice the current motion,
     * with the original lifespan and the {@code 0.1} upward nudge.
     *
     * @return true if the update loop should end
     */
    @Override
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
