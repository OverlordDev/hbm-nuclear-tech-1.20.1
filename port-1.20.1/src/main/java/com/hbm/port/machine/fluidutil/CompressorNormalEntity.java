package com.hbm.port.machine.fluidutil;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code TileEntityMachineCompressor}: the tall three-port compressor with the spinning
 * fan and the piston animation of the original renderer. The animation state is ticked on the
 * client exactly like the original, but no TESR is registered in this slice.
 */
public class CompressorNormalEntity extends CompressorEntity {
    public float fanSpin;
    public float prevFanSpin;
    public float piston;
    public float prevPiston;
    public boolean pistonDir;
    private float randSpeed = 0.1F;

    public CompressorNormalEntity(BlockPos pos, BlockState state) {
        super(FluidUtilRegistration.MACHINE_COMPRESSOR_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CompressorNormalEntity compressor) {
        compressor.tick();
    }

    @Override protected void clientTick() {
        this.prevFanSpin = this.fanSpin;
        this.prevPiston = this.piston;

        if (this.isOn) {
            this.fanSpin += 15.0F;
            if (this.fanSpin >= 360.0F) {
                this.prevFanSpin -= 360.0F;
                this.fanSpin -= 360.0F;
            }

            if (this.pistonDir) {
                this.piston -= this.randSpeed;
                if (this.piston <= 0.0F) this.pistonDir = !this.pistonDir;
            } else {
                this.piston += 0.05F;
                if (this.piston >= 1.0F) {
                    this.randSpeed = 0.085F + this.level.random.nextFloat() * 0.03F;
                    this.pistonDir = !this.pistonDir;
                }
            }

            this.piston = Mth.clamp(this.piston, 0.0F, 1.0F);
        }
    }

    @Override public List<CompressorLayout.Port> getPorts() {
        return CompressorLayout.normalPorts(this.worldPosition, this.getFacing());
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(CompressorBlock.FACING);
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 2, this.worldPosition.getY(), this.worldPosition.getZ() - 2,
                this.worldPosition.getX() + 3, this.worldPosition.getY() + 9, this.worldPosition.getZ() + 3);
    }
}
