package com.hbm.port.entity.mob2;

import com.hbm.port.radiation.IRadiationImmune;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityQuackos} ({@code entity_elder_one}, "Quackos The Elder
 * One"). 7.5 x 17.5 hitbox, megaquacc sounds, invulnerable, health always reset to max, cannot be
 * removed by {@code discard} on the server, rideable by a player at the original 0.1 lateral and
 * {@code height - 0.125} seat offset, wraps back to Y 256 with a gaussian +-30 offset below Y -30,
 * never leashes or dies, drops three {@code spawn_duck} on {@link #despawn()} and is radiation
 * immune. The original 150 {@code bf} particle packets are client-only and omitted.
 */
public class EntityQuackos extends EntityDuck implements IRadiationImmune {
    public EntityQuackos(EntityType<? extends EntityQuackos> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Chicken.createAttributes();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return HbmSounds.get("entity.megaquacc");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return HbmSounds.get("entity.megaquacc");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return HbmSounds.get("entity.megaquacc");
    }

    @Override
    public EntityQuackos getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return new EntityQuackos(Mob2Registration.QUACKOS.get(), level);
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public void setHealth(float health) {
        super.setHealth(this.getMaxHealth());
    }

    @Override
    public void remove(RemovalReason reason) {
        if (this.level().isClientSide() || reason == RemovalReason.UNLOADED_TO_CHUNK
                || reason == RemovalReason.UNLOADED_WITH_PLAYER || reason == RemovalReason.CHANGED_DIMENSION) {
            super.remove(reason);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        InteractionResult result = super.mobInteract(player, hand);
        if (result.consumesAction()) return result;
        if (!this.level().isClientSide()) {
            if (this.getFirstPassenger() == null || this.getFirstPassenger() == player) {
                player.startRiding(this);
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty();
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        float f = (float) Math.sin(this.yBodyRot * Math.PI / 180.0D);
        float f1 = (float) Math.cos(this.yBodyRot * Math.PI / 180.0D);
        float f2 = 0.1F;
        moveFunction.accept(passenger, this.getX() + f2 * f,
                this.getY() + this.getBbHeight() - 0.125D,
                this.getZ() - f2 * f1);
        if (passenger instanceof net.minecraft.world.entity.LivingEntity living) {
            living.yBodyRot = this.yBodyRot;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.getY() < -30.0D) {
            this.setPos(this.getX() + this.random.nextGaussian() * 30.0D, 256.0D,
                    this.getZ() + this.random.nextGaussian() * 30.0D);
        }
    }

    @Override
    public void die(DamageSource source) {
        // prank'd: Quackos has no death handling
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    /** {@code EntityQuackos.despawn}: drops three Golden Eggs and sets dead directly. */
    public void despawn() {
        if (!this.level().isClientSide()) {
            var item = Mob2Registration.SPAWN_DUCK.get();
            this.spawnAtLocation(new ItemStack(item, 3));
        }
        super.remove(RemovalReason.DISCARDED);
    }
}
