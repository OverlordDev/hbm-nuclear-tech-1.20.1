package com.hbm.port.entity.mob;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Port of {@code com.hbm.entity.mob.EntityCreeperPhosgene}.
 *
 * <p>Original values kept: fuse 20 ({@code //ehehehehehe}), the flat 4 damage subtraction for
 * non-absolute, non-unblockable damage (hits below 4 are refused), overworld-only natural
 * spawns, the 2.0 explosion at mid-height with no fire, and the phosgene mist
 * {@code setArea(10, 5)} {@code setDuration(150)} at the creeper position. Health and speed stay
 * at the vanilla creeper values because the original sets neither. Drops stay at the vanilla
 * creeper gunpowder, which the original does not override.</p>
 *
 * <p>Substitutions: absolute/unblockable become the {@code BYPASSES_ARMOR} /
 * {@code BYPASSES_INVULNERABILITY} damage tags, the closest 1.20.1 equivalents; the dimension
 * spawn rule is enforced both here and in the spawn placement predicate.</p>
 */
public class EntityCreeperPhosgene extends MobCreeperBase {
    /** {@code amount -= 4F} flat reduction. */
    public static final float FLAT_REDUCTION = 4F;

    public EntityCreeperPhosgene(EntityType<? extends EntityCreeperPhosgene> type, Level level) {
        super(type, level);
        this.fuseTicks = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount -= FLAT_REDUCTION;
        }
        if (amount < 0) return false;
        return super.hurt(source, amount);
    }

    @Override
    protected void explodeVariant() {
        Level level = this.level();
        level.explode(this, getX(), getY() + getBbHeight() / 2, getZ(), 2.0F, false,
                Level.ExplosionInteraction.MOB);
        gameEvent(GameEvent.EXPLODE, this);
        if (level instanceof ServerLevel server) {
            EntityPhosgeneMist mist = MobRegistration.PHOSGENE_MIST.get().create(server);
            mist.setArea(10F, 5F);
            mist.setDuration(150);
            mist.moveTo(getX(), getY(), getZ(), getYRot(), getXRot());
            server.addFreshEntity(mist);
        }
    }
}
