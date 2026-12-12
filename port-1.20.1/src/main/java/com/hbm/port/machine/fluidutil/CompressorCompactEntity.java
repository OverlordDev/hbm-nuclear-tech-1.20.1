package com.hbm.port.machine.fluidutil;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code TileEntityMachineCompressorCompact}: the 7 x 3 x 3 compressor with the
 * {@code TilePortShapes.condenser} six-port layout. It shares the whole processing logic with the
 * normal compressor; only the ports and the render box differ.
 */
public class CompressorCompactEntity extends CompressorEntity {
    public CompressorCompactEntity(BlockPos pos, BlockState state) {
        super(FluidUtilRegistration.MACHINE_COMPRESSOR_COMPACT_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CompressorCompactEntity compressor) {
        compressor.tick();
    }

    @Override public List<CompressorLayout.Port> getPorts() {
        return CompressorLayout.compactPorts(this.worldPosition, this.getFacing());
    }

    public Direction getFacing() {
        return this.getBlockState().getValue(CompressorBlock.FACING);
    }

    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 3, this.worldPosition.getY(), this.worldPosition.getZ() - 3,
                this.worldPosition.getX() + 4, this.worldPosition.getY() + 3, this.worldPosition.getZ() + 4);
    }
}
