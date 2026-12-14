package com.hbm.port.entity.glyphid;

import com.hbm.port.block.bomb.BombExplosion;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.EntityGlyphidNuclear}, Big Man Johnson.
 *
 * <p>Values: hitbox 2.5 x 1.75, scale 2.0, fire immune, 100 health, speed 0.8, 50 attack damage,
 * {@code isArmorBroken = (amount * 0.12)^2}. While it has the build-hive task and no target it
 * gets speed IV for ten seconds, and the terraform task kills it immediately. It only
 * communicates with scouts, unlike the base class.</p>
 *
 * <p>The death sequence is the original one: the retreat is signalled once, at tick 90 every
 * nearby glyphid triggers health boost I (1 s) and fire resistance II (15 s) on the nuclear
 * itself (the original applies {@code addPotionEffect} to {@code this} inside the loop, which is
 * reproduced), and at tick 100 it explodes with radius 25. The explosion is
 * {@code ExplosionVNT} with {@code BlockAllocatorStandard(24)}, no drops, entity and player
 * damage; the {@code BlockMutatorDebris(volcanic_lava_block)} shell is approximated with magma
 * blocks because the volcanic lava block is not ported. An infected subtype skips the block
 * destruction and instead spawns 15-20 {@code EntityParasiteMaggot}s, which is not ported, so
 * only the entity damage remains for that branch. The muke sound is played through the port's
 * {@code hbm:weapon.mukeexplosion} sound event; the {@code AuxParticlePacketNT("muke")} cloud,
 * the balefire polaroid roll and the giblet packet are not ported.</p>
 */
public class EntityGlyphidNuclear extends EntityGlyphid {
    /** {@code ExplosionVNT(worldObj, posX, posY, posZ, 25)}. */
    public static final float EXPLOSION_RADIUS = 25F;
    /** {@code new BlockAllocatorStandard(24)}. */
    public static final int ALLOCATOR_RESOLUTION = 24;
    /** {@code deathTicks == 100}. */
    public static final int FUSE_TICKS = 100;
    /** {@code deathTicks == 90}. */
    public static final int BUFF_TICK = 90;
    /** Radius of the death-buff scan. */
    public static final int BUFF_RADIUS = 8;

    private static final SoundEvent MUKE = SoundEvent.createVariableRangeEvent(
            new ResourceLocation("hbm:weapon.mukeexplosion"));
    private static final SoundEvent PING = SoundEvent.createVariableRangeEvent(
            new ResourceLocation("hbm:weapon.fstbmb_ping"));

    public int deathTicks;
    private boolean retreatSignalled;

