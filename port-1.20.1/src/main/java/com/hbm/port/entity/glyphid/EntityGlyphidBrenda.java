package com.hbm.port.entity.glyphid;

import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.EntityGlyphidBrenda}, tier 4.
 *
 * <p>Values: hitbox 2.5 x 1.75, scale 2.0, fire immune, 250 health, speed 1.2, 50 attack damage,
 * {@code isArmorBroken = (amount * 0.12)^2}. On death it leaves the 14 x 6, 80 tick pheromone mist
 * and spawns twelve plain grunts at its position, each pushed by a gaussian offset. It drops one
 * glyphid gland with the original 1-in-3 chance; the gland item belongs to the disperser stage and
 * is looked up at runtime like the behemoth drop, and the 1.7.10 pheromone fluid subtype has no
 * 1.20.1 equivalent.</p>
 */
public class EntityGlyphidBrenda extends EntityGlyphid {
    public static final int GRUNT_COUNT = 12;
    public static final float MIST_WIDTH = 14F;
    public static final float MIST_HEIGHT = 6F;
    public static final int MIST_DURATION = 80;

    public EntityGlyphidBrenda(EntityType<? extends EntityGlyphidBrenda> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GlyphidStats.getBrenda().health)
                .add(Attributes.MOVEMENT_SPEED, GlyphidStats.getBrenda().movementSpeed())
                .add(Attributes.ATTACK_DAMAGE, GlyphidStats.getBrenda().damage);
    }

    @Override
    public double getGlyphidScale() {
        return 2D;
    }

    @Override
    public GlyphidStats.StatBundle getStats() {
        return GlyphidStats.getBrenda();
    }

    @Override
    public boolean isArmorBroken(float amount) {
        return this.random.nextInt(100) <= Math.min(Math.pow(amount * 0.12, 2), 100);
    }

    /** {@code onDeath}: pheromone mist plus twelve grunts, server side only. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide || getHealth() > 0F) return;

        GlyphidAcidMistEntity mist = new GlyphidAcidMistEntity(
                GlyphidRegistration.ACID_MIST.get(), this.level());
        mist.setPheromone();
        mist.moveTo(getX(), getY(), getZ(), 0F, 0F);
        mist.setArea(MIST_WIDTH, MIST_HEIGHT);
        mist.setDuration(MIST_DURATION);
        this.level().addFreshEntity(mist);

        for (int i = 0; i < GRUNT_COUNT; i++) {
            EntityGlyphid glyphid = new EntityGlyphid(GlyphidRegistration.GLYPHID.get(), this.level());
            glyphid.moveTo(getX(), getY() + 0.5D, getZ(), this.random.nextFloat() * 360F, 0F);
            this.level().addFreshEntity(glyphid);
            glyphid.move(MoverType.SELF,
                    new Vec3(this.random.nextGaussian(), 0D, this.random.nextGaussian()));
        }
    }

    /** {@code dropFewItems}: the base meat drop plus the 1-in-3 gland. */
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (this.random.nextInt(3) != 0) return;
        Item gland = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, "glyphid_gland"));
        if (gland != null) spawnAtLocation(new ItemStack(gland, 1));
    }
}
