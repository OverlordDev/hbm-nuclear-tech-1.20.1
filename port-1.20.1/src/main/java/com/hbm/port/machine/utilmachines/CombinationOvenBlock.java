package com.hbm.port.machine.utilmachines;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.machine.FurnaceCombination}: a {@code BlockDummyable} with dimensions
 * {@code {1, 0, 1, 1, 1, 1}}, placement offset 1, hardness 5, resistance 10, Material.rock and the
 * {@code brick_light_alt} texture.
 *
 * <p>The sixteen {@code TilePortShapes.comboven} cells become {@link CombinationOvenPartBlock}s with
 * a port block entity, matching the original {@code TileEntityProxyCombo().inventory().fluid()}
 * upgrade; the remaining top centre shell has no block entity. The original has no TESR and no
 * particles beyond the client lava specks, which are not ported.</p>
 */
public class CombinationOvenBlock extends UtilMachineBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public CombinationOvenBlock(Properties properties) { super(properties); }

    @Override public UtilMachineShape shape() { return CombinationOvenLayout.SHAPE; }
    @Override protected Block partBlock() { return UtilMachinesRegistration.FURNACE_COMBINATION_PART.get(); }

    @Override @Nullable protected BlockEntity createCore(BlockPos pos, BlockState state) {
        return new CombinationOvenEntity(pos, state);
    }

    @Override protected void createParts(Level level, BlockPos core, Direction facing) {
        UtilMachineShape shape = this.shape();
        for (BlockPos cell : shape.cells()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockState part = UtilMachinesRegistration.FURNACE_COMBINATION_PART.get().defaultBlockState()
                    .setValue(CombinationOvenPartBlock.DX, shape.dx(cell))
                    .setValue(CombinationOvenPartBlock.DY, shape.dy(cell))
                    .setValue(CombinationOvenPartBlock.DZ, shape.dz(cell))
                    .setValue(CombinationOvenPartBlock.PORT, shape.isPort(cell));
            level.setBlock(core.offset(cell), part, 3);
        }
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                UtilMachinesRegistration.FURNACE_COMBINATION_ENTITY.get(), CombinationOvenEntity::serverTick);
    }
}
