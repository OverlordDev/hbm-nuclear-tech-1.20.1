package com.hbm.port.entity.fx;

import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Shared physics of {@code EntityCog} and {@code EntitySawblade} ({@code EntityThrowableInterp}):
 * 1 x 1 hitbox, 0.03 gravity, 0.99 air drag, block bounce-to-ground at low speed, 3F explosion
 * plus breaking blocks with resistance under 50 when bounced at speed, 1,000 rubble damage to
 * entities (with the wood-break sound on a kill) and right-click pickup.
 */
public abstract class StrayProjectileEntity extends Entity {
    private static final EntityDataAccessor<Integer> DATA_ORIENTATION =
            SynchedEntityData.defineId(StrayProjectileEntity.class, EntityDataSerializers.INT);

    protected boolean inGround;
    protected int ticksInGround;
    protected BlockPos stuckPos;
    protected BlockState stuckState;

    protected StrayProjectileEntity(EntityType<? extends StrayProjectileEntity> type, Level level) {
        super(type, level);
    }

    protected StrayProjectileEntity(EntityType<? extends StrayProjectileEntity> type, Level level,
            double x, double y, double z) {
        this(type, level);
        this.setPos(x, y, z);
    }

    public int getOrientation() { return this.entityData.get(DATA_ORIENTATION); }

    public StrayProjectileEntity setOrientation(int orientation) {
        this.entityData.set(DATA_ORIENTATION, orientation);
        return this;
    }

    protected void setMetaValue(int meta) { }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_ORIENTATION, 0);
    }

    /** Right-click pickup stack; empty means the original does not accept the click. */
    protected abstract ItemStack pickupStack();

    protected void tickBeforePhysics() { }

    protected double gravity() { return this.inGround ? 0D : 0.03D; }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        this.tickBeforePhysics();

        if (this.inGround) {
            if (this.stuckPos != null && this.level().getBlockState(this.stuckPos) == this.stuckState) {
                this.ticksInGround++;
                this.setDeltaMovement(0D, 0D, 0D);
                return;
            }
            this.inGround = false;
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x * this.random.nextFloat() * 0.2D,
                    motion.y * this.random.nextFloat() * 0.2D, motion.z * this.random.nextFloat() * 0.2D);
            this.ticksInGround = 0;
            return;
        }

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);

        Entity target = null;
        double nearest = 0D;
        List<Entity> entities = this.level().getEntities(this,
                this.getBoundingBox().expandTowards(motion).inflate(1D, 1D, 1D));
        for (Entity candidate : entities) {
            if (!candidate.isAlive() || !candidate.isPickable()) continue;
            var intercept = candidate.getBoundingBox().inflate(0.3D).clip(from, to);
            if (intercept.isPresent()) {
                double dist = from.distanceTo(intercept.get());
                if (dist < nearest || nearest == 0D) {
                    nearest = dist;
                    target = candidate;
                }
            }
        }

        if (target != null) {
            this.onEntityImpact(target);
        } else {
            BlockHitResult blockHit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this));
            if (blockHit.getType() == HitResult.Type.BLOCK) {
                if (this.tickCount > 1) this.onBlockImpact(blockHit);
            }
        }

        motion = this.getDeltaMovement();
        if (!this.inGround) {
            this.setPos(from.x + motion.x, from.y + motion.y, from.z + motion.z);
            this.setDeltaMovement(motion.x * 0.99D, motion.y * 0.99D - this.gravity(), motion.z * 0.99D);
        } else {
            this.setDeltaMovement(0D, 0D, 0D);
        }
    }

    private void onEntityImpact(Entity e) {
        e.hurt(FxDamage.rubble(this.level()), 1000F);
        if (!e.isAlive() && e instanceof LivingEntity) {
            float pitch = 0.95F + this.level().random.nextFloat() * 0.2F;
            HbmSounds.note("mob.zombie.woodbreak", e.getX(), e.getY(), e.getZ(), 2F, pitch);
            this.level().playSound(null, e.getX(), e.getY(), e.getZ(),
                    net.minecraft.sounds.SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, net.minecraft.sounds.SoundSource.HOSTILE,
                    2F, pitch);
        }
    }

    private void onBlockImpact(BlockHitResult hit) {
        int orientation = this.getOrientation();
        if (orientation < 6) {
            Vec3 motion = this.getDeltaMovement();
            if (motion.length() < 0.75D) {
                this.setOrientation(orientation + 6);
                orientation += 6;
            } else {
                var side = hit.getDirection();
                this.setDeltaMovement(
                        motion.x * (1D - Math.abs(side.getStepX()) * 2D),
                        motion.y * (1D - Math.abs(side.getStepY()) * 2D),
                        motion.z * (1D - Math.abs(side.getStepZ()) * 2D));
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), 3F, false,
                        Level.ExplosionInteraction.NONE);
                BlockPos pos = hit.getBlockPos();
                BlockState state = this.level().getBlockState(pos);
                if (state.getExplosionResistance(this.level(), pos, null) < 50F) {
                    this.level().destroyBlock(pos, false);
                }
            }
        }
        if (orientation >= 6) {
            this.setDeltaMovement(0D, 0D, 0D);
            this.inGround = true;
            this.stuckPos = hit.getBlockPos().immutable();
            this.stuckState = this.level().getBlockState(this.stuckPos);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!this.level().isClientSide) {
            ItemStack stack = this.pickupStack();
            if (!stack.isEmpty() && player.getInventory().add(stack)) {
                this.discard();
                player.inventoryMenu.broadcastChanges();
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public boolean isPickable() { return true; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return true; }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("rot", this.getOrientation());
        tag.putInt("meta", this.readMeta());
        tag.putBoolean("inGround", this.inGround);
        if (this.stuckPos != null) tag.putLong("stuckPos", this.stuckPos.asLong());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.setOrientation(tag.getInt("rot"));
        this.setMetaValue(tag.getInt("meta"));
        this.inGround = tag.getBoolean("inGround");
        if (tag.contains("stuckPos")) {
            this.stuckPos = BlockPos.of(tag.getLong("stuckPos"));
            this.stuckState = this.level().getBlockState(this.stuckPos);
        }
    }

    protected int readMeta() { return 0; }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
