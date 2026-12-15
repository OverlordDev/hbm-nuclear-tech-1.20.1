package com.hbm.port.entity.mob;

import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.machine.turret.Turret2Impacts;
import com.hbm.port.weapon.EnumAmmo;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Port of {@code com.hbm.entity.mob.EntityCreeperNuclear}.
 *
 * <p>Original values kept: fuse 75, 50 health, 0.3 movement speed, radiation and mud-poisoning
 * damage heal it (and dead creepers take no further damage), every living entity within 5 blocks
 * is contaminated at 0.25 RAD/tick in CREATIVE mode, it regenerates 1 HP every 10 ticks while
 * hurt, the powered explosion is {@code EntityNukeExplosionMK5.statFac(50)} under mob griefing
 * (otherwise {@code ExplosionNukeGeneric.dealDamage(..., 100)}), the unpowered one is
 * {@code ExplosionNukeSmall} PARAMS_MEDIUM under griefing and PARAMS_SAFE without, a one in
 * three {@code coin_creeper} drop, and the skeleton / ownerless-arrow kill bonus of one
 * {@code ammo_standard} NUKE_STANDARD round.</p>
 *
 * <p>Substitutions: the achievement award has no ported advancement and is dropped; the
 * {@code getDropItem} TNT override is dead code in the original (the overridden creeper
 * {@code dropFewItems} drops gunpowder), so this port drops 1 + rand(3) gunpowder like the
 * super call; PARAMS_SAFE has no ported helper, so the non-griefing branch only deals the
 * 45-radius entity damage through {@code NukeEffects} (see {@code Turret2Impacts}); the muke
 * particle packet is replaced by the {@code weapon.mukeExplosion} sound at volume 15.</p>
 */
public class EntityCreeperNuclear extends MobCreeperBase {
    private static final ResourceKey<DamageType> RADIATION = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("hbm", "radiation"));
    private static final ResourceKey<DamageType> MUD_POISONING = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("hbm", "mud_poisoning"));

    public EntityCreeperNuclear(EntityType<? extends EntityCreeperNuclear> type, Level level) {
        super(type, level);
        this.fuseTicks = 75;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes()
                .add(Attributes.MAX_HEALTH, 50.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isRemoved() || getHealth() <= 0) return false;
        if (source.is(RADIATION) || source.is(MUD_POISONING)) {
            if (isAlive()) heal(amount);
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            for (LivingEntity living : this.level().getEntitiesOfClass(LivingEntity.class,
                    getBoundingBox().inflate(5.0D))) {
                if (living != this) {
                    RadiationContamination.contaminate(living, ContaminationType.CREATIVE, 0.25F);
                }
            }
            if (isAlive() && getHealth() < getMaxHealth() && this.tickCount % 10 == 0) {
                heal(1.0F);
            }
        }
        super.tick();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(Items.GUNPOWDER, 1 + this.random.nextInt(3)));
        if (this.random.nextInt(3) == 0) {
            spawnAtLocation(new ItemStack(MissingItems2Registration.item("coin_creeper")));
        }
        Entity killer = source.getEntity();
        boolean skeletonKill = killer instanceof Skeleton;
        boolean ownerlessArrow = source.getDirectEntity() instanceof Arrow arrow && arrow.getOwner() == null;
        if (skeletonKill || ownerlessArrow) {
            spawnAtLocation(new ItemStack(EnumAmmo.NUKE_STANDARD.asItem()));
        }
    }

    @Override
    protected void explodeVariant() {
        Level level = this.level();
        boolean griefing = level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING).get();
        if (isPowered()) {
            HbmSounds.play(level, getX(), getY() + 0.5D, getZ(), "weapon.mukeExplosion", 15.0F, 1.0F);
            if (griefing) {
                level.addFreshEntity(NukeExplosion.statFac(level, 50, getX(), getY(), getZ()));
            } else {
                com.hbm.port.nuke.NukeEffects.dealDamage(level, getX(), getY() + 0.5D, getZ(), 100.0D);
            }
        } else if (griefing) {
            Turret2Impacts.miniNuke(level, getX(), getY() + 0.5D, getZ());
        } else {
            com.hbm.port.nuke.NukeEffects.dealDamage(level, getX(), getY() + 0.5D, getZ(), 45.0D);
        }
        gameEvent(GameEvent.EXPLODE, this);
    }
}
