package com.hbm.port.entity.mob;

import com.hbm.port.HbmPort;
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
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Port of {@code com.hbm.entity.mob.EntityCreeperVolatile}.
 *
 * <p>Original values kept: vanilla creeper health/speed, the VNT explosion of strength 7
 * (14 powered) with the bulkie allocator (resistance limit 60, 16/32 attempts), the slag mutator
 * ({@code block_slag} meta 1), entity range modifier 0.5, overworld spawns at or below Y 40, and
 * the drops of {@code sulfur} x(2 + rand 3) plus {@code stick_tnt} x(1 + rand 2).</p>
 *
 * <p>Substitutions: {@code ExplosionVNT} has no public mutator API in the port, so
 * {@link MobBlast} reproduces the sphere conversion to the single ported slag state (meta 1 has
 * no 1.20.1 equivalent) and proportional entity damage; the standard explosion effects are the
 * port's own. Sulfur resolves through {@code HbmPort.SULFUR}, stick TNT through the plain3
 * registry id.</p>
 */
public class EntityCreeperVolatile extends MobCreeperBase {
    public EntityCreeperVolatile(EntityType<? extends EntityCreeperVolatile> type, Level level) {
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
        Block slag = BuiltInRegistries.BLOCK.get(new ResourceLocation(HbmPort.MOD_ID, "block_slag"));
        if (slag != null) {
            MobBlast.convertSphere(level, getX(), getY(), getZ(), radius, slag.defaultBlockState());
        }
        MobBlast.damageSphere(level, this, getX(), getY(), getZ(), radius);
        gameEvent(GameEvent.EXPLODE, this);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(HbmPort.SULFUR.get(), 2 + this.random.nextInt(3)));
        var stick = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "stick_tnt"));
        if (stick != Items.AIR) {
            spawnAtLocation(new ItemStack(stick, 1 + this.random.nextInt(2)));
        }
    }
}
