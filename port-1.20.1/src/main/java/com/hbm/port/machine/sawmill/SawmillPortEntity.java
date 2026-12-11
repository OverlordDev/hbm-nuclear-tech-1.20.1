package com.hbm.port.machine.sawmill;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Port of {@code TileEntityProxyCombo().inventory()} for the sawmill's extra dummy ports: the
 * four horizontal parts forward every capability query to the core block entity.
 */
public class SawmillPortEntity extends BlockEntity {
    public SawmillPortEntity(BlockPos pos, BlockState state) { super(SawmillRegistration.SAWMILL_PORT_ENTITY.get(), pos, state); }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && level != null && SawmillPartBlock.isPort(worldPosition, getBlockState())) {
            BlockPos core = SawmillPartBlock.core(worldPosition, getBlockState());
            if (level.hasChunkAt(core) && level.getBlockEntity(core) instanceof SawmillEntity sawmill) {
                return sawmill.getCapability(capability, side);
            }
        }
        return super.getCapability(capability, side);
    }
}
