package com.hbm.port.machine.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityFusionTorusStruct}: once every 20 ticks it checks the component shell
 * and converts itself into the vessel controller.
 */
public class FusionStructCoreEntity extends BlockEntity {
    public FusionStructCoreEntity(BlockPos pos, BlockState state) {
        super(FusionRegistration.STRUCT_TORUS_CORE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionStructCoreEntity core) {
        core.tick();
    }

    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        if (this.level.getGameTime() % 20 != 0) return;
        FusionTorusBlock.assembleFromComponents(this.level, this.worldPosition);
    }
}
