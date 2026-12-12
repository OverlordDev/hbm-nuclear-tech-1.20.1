package com.hbm.port.machine.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** {@code TileEntityFoundryMold}: small (size 0) molds, two slots. */
public class FoundryMoldEntity extends FoundryCastingEntity {
    public FoundryMoldEntity(BlockPos pos, BlockState state) {
        super(FoundryRegistration.FOUNDRY_MOLD_ENTITY, pos, state, 2);
    }

    @Override public int getMoldSize() { return ItemMold.SMALL; }
}
