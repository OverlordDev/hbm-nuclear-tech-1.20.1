package com.hbm.port.machine.woodburner;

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
 * Port of {@code TileEntityProxyCombo} for the eight dummy blocks of the wood burner: item
 * capability queries are forwarded to the core, and {@link IEnergyProxy} resolves the core for
 * the power network so the two ports do not double-count the generator.
 */
public class WoodBurnerPartEntity extends BlockEntity implements IEnergyProxy {
    public WoodBurnerPartEntity(BlockPos pos, BlockState state) { super(WoodBurnerRegistration.WOOD_BURNER_PART_ENTITY.get(), pos, state); }

    /** Port of the power part of the original {@code TileEntityProxyCombo}: the core is the provider. */
    @Override public IEnergyHandler getEnergyHandler() {
        if (level != null && getBlockState().getBlock() instanceof WoodBurnerPartBlock) {
            BlockPos core = WoodBurnerPartBlock.core(worldPosition, getBlockState());
            if (level.hasChunkAt(core) && level.getBlockEntity(core) instanceof WoodBurnerEntity burner) return burner;
        }
        return null;
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && level != null && getBlockState().getBlock() instanceof WoodBurnerPartBlock) {
            BlockPos core = WoodBurnerPartBlock.core(worldPosition, getBlockState());
            if (level.hasChunkAt(core) && level.getBlockEntity(core) instanceof WoodBurnerEntity burner) {
                return burner.getCapability(capability, side);
            }
        }
        return super.getCapability(capability, side);
    }
}
