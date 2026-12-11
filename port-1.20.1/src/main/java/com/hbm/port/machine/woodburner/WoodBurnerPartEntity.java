package com.hbm.port.machine.woodburner;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Port of {@code TileEntityProxyCombo().inventory()} for the eight dummy blocks of the wood
 * burner: item capability queries are forwarded to the core, like the steel furnace proxies.
 * The power and fluid parts of the two extra ports have no capability to forward in the port yet.
 */
public class WoodBurnerPartEntity extends BlockEntity {
    public WoodBurnerPartEntity(BlockPos pos, BlockState state) { super(WoodBurnerRegistration.WOOD_BURNER_PART_ENTITY.get(), pos, state); }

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
