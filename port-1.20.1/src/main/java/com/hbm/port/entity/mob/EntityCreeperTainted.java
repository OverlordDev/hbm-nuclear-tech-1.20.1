package com.hbm.port.entity.mob;

import com.hbm.port.radiation.IRadiationImmune;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Port of {@code com.hbm.entity.mob.EntityCreeperTainted}.
 *
 * <p>Original values kept: 15 health, 0.35 movement speed, radiation immunity, 1 HP regeneration
 * every 10 ticks while hurt, the 5.0 explosion with no fire, and under mob griefing the taint
 * conversion (255 attempts in a 15 cube when powered, 85 in a 7 cube otherwise, normal opaque
 * blocks only). The {@code ENTITY_TAINT_TRAILS} config defaults to false in the original, giving
 * the wider meta ranges (powered 5-7, unpowered 10-15); 1.20.1 blocks have no metadata, so every
 * converted block becomes the single ported {@code hbm:taint} state and the meta range has no
 * effect. Drops follow the original effective path (the creeper gunpowder super drop; the TNT
 * {@code getDropItem} override is shadowed by it, as on the nuclear creeper).</p>
 */
public class EntityCreeperTainted extends MobCreeperBase implements IRadiationImmune {
    public EntityCreeperTainted(EntityType<? extends EntityCreeperTainted> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Creeper.createAttributes()
                .add(Attributes.MAX_HEALTH, 15.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.35D);
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && isAlive() && getHealth() < getMaxHealth()
                && this.tickCount % 10 == 0) {
            heal(1.0F);
        }
        super.tick();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(Items.GUNPOWDER, 1 + this.random.nextInt(3)));
    }

    @Override
    protected void explodeVariant() {
        Level level = this.level();
        boolean griefing = level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING).get();
        level.explode(this, getX(), getY(), getZ(), 5.0F, false, Level.ExplosionInteraction.MOB);
        gameEvent(GameEvent.EXPLODE, this);
        if (!griefing) return;
        Block taint = BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "taint"));
        if (taint == null) return;
        BlockState taintState = taint.defaultBlockState();
        boolean powered = isPowered();
        int attempts = powered ? 255 : 85;
        int span = powered ? 15 : 7;
        int reach = powered ? 7 : 3;
        for (int i = 0; i < attempts; i++) {
            int x = this.random.nextInt(span) + (int) getX() - reach;
            int y = this.random.nextInt(span) + (int) getY() - reach;
            int z = this.random.nextInt(span) + (int) getZ() - reach;
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            // Original isNormalCube + opaque test on the 1.7.10 block.
            if (!state.isAir() && state.isSolidRender(level, pos)) {
                level.setBlock(pos, taintState, 3);
            }
        }
    }
}
