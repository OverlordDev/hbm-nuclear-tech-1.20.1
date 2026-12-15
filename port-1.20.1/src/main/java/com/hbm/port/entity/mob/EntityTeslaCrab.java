package com.hbm.port.entity.mob;

import com.hbm.port.material.parts.PartsRegistration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityTeslaCrab}.
 *
 * <p>Original values kept: 0.75 x 1.25 hitbox (on the type), 10 health, 0.5 movement speed, the
 * {@code TileEntityTesla.zap(world, posX, posY + 1, posZ, 3, this)} call every tick and the rare
 * {@code coil_copper} drop (the legacy {@code dropRareDrop} chance,
 * {@code rand.nextInt(200) - looting == 0}). {@code ignoreFrustumCheck} has no server meaning in
 * 1.20.1 and the beam endpoints are exposed through {@link #zapTargets()} for the renderer.</p>
 */
public class EntityTeslaCrab extends EntityCyberCrab {
    /** Beam endpoints of the last zap, world positions like the original {@code targets}. */
    public List<Vec3> zapTargets = new ArrayList<>();

    public EntityTeslaCrab(EntityType<? extends EntityTeslaCrab> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return EntityCyberCrab.createAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D);
    }

    public List<Vec3> zapTargets() {
        return zapTargets;
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide && this.level() instanceof ServerLevel server) {
            zapTargets = MobZap.zap(server, position().add(0, 1, 0), 3.0D, this);
        }
        super.tick();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (this.random.nextInt(200) - looting == 0) {
            spawnAtLocation(new ItemStack(PartsRegistration.item("coil_copper")));
        }
    }
}
