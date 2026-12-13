package com.hbm.port.item.bobmazon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

/**
 * Port of {@code com.hbm.entity.missile.EntityBobmazon}.
 *
 * <p>The crate keeps the original 1 x 3 hitbox, the fixed -0.5 blocks per tick vertical motion
 * applied four times per tick (2 blocks per tick in total), the impact test at
 * {@code (x - 0.5, y + 1, z - 0.5)} and the payload drop two blocks above the impact point. It is
 * spawned by {@link BobmazonMenu} at y = 300 with a Gaussian x/z offset of 10, exactly like
 * {@code ItemBobmazonPacket}.</p>
 *
 * <p>The original used the {@code exhaust}/{@code meteor} NTM particle and the
 * {@code hbm:entity.oldExplosion} sound. Neither is ported, so the client trail uses the vanilla
 * campfire smoke particle and the impact uses the vanilla explosion sound at the original volume
 * and pitch range; the smoke burst count (50) is unchanged.</p>
 */
public class BobmazonCrateEntity extends Entity {
    private ItemStack payload = ItemStack.EMPTY;

    public BobmazonCrateEntity(EntityType<? extends BobmazonCrateEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public BobmazonCrateEntity(Level level, double x, double y, double z, ItemStack payload) {
        this(BobmazonRegistration.CRATE.get(), level);
        this.setPos(x, y, z);
        this.payload = payload.copy();
    }

    public ItemStack getPayload() {
        return this.payload;
    }

    public void setPayload(ItemStack payload) {
        this.payload = payload.copy();
    }

    @Override
    public void tick() {
        this.setDeltaMovement(0D, -0.5D, 0D);
        this.xOld = this.getX();
        this.yOld = this.getY();
        this.zOld = this.getZ();

        for (int i = 0; i < 4; i++) {
            if (!this.level().isClientSide) {
                BlockPos pos = BlockPos.containing(this.getX() - 0.5D, this.getY() + 1D, this.getZ() - 0.5D);
                if (!this.level().getBlockState(pos).isAir()) {
                    impact();
                    break;
                }
            }
            this.setPos(this.getX(), this.getY() - 0.5D, this.getZ());
        }

        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true,
                    this.getX(), this.getY() + 1D, this.getZ(), 0D, 0D, 0D);
        }
    }

    private void impact() {
        if (!this.payload.isEmpty()) {
            ItemEntity drop = new ItemEntity(this.level(), this.getX(), this.getY() + 2D, this.getZ(), this.payload.copy());
            drop.setDeltaMovement(0D, drop.getDeltaMovement().y, 0D);
            this.level().addFreshEntity(drop);
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 1D, this.getZ(),
                    50, 0.5D, 0.5D, 0.5D, 0.02D);
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(), SoundEvents.GENERIC_EXPLODE,
                SoundSource.BLOCKS, 10F, 0.5F + this.random.nextFloat() * 0.1F);
        this.discard();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 500000D;
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("payload", Tag.TAG_COMPOUND)) {
            this.payload = ItemStack.of(tag.getCompound("payload"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.put("payload", this.payload.save(new CompoundTag()));
    }
}
