package com.hbm.port.weapon.grenade;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code EntityGrenadeUniversal}, built on {@code EntityThrowableNT} semantics without the
 * 1.7.10 class hierarchy: 0.25 hitbox, {@code 1.0} heading force with zero inaccuracy, air drag
 * 0.99, water drag 0.8, gravity 0.03, {@code fullBlockCollisions}, no ground despawn, and the
 * original per-shell bounce factors. Impacts are found with the same radial clip the original used;
 * entity hits use the original {@code 0.3} hitbox inflation and the 5 tick self-hit delay.
 *
 * <p>No renderer is registered: the entity is invisible. Just like the original data watcher, the
 * grenade item stack is synced to the client and holds all assembly NBT.</p>
 */
public class EntityGrenadeUniversal extends Entity {
    public static final int TRAIL_TRIPLET = 1;
    /** {@code EntityThrowableNT.getGravityVelocity()}. */
    public static final double GRAVITY = 0.03D;
    /** {@code EntityThrowableNT.getAirDrag()}. */
    public static final double AIR_DRAG = 0.99D;
    /** {@code EntityThrowableNT.getWaterDrag()}. */
    public static final double WATER_DRAG = 0.8D;
    /** {@code EntityThrowableNT.selfDamageDelay()}. */
    public static final int SELF_HIT_DELAY = 5;

