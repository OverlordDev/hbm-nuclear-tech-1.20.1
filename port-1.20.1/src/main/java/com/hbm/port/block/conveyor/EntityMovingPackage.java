package com.hbm.port.block.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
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
 * Port of {@code com.hbm.entity.item.EntityMovingPackage} (entity id {@code entity_c_package},
 * 0.5 cube); the shared belt-following update loop lives in {@link EntityMovingConveyorObject}.
 *
 * <p>Kept from the original: the contents are a plain {@code ItemStack[]} copied on the way in
 * ({@code ItemStackUtil.carefulCopyArray}), so a package can carry anything a stack can carry,
 * fluid-container items included with their fluid NBT untouched - there is no fluid-specific
 * package type in 1.7.10. Persistence is the original {@code contents} list (one compound per
 * non-empty slot, keyed by its {@code slot} byte) plus the {@code count} array length. Leaving
 * the belt, a hit, or a right-click spills every contained stack as its own dropped item; the
 * drop-off keeps the original twice-the-motion launch with {@code motionY = 0.1} but, unlike the
 * moving item, no lifespan override.</p>
 *
 * <p>1.20.1 has no null stacks: empty slots and a null contents array become
 * {@link ItemStack#EMPTY} entries, which the spill loops skip instead of surrounding a null.</p>
 */
public class EntityMovingPackage extends EntityMovingConveyorObject implements IConveyorPackage {
    private ItemStack[] contents = new ItemStack[0];

    public EntityMovingPackage(EntityType<? extends EntityMovingPackage> type, Level level) {
        super(type, level);
    }

    public EntityMovingPackage(Level level) {
        this(ConveyorRegistration.MOVING_PACKAGE.get(), level);
    }

    /** {@code ItemStackUtil.carefulCopyArray}: the entity owns copies, nulls become empty stacks. */
    public void setItemStacks(ItemStack[] stacks) {
        if (stacks == null) {
            this.contents = new ItemStack[0];
            return;
        }
        ItemStack[] copy = new ItemStack[stacks.length];
        for (int i = 0; i < stacks.length; i++) {
            copy[i] = stacks[i] == null ? ItemStack.EMPTY : stacks[i].copy();
        }
        this.contents = copy;
    }

    @Override
    public ItemStack[] getItemStacks() {
        return this.contents;
    }

    @Override
    public void enterBlock(IEnterableBlock enterable, BlockPos pos, Direction dir) {
        if (this.isRemoved()) return;

        if (enterable.canPackageEnter(this.level(), pos, dir, this)) {
            enterable.onPackageEnter(this.level(), pos, dir, this);
            this.discard();
        }
    }

    /**
     * {@code EntityMovingPackage.onLeaveConveyor}: every contained stack is dropped at twice the
     * current motion with the original {@code 0.1} upward nudge and the default item lifespan.
     *
     * @return true if the update loop should end
     */
    @Override
    public boolean onLeaveConveyor() {
        if (this.isRemoved()) return true;

        Vec3 motion = this.getDeltaMovement();
        this.discard();

        for (ItemStack stack : this.contents) {
            if (stack.isEmpty()) continue;
            ItemEntity item = new ItemEntity(this.level(), this.getX() + motion.x * 2.0D,
                    this.getY() + motion.y * 2.0D, this.getZ() + motion.z * 2.0D, stack.copy());
            item.setDeltaMovement(motion.x * 2.0D, 0.1D, motion.z * 2.0D);
            item.hurtMarked = true;
            this.level().addFreshEntity(item);
        }

        return true;
    }

    /** {@code EntityMovingPackage.interactFirst}: every stack goes to the player, overflow drops beside the belt. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (this.level().isClientSide || this.isRemoved()) return InteractionResult.PASS;

        for (ItemStack stack : this.contents) {
            if (stack.isEmpty()) continue;
            if (!player.getInventory().add(stack.copy())) {
                this.level().addFreshEntity(new ItemEntity(this.level(), this.getX(),
                        this.getY() + 0.125D, this.getZ(), stack.copy()));
            }
        }
        this.discard();
        return InteractionResult.CONSUME;
    }

    /** {@code EntityMovingPackage.hitByEntity}: a hit spills every contained stack beside the belt. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isRemoved()) {
            this.discard();
            for (ItemStack stack : this.contents) {
                if (stack.isEmpty()) continue;
                this.level().addFreshEntity(new ItemEntity(this.level(), this.getX(),
                        this.getY() + 0.125D, this.getZ(), stack.copy()));
            }
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        int count = Math.max(0, tag.getInt("count"));
        this.contents = new ItemStack[count];
        for (int i = 0; i < count; i++) this.contents[i] = ItemStack.EMPTY;

        ListTag list = tag.getList("contents", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot") & 255;
            if (slot >= 0 && slot < this.contents.length) {
                this.contents[slot] = ItemStack.of(entry);
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ListTag list = new ListTag();
        for (int i = 0; i < this.contents.length; i++) {
            if (this.contents[i].isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) i);
            this.contents[i].save(entry);
            list.add(entry);
        }
        tag.put("contents", list);
        tag.putInt("count", this.contents.length);
    }
}
