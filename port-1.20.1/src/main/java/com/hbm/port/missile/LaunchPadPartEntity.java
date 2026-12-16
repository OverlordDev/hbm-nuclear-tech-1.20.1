package com.hbm.port.missile;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of the {@code TileEntityProxyCombo().inventory().power().fluid()} corner cells of the
 * original launch pad, on the shared {@link DummyProxyEntity} layer ({@code dummyable3}): the
 * flags gate item/power/fluid delegation, and both nodespaces resolve this part to the core
 * through the metadata walk, so every side of a corner cell behaves like the original proxy.
 * The four edge cells carry no entity, exactly like the original.
 */
public class LaunchPadPartEntity extends DummyProxyEntity {
    public LaunchPadPartEntity(BlockPos pos, BlockState state) {
        super(MissileRegistration.LAUNCH_PAD_PART_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }
}
