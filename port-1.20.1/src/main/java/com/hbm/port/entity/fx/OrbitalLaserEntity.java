package com.hbm.port.entity.fx;

import com.hbm.port.armor.DamageResistanceHandler.DamageClass;
import com.hbm.port.explosion.BlockAllocatorStandard;
import com.hbm.port.explosion.BlockProcessorStandard;
import com.hbm.port.explosion.EntityProcessorCrossSmooth;
import com.hbm.port.explosion.ExplosionEffectWeapon;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.explosion.PlayerProcessorStandard;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntityOrbitalLaser}: five tick marker entity plus the {@link #explode()} strike
 * (size 5 VNT, 1,000 smooth laser damage with 50/0.5 piercing, weapon SFX 15/3.5/1.25).
 */
public class OrbitalLaserEntity extends Entity {
    public static final int MAX_AGE = 5;

    public OrbitalLaserEntity(EntityType<? extends OrbitalLaserEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public OrbitalLaserEntity(Level level) {
        this(FxEntityRegistration.ORBITAL_LASER.get(), level);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount >= MAX_AGE && !this.level().isClientSide) this.discard();
    }

    /** {@code EntityOrbitalLaser.explode()}. */
    public ExplosionVNT explode() {
        ExplosionVNT vnt = new ExplosionVNT(this.level(), this.getX(), this.getY(), this.getZ(), 5F);
        vnt.setBlockAllocator(new BlockAllocatorStandard());
        vnt.setBlockProcessor(new BlockProcessorStandard());
        vnt.setEntityProcessor(new EntityProcessorCrossSmooth(1D, 1_000F).setupPiercing(50F, 0.5F)
                .setDamageClass(DamageClass.LASER));
        vnt.setPlayerProcessor(new PlayerProcessorStandard());
        vnt.setSFX(new ExplosionEffectWeapon(15, 3.5F, 1.25F));
        vnt.explode();
        return vnt;
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) { }
    @Override protected void addAdditionalSaveData(CompoundTag tag) { }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 25000D * 25000D; }
    @Override public boolean isPickable() { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
