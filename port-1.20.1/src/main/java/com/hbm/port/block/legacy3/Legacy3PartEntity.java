package com.hbm.port.block.legacy3;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.api.fluid.IFluidUser;
import com.hbm.port.energy.IEnergyProxy;
import com.hbm.port.fluid.IFluidProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * One invisible dummy cell of the ported dummyable machines, the port counterpart of the
 * original dummy metadata cells and {@code TileEntityProxyCombo}. Port cells (the original
 * {@code makeExtra} cells) forward energy and fluid participation to the core.
 */
public class Legacy3PartEntity extends BlockEntity implements IEnergyProxy, IFluidProxy {
    @Nullable
    private BlockPos core;
    private boolean port;

    public Legacy3PartEntity(BlockPos pos, BlockState state) {
        super(Legacy3Registration.LEGACY3_PART_ENTITY.get(), pos, state);
    }

    public void setCore(BlockPos core, boolean port) {
        this.core = core.immutable();
        this.port = port;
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
        BlockEntity core = this.port ? this.coreEntity() : null;
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Override
    @Nullable
    public IEnergyHandler getEnergyHandler() {
        return this.port && this.coreEntity() instanceof IEnergyHandler handler ? handler : null;
    }

    @Override
    @Nullable
    public IFluidUser getFluidCore() {
        return this.port && this.coreEntity() instanceof IFluidUser user ? user : null;
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("core")) this.core = BlockPos.of(tag.getLong("core"));
        this.port = tag.getBoolean("port");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (this.core != null) tag.putLong("core", this.core.asLong());
        tag.putBoolean("port", this.port);
    }
}
