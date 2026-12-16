package com.hbm.port.entity.fx;

import com.hbm.port.block.bomb.multi.BombMultiRegistration;
import com.hbm.port.block.bomb.multi.ChlorineMistEntity;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.explosion.CombatNetwork;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Port of {@code EntityBombletZeta}: falling bomblet with variant {@code type}: 0 standard 4F
 * weapon VNT, 1 fire-mutated 4F VNT (15/5/1.75 SFX), 2 chlorine mist 15 x 7.5, 4 MK5 nuke at
 * fatmanRadius * 1.5 with the muke cloud/sound. Gravity 0.05, 0.99 horizontal drag, block hit at
 * the integer position.
 */
public class BombletZetaEntity extends Entity {
    public int type;

    public BombletZetaEntity(EntityType<? extends BombletZetaEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public BombletZetaEntity(Level level, int type) {
        this(FxEntityRegistration.ZETA.get(), level);
        this.type = type;
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        var motion = this.getDeltaMovement();
        this.setPos(this.getX() + motion.x, this.getY() + motion.y, this.getZ() + motion.z);
        this.setDeltaMovement(motion.x * 0.99D, motion.y - 0.05D, motion.z * 0.99D);
        this.rotation();

        BlockPos pos = BlockPos.containing(this.getX(), this.getY(), this.getZ());
        if (!this.level().getBlockState(pos).isAir()) {
            if (!this.level().isClientSide) {
                double x = this.getX(), y = this.getY(), z = this.getZ();
                if (this.type == 0) {
                    FxEffects.weaponExplosion(this.level(), x + 0.5D, y + 1.5D, z + 0.5D, 4F, 1D, 100F,
                            15, 3.5F, 1.25F).explode();
                }
                if (this.type == 1) {
                    FxEffects.fireballExplosion(this.level(), x + 0.5D, y + 1.5D, z + 0.5D, 4F, 1D, 100F,
                            15, 5F, 1.75F).explode();
                }
                if (this.type == 2) {
                    this.level().playSound(null, x + 0.5D, y + 0.5D, z + 0.5D, SoundEvents.FIRE_EXTINGUISH,
                            SoundSource.BLOCKS, 5F, 2.6F + (this.random.nextFloat() - this.random.nextFloat()) * 0.8F);
                    ChlorineMistEntity mist = new ChlorineMistEntity(BombMultiRegistration.CHLORINE_MIST.get(), this.level());
                    mist.setPos(x - this.getDeltaMovement().x, y - this.getDeltaMovement().y, z - this.getDeltaMovement().z);
                    mist.setArea(15F, 7.5F);
                    this.level().addFreshEntity(mist);
                }
                if (this.type == 4) {
                    NukeExplosion nuke = NukeExplosion.statFac(this.level(),
                            (int) (HbmConfig.fatmanRadius() * 1.5F), x, y, z);
                    this.level().addFreshEntity(nuke);
                    CombatNetwork.sendAuxMuke(this.level(), x, y + 0.5D, z, this.random.nextInt(100) == 0);
                    HbmSounds.play(this.level(), x, y, z, "weapon.mukeExplosion", 15F, 1F);
                }
                this.discard();
            }
        }
    }

    public void rotation() {
        var motion = this.getDeltaMovement();
        float horizontal = (float) Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setYRot((float) (Math.atan2(motion.x, motion.z) * 180D / Math.PI));
        this.setXRot((float) (Math.atan2(motion.y, horizontal) * 180D / Math.PI) - 90F);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("type", this.type);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.type = tag.getInt("type");
    }

    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 25000D * 25000D; }
    @Override public boolean isPickable() { return false; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
