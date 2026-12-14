package com.hbm.port.machine.epresschamber;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

/**
 * The {@code TileEntityProxyCombo(true, false, false)} of the two press shells: the item handler
 * capability is forwarded verbatim to the core, so automation can reach the stamp, input and output
 * slots through any shell face and through the core, exactly like the original inventory proxy.
 * Power is not proxied, like the original {@code (true, false, false)} arguments.
 */
public class EPressPartEntity extends BlockEntity {
    public EPressPartEntity(BlockPos pos, BlockState state) {
        super(EPressChamberRegistration.EPRESS_PART_ENTITY.get(), pos, state);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        BlockEntity core = this.core();
        if (!this.remove && core != null) return core.getCapability(capability, side);
        return super.getCapability(capability, side);
    }

    @Nullable private BlockEntity core() {
        if (this.level == null) return null;
        BlockPos core = EPressPartBlock.coreOf(this.worldPosition, this.getBlockState());
        return this.level.hasChunkAt(core) ? this.level.getBlockEntity(core) : null;
    }
}
