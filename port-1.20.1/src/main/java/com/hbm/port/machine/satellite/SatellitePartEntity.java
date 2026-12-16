package com.hbm.port.machine.satellite;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Proxy cell of the ported dummyable footprints, the counterpart of the original
 * {@code TileEntityProxyCombo} cells, on the shared {@link DummyProxyEntity} layer
 * ({@code dummyable3}). The core position and shape come from the block state (not from
 * stored coordinates any more), and the flags match the originals: dock cells are
 * inventory-only proxies, the large radar's four port cells are power-only proxies.
 */
public class SatellitePartEntity extends DummyProxyEntity {

    public SatellitePartEntity(BlockPos pos, BlockState state) {
        super(SatelliteRegistration.SATELLITE_PART_ENTITY.get(), pos, state);
        SatelliteMultiblockBlock.Shape shape = SatelliteMultiblockBlock.Shape.values()[state.getValue(SatellitePartBlock.SHAPE)];
        switch (shape) {
            case DOCK -> this.inventory();
            case RADAR_LARGE -> this.power();
            case SCREEN -> { /* screen dummies carry no entity in the original; unreachable via the block */ }
        }
    }

    /** Kept for callers that used to bind the core after placement; the state now carries it. */
    public void setCore(BlockPos core, boolean port, int shape) {
        this.setChanged();
    }

    @Nullable public BlockPos corePos() { return SatellitePartBlock.core(this.worldPosition, this.getBlockState()); }
    public boolean isPort() { return ((SatellitePartBlock) this.getBlockState().getBlock()).isExtra(this.getBlockState()); }

    @Nullable
    public net.minecraft.world.level.block.entity.BlockEntity coreEntity() {
        if (this.level == null) return null;
        BlockPos core = corePos();
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }
}
