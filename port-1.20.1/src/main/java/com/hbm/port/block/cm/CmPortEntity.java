package com.hbm.port.block.cm;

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
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Port of the tile entity {@code BlockCMPort} creates:
 * {@code new TileEntityProxyCombo().inventory().power().fluid()}.
 *
 * <p>{@code TileEntityProxyBase.getTE()} only falls back to {@code BlockDummyable.findCore} and
 * {@code IProxyController.getCore}; {@code BlockCMPort} implements neither, so the only link is
 * {@code cachedPosition}. {@code TileEntityCustomMachine.checkStructure()} writes it as
 * {@code proxy.cachedPosition = corePos; proxy.markDirty();} for every component whose tile entity
 * is a {@code TileEntityProxyBase}. A link that points at air or at another proxy is cleared and
 * marked dirty on lookup, exactly like the original.</p>
 *
 * <p>NBT keys are {@code inv}, {@code power}, {@code conductor}, {@code fluid}, {@code metal},
 * {@code heat} and, only while linked, {@code hasPos}, {@code pX}, {@code pY}, {@code pZ}. The
 * OpenComputers-only {@code ocname} string is not ported.</p>
 */
public class CmPortEntity extends BlockEntity implements IEnergyProxy, IFluidProxy {
    public BlockPos cachedPosition;
    public boolean inventory = true;
    public boolean power = true;
    public boolean conductor = false;
    public boolean fluid = true;
    public boolean moltenMetal = false;
    public boolean heat = false;

    public CmPortEntity(BlockPos pos, BlockState state) {
        super(CustomMachineRegistration.CM_PORT_ENTITY.get(), pos, state);
    }

    /** TileEntityProxyBase.getTE() for BlockCMPort; only cachedPosition can resolve a core. */
    @Nullable
    public BlockEntity getCore() {
        if (this.level == null) return null;
        if (this.cachedPosition != null) {
            BlockEntity te = this.level.hasChunkAt(this.cachedPosition) ? this.level.getBlockEntity(this.cachedPosition) : null;
            if (te != null && !(te instanceof CmPortEntity)) return te;
            this.cachedPosition = null;
            this.setChanged();
        }
        return null;
    }

    /** TileEntityProxyCombo energy delegation: only when the power flag is set and the core is an energy handler. */
    @Override
    @Nullable
    public IEnergyHandler getEnergyHandler() {
        return this.power && this.getCore() instanceof IEnergyHandler handler ? handler : null;
    }

    /** TileEntityProxyCombo fluid delegation: only when the fluid flag is set and the core is a fluid user. */
    @Override
    @Nullable
    public IFluidUser getFluidCore() {
        return this.fluid && this.getCore() instanceof IFluidUser user ? user : null;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.remove ? null : this.getCore();
        if (core == null) return super.getCapability(capability, side);
        boolean allowed = capability == ForgeCapabilities.ITEM_HANDLER ? this.inventory
                : capability == ForgeCapabilities.ENERGY ? this.power
                : capability == ForgeCapabilities.FLUID_HANDLER ? this.fluid
                : this.inventory || this.power || this.fluid || this.conductor || this.heat || this.moltenMetal;
        return allowed ? core.getCapability(capability, side) : super.getCapability(capability, side);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("inv", this.inventory);
        tag.putBoolean("power", this.power);
        tag.putBoolean("conductor", this.conductor);
        tag.putBoolean("fluid", this.fluid);
        tag.putBoolean("metal", this.moltenMetal);
        tag.putBoolean("heat", this.heat);
        if (this.cachedPosition != null) {
            tag.putBoolean("hasPos", true);
            tag.putInt("pX", this.cachedPosition.getX());
            tag.putInt("pY", this.cachedPosition.getY());
            tag.putInt("pZ", this.cachedPosition.getZ());
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.inventory = tag.getBoolean("inv");
        this.power = tag.getBoolean("power");
        this.conductor = tag.getBoolean("conductor");
        this.fluid = tag.getBoolean("fluid");
        this.moltenMetal = tag.getBoolean("metal");
        this.heat = tag.getBoolean("heat");
        this.cachedPosition = tag.getBoolean("hasPos") ? new BlockPos(tag.getInt("pX"), tag.getInt("pY"), tag.getInt("pZ")) : null;
    }
}
