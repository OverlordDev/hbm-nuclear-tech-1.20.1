package com.hbm.port.block.miscmat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code EntityTNTPrimedBase} for the three barrel blocks. Default fuse 80, hitbox
 * 0.98 x 0.98, gravity 0.04/t, drag 0.98, ground friction 0.7 with -0.5 Y bounce, smoke particle
 * every tick, detonation when the fuse expires or on collision when enabled. On detonation it
 * calls {@code explodeEntity} on the barrel block it was primed from.
 *
 * <p>1.7.10 stored the numeric block id in data-watcher 12 and the {@code "Tile"} NBT key; the
 * port stores the block state in the synched data and its registry name in {@code "Tile"}. The
 * original persists only Fuse and Tile, not detonateOnCollision; that is kept.</p>
 */
public final class PrimedBarrel extends Entity {
    public static final int DEFAULT_FUSE = 80;
    private static final EntityDataAccessor<BlockState> DATA_BLOCK =
            SynchedEntityData.defineId(PrimedBarrel.class, EntityDataSerializers.BLOCK_STATE);

    public int fuse = DEFAULT_FUSE;
    public boolean detonateOnCollision;

    public PrimedBarrel(EntityType<? extends PrimedBarrel> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public PrimedBarrel(EntityType<? extends PrimedBarrel> type, Level level, double x, double y, double z, Block bomb) {
        this(type, level);
        this.setPos(x, y, z);
        double angle = this.random.nextDouble() * Math.PI * 2D;
        this.setDeltaMovement(-Math.sin(angle) * 0.02D, 0.2D, -Math.cos(angle) * 0.02D);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.setBomb(bomb);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_BLOCK, Blocks.AIR.defaultBlockState());
    }

    public void setBomb(Block bomb) {
        this.entityData.set(DATA_BLOCK, bomb.defaultBlockState());
    }

    public Block getBomb() {
        return this.entityData.get(DATA_BLOCK).getBlock();
    }

    @Override
    public void tick() {
        this.xo = this.getX();
        this.yo = this.getY();
        this.zo = this.getZ();

        Vec3 motion = this.getDeltaMovement();
        this.setDeltaMovement(motion.x, motion.y - 0.04D, motion.z);
        this.move(MoverType.SELF, this.getDeltaMovement());

        Vec3 drag = this.getDeltaMovement().scale(0.98D);
        if (this.onGround()) {
            drag = new Vec3(drag.x * 0.7D, drag.y * -0.5D, drag.z * 0.7D);
        }
        this.setDeltaMovement(drag);

        if (this.fuse-- <= 0 || (this.detonateOnCollision && (this.horizontalCollision || this.verticalCollision))) {
            this.discard();
            if (!this.level().isClientSide) this.explode();
        } else if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.5D, this.getZ(),
                    1, 0D, 0D, 0D, 0D);
        }
    }

    private void explode() {
        if (this.getBomb() instanceof MiscBarrel barrel) {
            barrel.explodeEntity(this.level(), this.getX(), this.getY(), this.getZ(), this);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Fuse", this.fuse);
        tag.putString("Tile", BuiltInRegistries.BLOCK.getKey(this.getBomb()).toString());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.fuse = tag.contains("Fuse") ? tag.getInt("Fuse") : DEFAULT_FUSE;
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Tile"));
        if (id != null) {
            Block bomb = BuiltInRegistries.BLOCK.get(id);
            if (bomb != Blocks.AIR) this.setBomb(bomb);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    /** {@code canBeCollidedWith}: true while alive. */
    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }
}
