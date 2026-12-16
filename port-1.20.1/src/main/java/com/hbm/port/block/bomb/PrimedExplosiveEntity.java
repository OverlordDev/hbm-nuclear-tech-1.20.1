package com.hbm.port.block.bomb;

import javax.annotation.Nullable;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.item.EntityTNTPrimedBase}, the shared primed-TNT entity.
 *
 * <p>Original values: default fuse 80 ticks, hitbox 0.98 x 0.98, gravity 0.04/t, drag 0.98,
 * ground friction 0.7 with a {@code -0.5} vertical bounce, no detonation on collision unless the
 * bomb block asks for it, and a smoke particle every tick while the fuse runs. The entity only
 * calls {@link BombBlock#explodeEntity} on the block it was created from, exactly like the original
 * {@code IFuckingExplode} dispatch.</p>
 *
 * <p>Deviation: 1.7.10 stored the block ID as a data-watcher int and in the {@code "Tile"} NBT key.
 * 1.20.1 has no numeric block IDs, so the same key holds the registry name string and the watcher
 * holds a {@link BlockState}.</p>
 */
public class PrimedExplosiveEntity extends Entity {
    /** {@code EntityTNTPrimedBase.this.fuse = 80}. */
    public static final int DEFAULT_FUSE = 80;

    private static final EntityDataAccessor<BlockState> DATA_BLOCK =
            SynchedEntityData.defineId(PrimedExplosiveEntity.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Integer> DATA_FUSE =
            SynchedEntityData.defineId(PrimedExplosiveEntity.class, EntityDataSerializers.INT);

    public int fuse = DEFAULT_FUSE;
    public boolean detonateOnCollision;
    @Nullable private LivingEntity placedBy;

    public PrimedExplosiveEntity(EntityType<? extends PrimedExplosiveEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    public PrimedExplosiveEntity(Level level, double x, double y, double z,
            @Nullable LivingEntity placedBy, Block bomb) {
        this(ExplosivesRegistration.PRIMED_TNT.get(), level);
        this.setPos(x, y, z);
        double angle = this.random.nextDouble() * Math.PI * 2D;
        this.setDeltaMovement(-Math.sin(angle) * 0.02D, 0.2D, -Math.cos(angle) * 0.02D);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.placedBy = placedBy;
        this.setBomb(bomb);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_BLOCK, Blocks.TNT.defaultBlockState());
        this.entityData.define(DATA_FUSE, DEFAULT_FUSE);
    }

    /** Fuse used by {@code RenderTNTPrimedBase}: the synced value on the client, the live field on the server. */
    public int getRenderFuse() {
        return this.level() != null && this.level().isClientSide ? this.entityData.get(DATA_FUSE) : this.fuse;
    }

    /** The entity-data fuse value, for sync tests. */
    public int getSyncedFuse() { return this.entityData.get(DATA_FUSE); }

    public void setBomb(Block bomb) { this.entityData.set(DATA_BLOCK, bomb.defaultBlockState()); }

    public Block getBomb() { return this.entityData.get(DATA_BLOCK).getBlock(); }

    @Nullable public LivingEntity getPlacedBy() { return this.placedBy; }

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

        if (this.fuse-- <= 0
                || (this.detonateOnCollision && (this.horizontalCollision || this.verticalCollision))) {
            this.discard();
            if (!this.level().isClientSide) this.explode();
        } else {
            if (!this.level().isClientSide) this.entityData.set(DATA_FUSE, Math.max(this.fuse, 0));
            if (this.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 0.5D, this.getZ(),
                        1, 0D, 0D, 0D, 0D);
            }
        }
    }

    private void explode() {
        Block bomb = this.getBomb();
        if (bomb instanceof BombBlock bombBlock) {
            bombBlock.explodeEntity(this.level(), this.getX(), this.getY(), this.getZ(), this);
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
        this.entityData.set(DATA_FUSE, Math.max(this.fuse, 0));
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

    @Override
    public boolean isPickable() { return false; }
}
