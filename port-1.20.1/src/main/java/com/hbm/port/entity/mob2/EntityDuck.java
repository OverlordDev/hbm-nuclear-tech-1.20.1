package com.hbm.port.entity.mob2;

import com.hbm.port.sound.HbmSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.entity.mob.EntityDuck}: a chicken with the {@code entity.ducc} sound for
 * living, hurt and death, duck children, and the death message broadcast to the whole server.
 * The zero-dose digamma special case lives in the port's digamma hook ({@code Digamma}).
 */
public class EntityDuck extends Chicken {
    public EntityDuck(EntityType<? extends EntityDuck> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Chicken.createAttributes();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return HbmSounds.get("entity.ducc");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return HbmSounds.get("entity.ducc");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return HbmSounds.get("entity.ducc");
    }

    @Override
    public EntityDuck getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return new EntityDuck(Mob2Registration.DUCK.get(), level);
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel server) {
            server.getServer().getPlayerList().broadcastSystemMessage(
                    this.getCombatTracker().getDeathMessage(), false);
        }
        super.die(source);
    }
}
