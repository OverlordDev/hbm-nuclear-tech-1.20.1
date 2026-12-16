package com.hbm.port.block.legacy3;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code TileEntityGeysir}: timer cycle with the original delays, chlorine gas particles
 * and nether fire shrapnel. The timer is not saved in the original NBT and starts at zero after
 * reload. Custom particle entities ({@code EntityOrangeFX} and the {@code gasfire} packet) are
 * replaced by vanilla flame particles; the {@code EntityShrapnel} projectile is ported as
 * {@link GeysirShrapnelEntity}.
 */
public class GeysirEntity extends BlockEntity {
    int timer;

    public GeysirEntity(BlockPos pos, BlockState state) {
        super(Legacy3Registration.GEYSIR_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GeysirEntity geyser) {
        geyser.tick();
    }

    /** {@code TileEntityGeysir.updateEntity}. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (!this.level.getBlockState(this.worldPosition.above()).isAir()) return;
        this.timer--;
        BlockState state = this.getBlockState();
        boolean active = state.getValue(GeysirBlock.ACTIVE);
        if (this.timer <= 0) {
            this.timer = this.getDelay(active);
            this.level.setBlock(this.worldPosition, state.setValue(GeysirBlock.ACTIVE, !active), 2);
        }
        if (active) this.perform();
    }

    public int getTimer() { return this.timer; }
    public void setTimerForTest(int timer) { this.timer = timer; }

    private int getDelay(boolean active) {
        if (!(this.getBlockState().getBlock() instanceof GeysirBlock geyser) || this.level == null) return 0;
        if (!geyser.isNether()) {
            return !active ? 20 : 400 + this.level.random.nextInt(100);
        }
        return !active ? (this.level.random.nextBoolean() ? 300 : 450) : 80 + this.level.random.nextInt(60);
    }

    private void perform() {
        if (!(this.getBlockState().getBlock() instanceof GeysirBlock geyser)) return;
        if (!geyser.isNether()) this.chlorine();
        else this.fire();
    }

    /** {@code chlorine()}: three {@code EntityOrangeFX} clouds with gaussian horizontal motion and timer*0.3 lift. */
    private void chlorine() {
        if (this.level == null || this.level.isClientSide) return;
        for (int i = 0; i < 3; i++) {
            double mx = this.level.random.nextGaussian() * 0.45D;
            double mz = this.level.random.nextGaussian() * 0.45D;
            double my = this.timer * 0.3D;
            com.hbm.port.entity.fx.OrangeFxEntity fx = new com.hbm.port.entity.fx.OrangeFxEntity(
                    com.hbm.port.entity.fx.FxEntityRegistration.ORANGE_FX.get(), this.level,
                    this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 1.5D,
                    this.worldPosition.getZ() + 0.5D, 0D, 0D, 0D);
            fx.setDeltaMovement(mx, my, mz);
            this.level.addFreshEntity(fx);
        }
    }

    /** {@code fire()}: requires a player within 32 blocks before the 1/3 shrapnel roll and every-second gasfire puff. */
    void fire() {
        if (!this.hasPlayerInRange(32)) return;
        this.fireEffects();
    }

    boolean hasPlayerInRange(int range) {
        if (this.level == null) return false;
        double x = this.worldPosition.getX() + 0.5D;
        double y = this.worldPosition.getY() + 0.5D;
        double z = this.worldPosition.getZ() + 0.5D;
        AABB box = new AABB(x, y, z, x, y, z).inflate(range, range, range);
        return !this.level.getEntitiesOfClass(Player.class, box).isEmpty();
    }

    void fireEffects() {
        if (this.level == null) return;
        double x = this.worldPosition.getX() + 0.5D;
        double z = this.worldPosition.getZ() + 0.5D;
        if (this.level.random.nextInt(3) == 0) {
            GeysirShrapnelEntity fx = new GeysirShrapnelEntity(this.level, x, this.worldPosition.getY() + 1.5D, z);
            fx.setDeltaMovement(this.level.random.nextGaussian() * 0.05D,
                    0.5D + this.level.random.nextDouble() * this.timer * 0.01D, this.level.random.nextGaussian() * 0.05D);
            this.level.addFreshEntity(fx);
        }
        if (this.timer % 2 == 0 && this.level instanceof ServerLevel server) {
            double mx = this.level.random.nextGaussian() * 0.05D;
            double mz = this.level.random.nextGaussian() * 0.05D;
            server.sendParticles(ParticleTypes.FLAME, x, this.worldPosition.getY() + 1.1D, z, 0, mx, 0.2D, mz, 0D);
        }
    }
}
