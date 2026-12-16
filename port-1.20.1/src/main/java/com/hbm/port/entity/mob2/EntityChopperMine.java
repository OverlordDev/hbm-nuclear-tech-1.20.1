package com.hbm.port.entity.mob2;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.projectile.EntityChopperMine}: the 12 x 12 fire-immune falling
 * mine dropped by the Hunter Chopper. It clips blocks along its motion, explodes without block
 * damage (strength 5) when hitting a player, when its 100 tick timer expires or when its own
 * cell becomes non-air, falls with gravity 0.05 capped at -0.85, drags X/Z by 0.9 and plays
 * {@code misc.nullMine} every tick.
 */
public class EntityChopperMine extends Entity {
    public int timer;
    public Entity shooter;

    public EntityChopperMine(EntityType<? extends EntityChopperMine> type, Level level) {
        super(type, level);
    }

    public EntityChopperMine(EntityType<? extends EntityChopperMine> type, Level level, double x, double y,
            double z, double moX, double moY, double moZ, Entity shooter) {
        this(type, level);
        this.setPos(x, y, z);
        this.setDeltaMovement(moX, moY, moZ);
        this.shooter = shooter;
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) { }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) { }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = this.getDeltaMovement();
        Vec3 start = this.position();
        Vec3 end = start.add(motion);
        BlockHitResult blockHit = this.level().clip(new ClipContext(start, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() != HitResult.Type.MISS) end = blockHit.getLocation();
        Entity hitEntity = null;
        double nearest = 0.0D;
        AABB box = this.getBoundingBox().expandTowards(motion).inflate(1.0D);
        List<Entity> candidates = this.level().getEntities(this, box,
                e -> e.isAlive() && e != this.shooter && e.isPickable());
        for (Entity candidate : candidates) {
            var intercept = candidate.getBoundingBox().inflate(0.3D).clip(start, end);
            if (intercept.isPresent()) {
                double d = start.distanceToSqr(intercept.get());
                if (d < nearest || nearest == 0.0D) {
                    hitEntity = candidate;
                    nearest = d;
                }
            }
        }
        if (hitEntity instanceof Player) {
            this.level().explode(this.shooter, this.getX(), this.getY(), this.getZ(), 5.0F,
                    Level.ExplosionInteraction.NONE);
            this.discard();
            return;
        }
        if (!this.level().isClientSide()) {
            HbmSoundsHolder.play(this.level(), "misc.nullMine", this.getX(), this.getY(), this.getZ(), 10.0F, 1.0F);
        }
        BlockPos cell = new BlockPos((int) this.getX(), (int) this.getY(), (int) this.getZ());
        if (this.timer >= 100 || !this.level().getBlockState(cell).isAir()) {
            this.level().explode(this.shooter, this.getX(), this.getY(), this.getZ(), 5.0F,
                    Level.ExplosionInteraction.NONE);
            this.discard();
            return;
        }
        double mx = motion.x * 0.9D;
        double my = motion.y;
        double mz = motion.z * 0.9D;
        if (my > -0.85D) my -= 0.05D;
        this.setDeltaMovement(mx, my, mz);
        this.setPos(this.getX() + mx, this.getY() + my, this.getZ() + mz);
        this.timer++;
    }

    private static final class HbmSoundsHolder {
        static void play(Level level, String key, double x, double y, double z, float volume, float pitch) {
            com.hbm.port.sound.HbmSounds.play(level, x, y, z, key, volume, pitch);
        }
    }
}
