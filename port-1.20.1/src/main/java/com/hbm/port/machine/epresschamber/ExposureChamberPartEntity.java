package com.hbm.port.machine.epresschamber;

import com.hbm.port.api.energy.IEnergyHandler;
import com.hbm.port.energy.IEnergyProxy;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * The {@code TileEntityProxyCombo().inventory().power()} of one exposure chamber shell: the item
 * handler capability is forwarded verbatim, and {@link IEnergyProxy} resolves the energy node to the
 * core so the whole hull counts as one machine per net.
 */
public class ExposureChamberPartEntity extends BlockEntity implements IEnergyProxy {
    public ExposureChamberPartEntity(BlockPos pos, BlockState state) {
        super(EPressChamberRegistration.EXPOSURE_CHAMBER_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Override @Nullable public IEnergyHandler getEnergyHandler() {
        return this.core() instanceof ExposureChamberEntity chamber ? chamber : null;
    }

    @Nullable private BlockEntity core() {
        if (this.level == null) return null;
        BlockPos core = ExposureChamberPartBlock.coreOf(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }
}
