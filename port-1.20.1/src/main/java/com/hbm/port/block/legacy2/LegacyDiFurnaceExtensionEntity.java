package com.hbm.port.block.legacy2;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Port of the inventory/fluid proxy in {@code TileEntityProxyCombo().inventory().fluid()} used
 * by {@code MachineDiFurnaceExtension}. The core is resolved one block below on every query.
 * Only the item handler capability exists on the original core; the fluid side exposed an empty
 * tank array, so there is nothing to proxy for fluids.
 */
public class LegacyDiFurnaceExtensionEntity extends BlockEntity {
    public LegacyDiFurnaceExtensionEntity(BlockPos pos, BlockState state) {
        super(Legacy2Registration.DIFURNACE_EXTENSION_ENTITY.get(), pos, state);
    }

    @Nullable public LegacyDiFurnaceEntity getCore() {
        return level != null && level.getBlockEntity(worldPosition.below()) instanceof LegacyDiFurnaceEntity furnace ? furnace : null;
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        LegacyDiFurnaceEntity core = getCore();
        if (core != null) {
            LazyOptional<T> optional = core.getCapability(capability, side);
            if (optional.isPresent()) return optional;
        }
        return super.getCapability(capability, side);
    }
}
