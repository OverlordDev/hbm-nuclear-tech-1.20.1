package com.hbm.port.entity.fx;

import com.hbm.port.block.rad2.Digamma;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code EntitySpear}: 2 x 10 digamma lance. While the block below is air it descends
 * 0.2/tick and every tick calls the 7.5F digamma explosion at a gaussian offset up to 25 blocks
 * (circuit variant inside 20 blocks) and contaminates players with 0.05 DIGAMMA; once grounded
 * for more than 100 ticks it contaminates every loaded living entity with 10 DIGAMMA2, plays
 * {@code weapon.dFlash} at volume 25,000 and dies.
 */
public class SpearEntity extends Entity {
    public int ticksInGround;

    public SpearEntity(EntityType<? extends SpearEntity> type, Level level) {
        super(type, level);
    }

    public SpearEntity(Level level) {
        this(FxEntityRegistration.SPEAR.get(), level);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();
        this.setDeltaMovement(0D, -0.2D, 0D);

        int x = (int) Math.floor(this.getX());
        int y = (int) Math.floor(this.getY());
        int z = (int) Math.floor(this.getZ());

        if (this.level().getBlockState(new BlockPos(x, y - 1, z)).isAir()) {
            this.setPos(this.getX(), this.getY() - 0.2D, this.getZ());

            if (!this.level().isClientSide) {
                double ix = this.getX() + this.random.nextGaussian() * 25D;
                double iz = this.getZ() + this.random.nextGaussian() * 25D;
                double iy = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(ix),
                        (int) Math.floor(iz)) + 2D;
                boolean circuit = new Vec3(ix - this.getX(), 0D, iz - this.getZ()).length() < 20D;
                FxEffects.digammaBlast(this.level(), ix, iy, iz, circuit);

                for (net.minecraft.world.entity.player.Player player : this.level().players()) {
                    Digamma.contaminate(player, 0.05F);
                }
            }

            if (this.level().getBlockState(new BlockPos(x, y - 3, z)).isAir()) this.ticksInGround = 0;
        } else {
            this.ticksInGround++;
            if (!this.level().isClientSide && this.ticksInGround > 100) {
                if (this.level() instanceof ServerLevel server) {
                    for (Entity entity : server.getAllEntities()) {
                        if (entity instanceof LivingEntity living) Digamma.contaminate2(living, 10F);
                    }
                }
                this.discard();
                HbmSounds.play(this.level(), this.getX(), this.getY(), this.getZ(), "weapon.dFlash", 25000F, 1F);
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.ticksInGround = tag.getInt("ticksInGround");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("ticksInGround", this.ticksInGround);
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 25000D * 25000D; }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
