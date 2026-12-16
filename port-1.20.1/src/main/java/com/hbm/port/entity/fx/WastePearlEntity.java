package com.hbm.port.entity.fx;

import com.hbm.port.block.gases.GasesRegistration;
import com.hbm.port.nuke.NukeRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;

/**
 * Port of {@code EntityWastePearl} (the old {@code EntityGrenadeBase} throwable): on impact it
 * discards and fills the 7 x 7 x 7 cube around itself with the original rules: one in three rolls
 * with a replaceable block that supports fallout places {@code ModBlocks.fallout}; otherwise an
 * air block becomes a random {@code gas_radon} or {@code gas_radon_dense}.
 */
public class WastePearlEntity extends ThrowableProjectile {
    public WastePearlEntity(EntityType<? extends WastePearlEntity> type, Level level) {
        super(type, level);
    }

    public WastePearlEntity(Level level, double x, double y, double z) {
        this(FxEntityRegistration.WASTE_PEARL.get(), level);
        this.setPos(x, y, z);
    }

    public WastePearlEntity(Level level, LivingEntity thrower) {
        super(FxEntityRegistration.WASTE_PEARL.get(), thrower, level);
    }

    @Override
    protected void defineSynchedData() { }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) this.explode();
    }

    public void explode() {
        if (this.level().isClientSide || this.isRemoved()) return;
        this.discard();
        int x = (int) Math.floor(this.getX());
        int y = (int) Math.floor(this.getY());
        int z = (int) Math.floor(this.getZ());
        var fallout = NukeRegistration.FALLOUT.get();
        for (int ix = x - 3; ix <= x + 3; ix++) {
            for (int iy = y - 3; iy <= y + 3; iy++) {
                for (int iz = z - 3; iz <= z + 3; iz++) {
                    BlockPos pos = new BlockPos(ix, iy, iz);
                    if (!this.level().isInWorldBounds(pos)) continue;
                    BlockState state = this.level().getBlockState(pos);
                    if (this.random.nextInt(3) == 0 && state.canBeReplaced()
                            && fallout.defaultBlockState().canSurvive(this.level(), pos)) {
                        this.level().setBlockAndUpdate(pos, fallout.defaultBlockState());
                    } else if (state.isAir()) {
                        if (this.random.nextBoolean()) {
                            this.level().setBlockAndUpdate(pos, GasesRegistration.GAS_RADON.get().defaultBlockState());
                        } else {
                            this.level().setBlockAndUpdate(pos, GasesRegistration.GAS_RADON_DENSE.get().defaultBlockState());
                        }
                    }
                }
            }
        }
    }
}
