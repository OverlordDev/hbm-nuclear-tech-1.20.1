package com.hbm.port.machine.satellite;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.energy.IEnergyProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * One invisible cell of the ported dummyable footprints, the counterpart of the original
 * {@code TileEntityProxyCombo} cells.
 *
 * <p>The cell stores its core position, so a reload needs no coordinate maths, and forwards every
 * Forge capability to the core. Only the four {@code getAllPorts} cells of the large radar report
 * themselves to the nodespace energy network ({@link #port}), matching the original
 * {@code TileEntityProxyCombo().power()} upgrade of those cells.</p>
 */
public class SatellitePartEntity extends BlockEntity implements IEnergyProxy {
    @Nullable
    private BlockPos core;
    private boolean port;
    private int shape = SatelliteMultiblockBlock.Shape.DOCK.ordinal();

    public SatellitePartEntity(BlockPos pos, BlockState state) {
        super(SatelliteRegistration.SATELLITE_PART_ENTITY.get(), pos, state);
    }

    public void setCore(BlockPos core, boolean port, int shape) {
        this.core = core.immutable();
        this.port = port;
        this.shape = shape;
        this.setChanged();
    }

    @Nullable public BlockPos corePos() { return this.core; }
    public boolean isPort() { return this.port; }

    @Nullable
    public BlockEntity coreEntity() {
        if (this.level == null || this.core == null) return null;
        return this.level.hasChunkAt(this.core) ? this.level.getBlockEntity(this.core) : null;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.coreEntity();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Override
    @Nullable
    public IEnergyHandler getEnergyHandler() {
        return this.port && this.coreEntity() instanceof IEnergyHandler handler ? handler : null;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("core")) this.core = BlockPos.of(tag.getLong("core"));
        this.port = tag.getBoolean("port");
        this.shape = tag.getInt("shape");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (this.core != null) tag.putLong("core", this.core.asLong());
        tag.putBoolean("port", this.port);
        tag.putInt("shape", this.shape);
    }
}
