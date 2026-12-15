package com.hbm.port.entity.mob;

import com.hbm.port.material.missing.MissingItemsRegistration;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Port of {@code com.hbm.entity.mob.EntityCreeperGold}.
 *
 * <p>Original values kept: vanilla creeper health/speed, the VNT explosion of strength 7
 * (14 powered) with the bulkie allocator (resistance limit 60, 16/32 attempts), the gold ore
 * mutator, entity range modifier 0.5, overworld spawns at or below Y 40, and the drop count
 * {@code byPlayer ? 5 + rand(6 + looting * 2) : 3} individual {@code crystal_gold} items.</p>
 *
 * <p>Substitutions: {@code ExplosionVNT} has no public mutator API in the port, so
 * {@link MobBlast} reproduces the sphere conversion to gold ore and proportional entity damage.
 * {@code byPlayer} is the death source's entity being a player, as in the original
 * {@code dropFewItems(boolean byPlayer, ...)} argument.</p>
 */
public class EntityCreeperGold extends MobCreeperBase {
    public EntityCreeperGold(EntityType<? extends EntityCreeperGold> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected void explodeVariant() {
        Level level = this.level();
        int radius = isPowered() ? 14 : 7;
        MobBlast.convertSphere(level, getX(), getY(), getZ(), radius, Blocks.GOLD_ORE.defaultBlockState());
        MobBlast.damageSphere(level, this, getX(), getY(), getZ(), radius);
        gameEvent(GameEvent.EXPLODE, this);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        boolean byPlayer = source.getEntity() instanceof net.minecraft.world.entity.player.Player;
        int amount = byPlayer ? 5 + this.random.nextInt(6 + looting * 2) : 3;
        var crystal = MissingItemsRegistration.item("crystal_gold");
        for (int i = 0; i < amount; i++) {
            spawnAtLocation(new ItemStack(crystal));
        }
    }
}
