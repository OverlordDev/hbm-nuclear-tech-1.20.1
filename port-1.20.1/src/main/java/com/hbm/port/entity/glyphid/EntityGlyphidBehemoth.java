package com.hbm.port.entity.glyphid;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import com.hbm.port.HbmPort;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.EntityGlyphidBehemoth}, the tier 3 heavy.
 *
 * <p>Values: hitbox 2.5 x 1.5, scale 1.5, 125 health, speed 0.8, 25 attack damage,
 * {@code isArmorBroken = (amount * 0.15)^2}, a 100 tick swing animation, and the acid breath:
 * with a target it breathes for 120 ticks, then waits 120 ticks, applies
 * {@code moveSlowdown 6} for 2 seconds per attack tick and spits the acid spray. On death it
 * leaves the 10 x 4, 120 tick acid mist.</p>
 *
 * <p>The original gland drop ({@code new ItemStack(ModItems.glyphid_gland, 1,
 * Fluids.SULFURIC_ACID.getID())}) belongs to the disperser weapon stage. The item is looked up at
 * runtime so the drop appears as soon as that stage registers {@code hbm:glyphid_gland}; until
 * then only the base meat drop happens. The pre-1.20.1 damage-value subtype has no equivalent, so
 * the stack is a plain one.</p>
 */
public class EntityGlyphidBehemoth extends EntityGlyphid {
    public int timer = 120;
    int breathTime = 0;

    public EntityGlyphidBehemoth(EntityType<? extends EntityGlyphidBehemoth> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GlyphidStats.getBehemoth().health)
                .add(Attributes.MOVEMENT_SPEED, GlyphidStats.getBehemoth().movementSpeed())
                .add(Attributes.ATTACK_DAMAGE, GlyphidStats.getBehemoth().damage);
    }

    @Override
    public double getGlyphidScale() {
        return 1.5D;
    }

    @Override
    public GlyphidStats.StatBundle getStats() {
        return GlyphidStats.getBehemoth();
    }

    @Override
    public boolean isArmorBroken(float amount) {
        return this.random.nextInt(100) <= Math.min(Math.pow(amount * 0.15, 2), 100);
    }

    @Override
    public int swingDuration() {
        return 100;
    }

    @Override
    public void tick() {
        super.tick();
        Entity target = getTarget();
        if (target == null) {
            this.timer = 120;
            this.breathTime = 0;
            return;
        }
        if (this.breathTime > 0) {
            if (!this.swinging) swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            acidAttack();
            setYRot(this.yRotO);
            this.breathTime--;
        } else if (--this.timer <= 0) {
            this.breathTime = 120;
            this.timer = 120;
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.level().isClientSide) return;
        GlyphidAcidMistEntity mist = new GlyphidAcidMistEntity(GlyphidRegistration.ACID_MIST.get(), this.level());
        mist.moveTo(getX(), getY(), getZ(), 0F, 0F);
        mist.setArea(10F, 4F);
        mist.setDuration(120);
        this.level().addFreshEntity(mist);
    }

    public void acidAttack() {
        Entity target = getTarget();
        if (this.level().isClientSide || !(target instanceof LivingEntity) || distanceTo(target) >= 20F) return;
        addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 2 * 20, 6));
        GlyphidAcidSplashEntity spray = new GlyphidAcidSplashEntity(
                GlyphidRegistration.ACID_SPLASH.get(), this, this.level());
        this.level().addFreshEntity(spray);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        Item gland = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, "glyphid_gland"));
        if (gland != null) spawnAtLocation(new ItemStack(gland, 1));
        super.dropCustomDeathLoot(source, looting, recentlyHit);
    }
}
