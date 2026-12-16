package com.hbm.port.entity.fx;

import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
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
 * Port of {@code EntityChopperMine}: 12 x 12 fire-immune drifting mine with a 100 tick fuse,
 * gravity floor -0.85, 0.9 horizontal drag, {@code hbm:misc.nullMine} every tick at volume 10,
 * 5F explosion on touching a player, on hitting a non-air block or when the fuse expires.
 */
public class ChopperMineEntity extends Entity {
    public int timer;
    public Entity shooter;

    public ChopperMineEntity(EntityType<? extends ChopperMineEntity> type, Level level) {
        super(type, level);
    }

    public ChopperMineEntity(Level level, double x, double y, double z, double mx, double my, double mz, Entity shooter) {
        this(FxEntityRegistration.CHOPPER_MINE.get(), level);
        this.setPos(x, y, z);
        this.setDeltaMovement(mx, my, mz);
        this.shooter = shooter;
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        Vec3 from = this.position();
        var motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);
        BlockHitResult blockHit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, this));
        if (blockHit.getType() != HitResult.Type.MISS) to = blockHit.getLocation();

        Entity hit = null;
        double nearest = 0D;
        AABB box = this.getBoundingBox().expandTowards(motion).inflate(1D, 1D, 1D);
        List<Entity> candidates = this.level().getEntities(this, box);
        for (Entity candidate : candidates) {
            if (!candidate.isPickable() || candidate == this.shooter) continue;
            var intercept = candidate.getBoundingBox().inflate(0.3D).clip(from, to);
            if (intercept.isPresent()) {
                double d = from.distanceTo(intercept.get());
                if (d < nearest || nearest == 0D) {
                    nearest = d;
                    hit = candidate;
                }
            }
        }

        if (hit instanceof Player) {
            this.level().explode(this.shooter, this.getX(), this.getY(), this.getZ(), 5F, false,
                    Level.ExplosionInteraction.TNT);
            this.discard();
            return;
        }

        HbmSounds.play(this.level(), this.getX(), this.getY(), this.getZ(), "misc.nullMine", 10F, 1F);

        if (this.timer >= 100 || !this.level().getBlockState(BlockPos.containing(this.getX(), this.getY(), this.getZ())).isAir()) {
            this.level().explode(this.shooter, this.getX(), this.getY(), this.getZ(), 5F, false,
                    Level.ExplosionInteraction.TNT);
            this.discard();
            return;
        }

        double my = motion.y;
        if (my > -0.85D) my -= 0.05D;
        this.setDeltaMovement(motion.x * 0.9D, my, motion.z * 0.9D);
        this.setPos(this.getX() + this.getDeltaMovement().x, this.getY() + this.getDeltaMovement().y,
                this.getZ() + this.getDeltaMovement().z);
        this.timer++;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("timer", this.timer);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.timer = tag.getInt("timer");
    }

    @Override public boolean isPickable() { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
