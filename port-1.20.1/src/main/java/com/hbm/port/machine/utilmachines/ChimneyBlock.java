package com.hbm.port.machine.utilmachines;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.machine.MachineChimneyBrick}/{@code MachineChimneyIndustrial}: a
 * {@code BlockDummyable} with dimensions {@code {12, 0, 1, 1, 1, 1}} or {@code {22, 0, 1, 1, 1, 1}},
 * placement offset 1, hardness 5 and resistance 100.
 *
 * <p>The four horizontal neighbours of the core are the {@code getAllPorts} cells; the original
 * calls {@code makeExtra} on exactly those four, so they become fluid port proxies while the rest of
 * the 3 x 13 x 3 / 3 x 23 x 3 shell has no block entity. The stacks have no GUI.</p>
 */
public abstract class ChimneyBlock extends UtilMachineBlock {
    private final UtilMachineShape shape;
    private final Supplier<Block> parts;

    protected ChimneyBlock(Properties properties, UtilMachineShape shape, Supplier<Block> parts) {
        super(properties);
        this.shape = shape;
        this.parts = parts;
    }

    @Override public UtilMachineShape shape() { return this.shape; }
    @Override protected Block partBlock() { return this.parts.get(); }
    @Override protected boolean hasMenu() { return false; }

    @Override protected void createParts(Level level, BlockPos core, Direction facing) {
        for (BlockPos cell : this.shape.cells()) {
            if (cell.equals(BlockPos.ZERO)) continue;
            BlockState part = this.parts.get().defaultBlockState()
                    .setValue(ChimneyPartBlock.DX, this.shape.dx(cell))
                    .setValue(ChimneyPartBlock.DY, this.shape.dy(cell))
                    .setValue(ChimneyPartBlock.DZ, this.shape.dz(cell))
                    .setValue(ChimneyPartBlock.PORT, this.shape.isPort(cell));
            level.setBlock(core.offset(cell), part, 3);
        }
    }
}
