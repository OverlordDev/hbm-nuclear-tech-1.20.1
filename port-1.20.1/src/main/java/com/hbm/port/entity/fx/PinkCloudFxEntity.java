package com.hbm.port.entity.fx;

import com.hbm.port.block.radio.RadioRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code EntityPinkCloudFX}: 900-1200 tick pink cloud calling {@code ExplosionChaos.pc}
 * every 50 ticks. Blocks matching {@code radiorec} are converted to {@code broadcaster_pc} with
 * the same facing metadata (the original {@code worldObj.setBlock(..., ModBlocks.broadcaster_pc,
 * meta, 2)}).
 */
public class PinkCloudFxEntity extends ModFxEntity {
    public PinkCloudFxEntity(EntityType<? extends PinkCloudFxEntity> type, Level level) {
        super(type, level);
        this.setPos(0D, 0D, 0D);
    }

    public PinkCloudFxEntity(EntityType<? extends PinkCloudFxEntity> type, Level level, double x, double y, double z,
            double mx, double my, double mz) {
        this(type, level, x, y, z, mx, my, mz, 1F);
    }

    public PinkCloudFxEntity(EntityType<? extends PinkCloudFxEntity> type, Level level, double x, double y, double z,
            double mx, double my, double mz, float scale) {
        super(type, level, x, y, z, 0D, 0D, 0D);
        this.initCloudMotion(mx, my, mz, scale);
    }

    @Override
    public void tick() {
        this.basePositions();
        if (this.maxAge < 900) this.maxAge = this.random.nextInt(301) + 900;
        if (!this.level().isClientSide && this.random.nextInt(50) == 0) {
            FxEffects.pcCloud(this.level(), (int) this.getX(), (int) this.getY(), (int) this.getZ(), 2D);
        }
        this.particleAge++;
        if (this.particleAge >= this.maxAge) {
            this.discard();
            return;
        }
        var motion = this.getDeltaMovement().scale(0.7599999785423279D);
        if (this.onGround()) motion = new Vec3(motion.x * 0.7D, motion.y, motion.z * 0.7D);
        if (this.level().isRainingAt(BlockPos.containing(this.getX(), this.getY(), this.getZ()))) {
            motion = motion.subtract(0D, 0.01D, 0D);
        }
        this.setDeltaMovement(motion);
        double subdivisions = 4D;
        for (int i = 0; i < 4; i++) {
            double nx = this.getX() + motion.x / subdivisions;
            double ny = this.getY() + motion.y / subdivisions;
            double nz = this.getZ() + motion.z / subdivisions;
            this.setPos(nx, ny, nz);
            BlockPos pos = BlockPos.containing(nx, ny, nz);
            BlockState state = this.level().getBlockState(pos);
            if (state.is(RadioRegistration.RADIOREC.get())) {
                this.discard();
                BlockState next = RadioRegistration.BROADCASTER.get().defaultBlockState();
                if (next.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                        && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                    next = next.setValue(BlockStateProperties.HORIZONTAL_FACING,
                            state.getValue(BlockStateProperties.HORIZONTAL_FACING));
                }
                this.level().setBlock(pos, next, 2);
            }
            if (this.level().getBlockState(pos).isSolidRender(this.level(), pos)) {
                if (this.random.nextInt(5) != 0) this.discard();
                this.setPos(nx - motion.x / subdivisions, ny - motion.y / subdivisions, nz - motion.z / subdivisions);
                this.setDeltaMovement(0D, 0D, 0D);
            }
        }
    }
}