    private static final EntityDataAccessor<ItemStack> DATA_GRENADE =
            SynchedEntityData.defineId(EntityGrenadeUniversal.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> DATA_BOUNCES =
            SynchedEntityData.defineId(EntityGrenadeUniversal.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TRAIL =
            SynchedEntityData.defineId(EntityGrenadeUniversal.class, EntityDataSerializers.INT);

    @Nullable private LivingEntity thrower;
    @Nullable private UUID throwerUUID;
    private boolean inGround;
    @Nullable private BlockPos stuckPos;
    @Nullable private BlockState stuckState;
    public int ticksInAir;
    public int ticksInGround;

    public EntityGrenadeUniversal(EntityType<? extends EntityGrenadeUniversal> type, Level level) {
        super(type, level);
    }

    public EntityGrenadeUniversal(Level level, ItemStack grenade) {
        this(GrenadeRegistration.GRENADE_ENTITY.get(), level);
        this.setGrenadeItem(grenade);
    }

    public EntityGrenadeUniversal(Level level, LivingEntity thrower, ItemStack grenade) {
        this(level, grenade);
        this.setThrower(thrower);
        Vec3 offset = new Vec3(0.25D, -0.25D, 0D)
                .yRot((float) Math.toRadians(180F - thrower.getYRot()));
        this.setPos(thrower.getX() + offset.x,
                thrower.getY() + thrower.getEyeHeight() + offset.y,
                thrower.getZ() + offset.z);
        GrenadeShell shell = this.getShell();
        Vec3 look = thrower.getViewVector(1F).normalize();
        this.setThrowableHeading(look, (float) shell.yeetForce(), 0F);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_GRENADE, ItemStack.EMPTY);
        this.entityData.define(DATA_BOUNCES, 0);
        this.entityData.define(DATA_TRAIL, 0);
    }

    public EntityGrenadeUniversal setTrail(int trail) {
        this.entityData.set(DATA_TRAIL, trail);
        return this;
    }

    public ItemStack getGrenadeItem() { return this.entityData.get(DATA_GRENADE); }
    public int getBounces() { return this.entityData.get(DATA_BOUNCES); }
    public int getTrail() { return this.entityData.get(DATA_TRAIL); }

    public void setGrenadeItem(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        this.entityData.set(DATA_GRENADE, copy);
    }

    public GrenadeShell getShell() { return ItemGrenadeUniversal.getShell(getGrenadeItem()); }
    public GrenadeFilling getFilling() { return ItemGrenadeUniversal.getFilling(getGrenadeItem()); }
    public GrenadeFuze getFuze() { return ItemGrenadeUniversal.getFuze(getGrenadeItem()); }
    @Nullable public GrenadeExtra getExtra() { return ItemGrenadeUniversal.getExtra(getGrenadeItem()); }

    /** Public view of {@code Entity.random}, used by the filling lambdas. */
    public net.minecraft.util.RandomSource random() { return this.random; }

    public void setThrower(@Nullable LivingEntity thrower) {
        this.thrower = thrower;
        this.throwerUUID = thrower == null ? null : thrower.getUUID();
    }

    @Nullable
    public LivingEntity getThrower() {
        if (this.thrower == null && this.throwerUUID != null && this.level() instanceof ServerLevel server) {
            Entity entity = server.getEntity(this.throwerUUID);
            if (entity instanceof LivingEntity living) this.thrower = living;
        }
        return this.thrower;
    }

    /** {@code EntityThrowableNT.setThrowableHeading} with the grenade's original zero inaccuracy. */
    public void setThrowableHeading(Vec3 direction, float velocity, float inaccuracy) {
        Vec3 motion = direction.normalize();
        motion = motion.add(this.random.nextGaussian() * 0.0075D * inaccuracy,
                this.random.nextGaussian() * 0.0075D * inaccuracy,
                this.random.nextGaussian() * 0.0075D * inaccuracy).scale(velocity);
        this.setDeltaMovement(motion);
        this.setYRot((float) (Math.atan2(motion.x, motion.z) * 180D / Math.PI));
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setXRot((float) (Math.atan2(motion.y, horizontal) * 180D / Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    public void tick() {
        super.tick();

        if (this.level().isClientSide) {
            if (this.getTrail() == TRAIL_TRIPLET && this.tickCount % 2 == 0) {
                this.level().addParticle(ParticleTypes.FLAME, this.getX(), this.getY(), this.getZ(),
                        0D, 0D, 0D);
            }
            return;
        }

        if (this.inGround) {
            if (this.stuckPos != null && this.stuckState != null
                    && this.level().getBlockState(this.stuckPos).getBlock() == this.stuckState.getBlock()) {
                this.ticksInGround++;
                this.tickFuses();
                return;
            }
            this.inGround = false;
            this.setDeltaMovement(this.getDeltaMovement().scale(this.random.nextFloat() * 0.2F));
            this.ticksInGround = 0;
            this.ticksInAir = 0;
        }

        this.ticksInAir++;
        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);
        BlockHitResult blockHit = this.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() == HitResult.Type.MISS) blockHit = null;
        Vec3 entityTo = blockHit == null ? to : blockHit.getLocation();

        HitResult hit = blockHit;
        Entity nearest = null;
        Vec3 nearestHit = null;
        double nearestDistance = 0D;
        AABB scan = this.getBoundingBox().expandTowards(motion).inflate(1D);
        List<Entity> entities = this.level().getEntities(this, scan);
        for (Entity entity : entities) {
            if (!entity.isAlive() || !entity.isPickable()) continue;
            if (entity == this.getThrower() && this.ticksInAir < SELF_HIT_DELAY) continue;
            Optional<Vec3> intercept = entity.getBoundingBox().inflate(0.3D).clip(from, entityTo);
            if (intercept.isEmpty()) continue;
            double distance = from.distanceToSqr(intercept.get());
            if (nearest == null || distance < nearestDistance) {
                nearest = entity;
                nearestHit = intercept.get();
                nearestDistance = distance;
            }
        }
        if (nearest != null) hit = new EntityHitResult(nearest, nearestHit);

        if (hit != null) this.onImpact(hit);

        Vec3 current = this.getDeltaMovement();
        double horizontal = Math.sqrt(current.x * current.x + current.z * current.z);
        this.setYRot((float) (Math.atan2(current.x, current.z) * 180D / Math.PI));
        this.setXRot((float) (Math.atan2(current.y, horizontal) * 180D / Math.PI));

        this.move(MoverType.SELF, this.getDeltaMovement());

        float drag = (float) AIR_DRAG;        if (this.isInWater()) {
            for (int i = 0; i < 4; i++) {
                this.level().addParticle(ParticleTypes.BUBBLE,
                        this.getX() - this.getDeltaMovement().x * 0.25D,
                        this.getY() - this.getDeltaMovement().y * 0.25D,
                        this.getZ() - this.getDeltaMovement().z * 0.25D,
                        this.getDeltaMovement().x, this.getDeltaMovement().y, this.getDeltaMovement().z);
            }
            drag = (float) WATER_DRAG;
        }
        this.setDeltaMovement(this.getDeltaMovement().scale(drag).add(0D, -GRAVITY, 0D));

        this.tickFuses();
    }

    private void tickFuses() {
        GrenadeFuze fuze = this.getFuze();
        GrenadeExtra extra = this.getExtra();
        if (fuze.updateTick != null) fuze.updateTick.accept(this);
        if (extra != null && extra.updateTick != null) extra.updateTick.accept(this);
    }

    /** The original {@code onImpact(MovingObjectPosition)}. */
    protected void onImpact(HitResult hit) {
        GrenadeFuze fuze = this.getFuze();
        GrenadeExtra extra = this.getExtra();
        if (fuze.onImpact != null) fuze.onImpact.accept(this, hit);
        if (extra != null && extra.onImpact != null) extra.onImpact.accept(this, hit);
        if (this.isRemoved()) return;

        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockHitResult blockHit = (BlockHitResult) hit;
            Direction direction = blockHit.getDirection();
            this.setPos(hit.getLocation().add(direction.getStepX() * 0.05D,
                    direction.getStepY() * 0.05D, direction.getStepZ() * 0.05D));
            GrenadeShell shell = this.getShell();
            Vec3 motion = this.getDeltaMovement();
            if (motion.length() > 0.2D) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 1F, 1F);
            }
            double x = direction.getStepX() != 0 ? -shell.bounce() : 0.8D;
            double y = direction.getStepY() != 0 ? -shell.bounce() : 0.8D;
            double z = direction.getStepZ() != 0 ? -shell.bounce() : 0.8D;
            this.setDeltaMovement(motion.x * x, motion.y * y, motion.z * z);
            this.entityData.set(DATA_BOUNCES, this.getBounces() + 1);
        }
    }

    /** {@code EntityThrowableNT.getStuck}: glue the grenade to a block face. */
    public void stickTo(HitResult hit) {
        if (!(hit instanceof BlockHitResult blockHit)) return;
        this.stuckPos = blockHit.getBlockPos();
        this.stuckState = this.level().getBlockState(this.stuckPos);
        this.inGround = true;
        this.setDeltaMovement(Vec3.ZERO);
    }

    public boolean isStuck() { return this.inGround; }

    @Nullable
    public BlockPos getStuckPos() { return this.stuckPos; }

    public void explode() {
        if (this.isRemoved()) return;
        this.discard();
        GrenadeFilling filling = this.getFilling();
        if (filling.explode != null) filling.explode.accept(this);
        GrenadeExtra extra = this.getExtra();
        if (extra != null && extra.onExplode != null) extra.onExplode.accept(this);
    }

    /** {@code EntityGrenadeUniversal.getTimer()}. */
    public int getTimer() { return this.ticksInAir + this.ticksInGround; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.put("grenade", this.getGrenadeItem().save(new CompoundTag()));
        tag.putInt("bounces", this.getBounces());
        tag.putInt("trail", this.getTrail());
        tag.putBoolean("inGround", this.inGround);
        tag.putInt("ticksInAir", this.ticksInAir);
        tag.putInt("ticksInGround", this.ticksInGround);
        if (this.stuckPos != null) tag.putLong("stuckPos", this.stuckPos.asLong());
        if (this.throwerUUID != null) tag.putUUID("thrower", this.throwerUUID);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("grenade")) this.setGrenadeItem(ItemStack.of(tag.getCompound("grenade")));
        this.entityData.set(DATA_BOUNCES, tag.getInt("bounces"));
        this.entityData.set(DATA_TRAIL, tag.getInt("trail"));
        this.inGround = tag.getBoolean("inGround");
        this.ticksInAir = tag.getInt("ticksInAir");
        this.ticksInGround = tag.getInt("ticksInGround");
        if (tag.contains("stuckPos")) {
            this.stuckPos = BlockPos.of(tag.getLong("stuckPos"));
            this.stuckState = this.level().getBlockState(this.stuckPos);
        }
        if (tag.hasUUID("thrower")) this.throwerUUID = tag.getUUID("thrower");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    /** Used by the original dispenser path; kept for parity even though no dispenser is registered. */
    public static EntityGrenadeUniversal dispensed(Level level, ItemStack stack, Direction direction,
            double x, double y, double z) {
        EntityGrenadeUniversal grenade = new EntityGrenadeUniversal(level, stack);
        grenade.setPos(x + direction.getStepX() * 0.75D, y + direction.getStepY() * 0.75D,
                z + direction.getStepZ() * 0.75D);
        double force = grenade.getShell().yeetForce();
        grenade.setDeltaMovement(direction.getStepX() * force, direction.getStepY() * force,
                direction.getStepZ() * force);
        return grenade;
    }
}