    public EntityGlyphidNuclear(EntityType<? extends EntityGlyphidNuclear> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GlyphidStats.getNuclear().health)
                .add(Attributes.MOVEMENT_SPEED, GlyphidStats.getNuclear().speed)
                .add(Attributes.ATTACK_DAMAGE, GlyphidStats.getNuclear().damage);
    }

    @Override
    public double getGlyphidScale() {
        return 2D;
    }

    @Override
    public GlyphidStats.StatBundle getStats() {
        return GlyphidStats.getNuclear();
    }

    @Override
    public boolean isArmorBroken(float amount) {
        return this.random.nextInt(100) <= Math.min(Math.pow(amount * 0.12, 2), 100);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount % 20 != 0) return;
        if (isAtDestination() && getCurrentTask() == TASK_FOLLOW) setCurrentTask(TASK_IDLE, null);
        if (getCurrentTask() == TASK_BUILD_HIVE && getTarget() == null) {
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 10 * 20, 3));
        }
        if (getCurrentTask() == TASK_TERRAFORM) setHealth(0);
    }

    /** Communicates only with glyphid scouts, unlike the super implementation. */
    @Override
    public void communicate(int task, GlyphidWaypoint waypoint) {
        int radius = waypoint != null ? waypoint.radius : 4;
        AABB box = new AABB(getX() - radius, getY() - radius, getZ() - radius,
                getX() + radius, getY() + radius, getZ() + radius);
        for (EntityGlyphidScout scout : this.level().getEntitiesOfClass(EntityGlyphidScout.class, box)) {
            if (scout.getCurrentTask() != task) scout.setCurrentTask(task, waypoint);
        }
    }

    /** {@code onDeathUpdate}: no vanilla death animation, removal only after the 100 tick fuse. */
    @Override
    protected void tickDeath() {
        ++this.deathTicks;

        if (!this.retreatSignalled) {
            // Effectively causes neighbouring EntityGlyphidScout to retreat.
            communicate(TASK_INITIATE_RETREAT, null);
            this.retreatSignalled = true;
        }

        if (this.deathTicks == BUFF_TICK) {
            AABB box = getBoundingBox().inflate(BUFF_RADIUS);
            List<Entity> bugs = this.level().getEntities(this, box, entity -> entity instanceof EntityGlyphid);
            for (Entity bug : bugs) {
                if (!(bug instanceof EntityGlyphid)) continue;
                // The original applies both effects to "this", not to the found bug.
                addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 20, 6));
                addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 15 * 20, 1));
            }
        }

        if (this.deathTicks == FUSE_TICKS) {
            if (!this.level().isClientSide) {
                explodeNuclear();
                this.level().playSound(null, getX(), getY(), getZ(), MUKE, SoundSource.BLOCKS, 15F, 1F);
            }
            discard();
        } else if (!this.level().isClientSide && this.deathTicks % 10 == 0) {
            this.level().playSound(null, getX(), getY(), getZ(), PING, SoundSource.PLAYERS, 5F, 1F);
        }
    }

    /** {@code ExplosionVNT.explode()} with the glyphid nuclear processors. */
    protected void explodeNuclear() {
        float size = EXPLOSION_RADIUS;

        if (getSubtype() == TYPE_INFECTED) {
            // The original spawns its maggots here and leaves the block processors null.
            hurtEntities(size);
            return;
        }

        Set<BlockPos> affected = BombExplosion.allocate(this.level(), getX(), getY(), getZ(), size,
                ALLOCATOR_RESOLUTION, BombExplosion.Allocator.STANDARD);
        hurtEntities(size);

        for (BlockPos pos : affected) {
            BlockState state = this.level().getBlockState(pos);
            if (state.isAir()) continue;
            this.level().removeBlock(pos, false);
        }

        // BlockMutatorDebris(volcanic_lava_block): the crater rim is replaced with magma.
        for (BlockPos pos : affected) {
            for (Direction direction : Direction.values()) {
                BlockPos neighbour = pos.relative(direction);
                BlockState state = this.level().getBlockState(neighbour);
                if (state.isRedstoneConductor(this.level(), neighbour)
                        && !state.is(Blocks.MAGMA_BLOCK)) {
                    this.level().setBlock(pos, Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
                    break;
                }
            }
        }
    }

    /**
     * {@code EntityProcessorStandard.process} plus the player knockback map: the vanilla explosion
     * damage formula over a {@code size * 2 + 1} box, with the port's line-of-sight density
     * approximation.
     */
    protected void hurtEntities(float size) {
        double extent = size * 2D;
        double boxSize = extent + 1D;
        AABB box = new AABB(getX() - boxSize, getY() - boxSize, getZ() - boxSize,
                getX() + boxSize, getY() + boxSize, getZ() + boxSize);

        for (Entity entity : this.level().getEntities(this, box, Entity::isAlive)) {
            double distanceScaled = entity.position().distanceTo(position()) / extent;
            if (distanceScaled > 1D) continue;

            Vec3 delta = new Vec3(entity.getX() - getX(),
                    entity.getY() + entity.getEyeHeight() - getY(), entity.getZ() - getZ());
            double distance = delta.length();
            if (distance == 0D) continue;

            Vec3 direction = delta.scale(1D / distance);
            double density = blockDensity(entity.getBoundingBox());
            double knockback = (1D - distanceScaled) * density;
            float dealt = (float) ((int) ((knockback * knockback + knockback) / 2D * 8D * extent + 1D));
            entity.hurt(this.level().damageSources().explosion(this, this), dealt);
            entity.push(direction.x * knockback, direction.y * knockback, direction.z * knockback);
            entity.hurtMarked = true;
        }
    }

    /** {@code World.getBlockDensity}: centre plus the six axis nodes, LOS only. */
    private double blockDensity(AABB box) {
        Vec3 to = new Vec3((box.minX + box.maxX) / 2D, (box.minY + box.maxY) / 2D,
                (box.minZ + box.maxZ) / 2D);
        Vec3 from = position();
        if (!blocked(from, to)) return 1D;
        Vec3[] nodes = {
                from.add(0D, -2D, 0D), from.add(0D, 2D, 0D),
                from.add(0D, 0D, -2D), from.add(0D, 0D, 2D),
                from.add(-2D, 0D, 0D), from.add(2D, 0D, 0D)};
        for (Vec3 node : nodes) if (!blocked(node, to)) return 1D;
        return 0D;
    }

    private boolean blocked(Vec3 from, Vec3 to) {
        BlockHitResult hit = this.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        return hit.getType() != HitResult.Type.MISS;
    }
}
