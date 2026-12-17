package com.hbm.port.block.misc5;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** {@code MachineFan.TileEntityFan}: spins while powered and shoves entities along its facing. */
public final class FanEntity extends BlockEntity {
    public float spin;
    public float prevSpin;
    public boolean falloff = true;
    public boolean suck = false;

    public FanEntity(BlockPos pos, BlockState state) {
        super(Misc5Registration.FAN_ENTITY.get(), pos, state);
    }

    public void tick(Level level, BlockPos pos, BlockState state) {
        this.prevSpin = this.spin;
        if (level.hasNeighborSignal(pos)) {
            Direction dir = state.getValue(FanBlock.FACING);
            int range = 10;
            int effRange = 0;
            double push = 0.1D;
            for (int i = 1; i <= range; i++) {
                BlockPos at = pos.relative(dir, i);
                if (level.getBlockState(at).isRedstoneConductor(level, at)) break;
                effRange = i;
            }
            int x = dir.getStepX() * effRange;
            int y = dir.getStepY() * effRange;
            int z = dir.getStepZ() * effRange;
            double cx = pos.getX() + 0.5D, cy = pos.getY() + 0.5D, cz = pos.getZ() + 0.5D;
            List<Entity> affected = level.getEntitiesOfClass(Entity.class, new AABB(cx + Math.min(x, 0), cy + Math.min(y, 0),
                    cz + Math.min(z, 0), cx + Math.max(x, 0), cy + Math.max(y, 0), cz + Math.max(z, 0)).inflate(0.5D, 0.5D, 0.5D));
            for (Entity entity : affected) {
                double coeff = push;
                if (this.falloff) {
                    double dist = entity.distanceToSqr(cx, cy, cz);
                    dist = Math.sqrt(dist);
                    coeff *= 1.5D * (1D - dist / range / 2D);
                }
                if (this.suck) coeff *= -1D;
                entity.setDeltaMovement(entity.getDeltaMovement().add(dir.getStepX() * coeff, dir.getStepY() * coeff, dir.getStepZ() * coeff));
                if (!level.isClientSide) entity.hurtMarked = true;
            }
            if (level.isClientSide && level.random.nextInt(30) == 0) {
                double speed = this.suck ? -0.2D : 0.2D;
                level.addParticle(ParticleTypes.CLOUD, cx + dir.getStepX() * 0.5D, cy + dir.getStepY() * 0.5D, cz + dir.getStepZ() * 0.5D,
                        dir.getStepX() * speed, dir.getStepY() * speed, dir.getStepZ() * speed);
            }
            this.spin += 30F;
        }
        if (this.spin >= 360F) {
            this.prevSpin -= 360F;
            this.spin -= 360F;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("falloff", this.falloff);
        tag.putBoolean("suck", this.suck);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        // A fresh block entity has falloff on; the original read a missing key as false, which only matters for old saves.
        this.falloff = !tag.contains("falloff") || tag.getBoolean("falloff");
        this.suck = tag.getBoolean("suck");
    }

    @Override
    public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition).inflate(1D);
    }
}
