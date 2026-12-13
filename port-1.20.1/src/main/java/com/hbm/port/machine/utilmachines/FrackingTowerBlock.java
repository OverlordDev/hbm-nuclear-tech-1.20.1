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
 * Port of {@code com.hbm.blocks.machine.MachineFrackingTower}: a {@code BlockDummyable} with
 * dimensions {@code {3, 0, 0, 0, 0, 0}}, placement offset 0, hardness 5, resistance 20, Material.iron
 * and the {@code block_steel} texture. The 445-cell footprint is documented on
 * {@link FrackingTowerLayout}.
 *
 * <p>The block adds five boxes on top of the core column, so the shell count is 444. Only the core
 * carries a port in the original ({@code getAllPorts} returns the single {@code {0, 0, 0}} entry
 * with its four horizontals), so the shells have no block entity at all.</p>
 */
public class FrackingTowerBlock extends UtilMachineBlock {
    public FrackingTowerBlock(Properties properties) { super(properties); }

    @Override public UtilMachineShape shape() { return FrackingTowerLayout.SHAPE; }
    @Override protected Block partBlock() { return UtilMachinesRegistration.MACHINE_FRACKING_TOWER_PART.get(); }

    @Override @Nullable protected BlockEntity createCore(BlockPos pos, BlockState state) {
        return new FrackingTowerEntity(pos, state);
    }

    @Override protected void createParts(Level level, BlockPos core, Direction facing) {
        UtilMachineShape shape = this.shape();
        for (BlockPos cell : shape.cells()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockState part = UtilMachinesRegistration.MACHINE_FRACKING_TOWER_PART.get().defaultBlockState()
                    .setValue(FrackingTowerPartBlock.DX, shape.dx(cell))
                    .setValue(FrackingTowerPartBlock.DY, shape.dy(cell))
                    .setValue(FrackingTowerPartBlock.DZ, shape.dz(cell));
            level.setBlock(core.offset(cell), part, 3);
        }
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                UtilMachinesRegistration.MACHINE_FRACKING_TOWER_ENTITY.get(), FrackingTowerEntity::serverTick);
    }
}
