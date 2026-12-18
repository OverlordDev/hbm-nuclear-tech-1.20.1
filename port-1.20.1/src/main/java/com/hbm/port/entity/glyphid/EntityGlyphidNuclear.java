package com.hbm.port.entity.glyphid;

import com.hbm.port.explosion.BlockAllocatorStandard;
import com.hbm.port.explosion.BlockMutatorDebris;
import com.hbm.port.explosion.BlockProcessorStandard;
import com.hbm.port.explosion.CombatNetwork;
import com.hbm.port.explosion.EntityProcessorStandard;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.explosion.PlayerProcessorStandard;
import java.util.List;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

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
 * damage, and the {@code BlockMutatorDebris(volcanic_lava_block)} shell. An infected subtype skips the block
 * destruction and instead spawns {@code 15 + rand(6)} parasite maggots (the base {@code die}
 * branch is disabled by {@link #doesInfectedSpawnMaggots()}, as in the original). The muke
 * sound is played through the port's {@code hbm:weapon.mukeexplosion} sound event and the
 * {@code AuxParticlePacketNT("muke")} cloud goes out as a {@code CombatNetwork} aux packet,
 * range 250 from {@code y + 0.5}; its balefire roll is the original 1-in-100 only, because the
 * polaroid asset id behind the always-balefire branch has no port equivalent.</p>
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
                .add(Attributes.MOVEMENT_SPEED, GlyphidStats.getNuclear().movementSpeed())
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

    /** Original: the nuclear glyphid handles its infected maggots in the death blast instead. */
    @Override
    public boolean doesInfectedSpawnMaggots() {
        return false;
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
                CombatNetwork.sendAuxMuke(this.level(), getX(), getY(), getZ(),
                        this.random.nextInt(100) == 0);
            }
            discard();
        } else if (!this.level().isClientSide && this.deathTicks % 10 == 0) {
            this.level().playSound(null, getX(), getY(), getZ(), PING, SoundSource.PLAYERS, 5F, 1F);
        }
    }

    /** The original nuclear death blast, as an {@code ExplosionVNT} with its exact wiring. */
    public void explodeNuclear() {
        ExplosionVNT vnt = new ExplosionVNT(this.level(), getX(), getY(), getZ(), EXPLOSION_RADIUS, this);
        if (getSubtype() == TYPE_INFECTED) {
            spawnParasiteMaggots(15 + this.random.nextInt(6));
        } else {
            vnt.setBlockAllocator(new BlockAllocatorStandard(ALLOCATOR_RESOLUTION));
            // BlockMutatorDebris(volcanic_lava_block) with the registered block; magma is the fallback.
            net.minecraft.world.level.block.Block volcanic = net.minecraftforge.registries.ForgeRegistries.BLOCKS
                    .getValue(new net.minecraft.resources.ResourceLocation("hbm", "volcanic_lava_block"));
            var debris = volcanic != null && volcanic != Blocks.AIR
                    ? volcanic.defaultBlockState() : Blocks.MAGMA_BLOCK.defaultBlockState();
            vnt.setBlockProcessor(new BlockProcessorStandard()
                    .withBlockEffect(new BlockMutatorDebris(debris))
                    .setNoDrop());
        }
        // Infected: the original spawns maggots and leaves the block processors null (no block damage).
        vnt.setEntityProcessor(new EntityProcessorStandard());
        vnt.setPlayerProcessor(new PlayerProcessorStandard());
        vnt.explode();
    }
}
