package com.hbm.port.entity.fx;

import com.hbm.port.entity.mob.EntityRubble;
import com.hbm.port.entity.mob.MobRegistration;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code EntityBuilding}: fire-immune falling building chunk, gravity 0.03 capped at
 * -1.5, and on landing plays {@code entity.oldExplosion} at volume 10,000, damages everything in
 * an 8 block cube for 1,000 building damage and throws 250 brick-block rubble pieces with the
 * original random rotation motion. The 100 "bf" smoke packet and shock packets are client-only
 * particles not ported here.
 */
public class FallingBuildingEntity extends Entity {
    public FallingBuildingEntity(EntityType<? extends FallingBuildingEntity> type, Level level) {
        super(type, level);
    }

    public FallingBuildingEntity(Level level) {
        this(FxEntityRegistration.BUILDING.get(), level);
    }

    @Override protected void defineSynchedData() { }
    @Override public boolean fireImmune() { return true; }

    @Override
    public void tick() {
        super.tick();
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        var motion = this.getDeltaMovement();
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        double my = motion.y - 0.03D;
        if (my < -1.5D) my = -1.5D;
        this.setDeltaMovement(motion.x, my, motion.z);

        BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
        if (!this.level().getBlockState(pos).isAir()) {
            if (!this.level().isClientSide) {
                HbmSounds.play(this.level(), this.getX(), this.getY(), this.getZ(), "entity.oldExplosion",
                        10000F, 0.5F + this.random.nextFloat() * 0.1F);
                double x = this.getX(), y = this.getY(), z = this.getZ();
                this.discard();
                AABB box = new AABB(x - 8, y - 8, z - 8, x + 8, y + 8, z + 8);
                for (Entity e : this.level().getEntitiesOfClass(Entity.class, box)) {
                    e.hurt(FxDamage.building(this.level()), 1000F);
                }
                for (int i = 0; i < 250; i++) {
                    double rz = -this.random.nextFloat() * Math.PI / 2D;
                    double ry = this.random.nextFloat() * Math.PI * 2D;
                    /* Vec3(1,0,0).rotateAroundZ(rz).rotateAroundY(ry) */
                    double vx = Math.cos(rz), vy = Math.sin(rz), vz = 0D;
                    double rx = vx * Math.cos(ry) + vz * Math.sin(ry);
                    double rzz = vz * Math.cos(ry) - vx * Math.sin(ry);
                    EntityRubble rubble = new EntityRubble(MobRegistration.RUBBLE.get(), this.level(),
                            x, y + 3D, z);
                    rubble.setBlock(net.minecraft.world.level.block.Blocks.BRICKS, 0);
                    rubble.setDeltaMovement(rx, vy, rzz);
                    this.level().addFreshEntity(rubble);
                }
            }
        }
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 25000D * 25000D; }
    @Override public boolean isPickable() { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
