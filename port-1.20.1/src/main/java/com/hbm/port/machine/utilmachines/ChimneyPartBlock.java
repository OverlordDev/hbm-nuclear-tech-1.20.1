package com.hbm.port.machine.utilmachines;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * One of the 116 / 206 invisible shells of a smokestack. The four core neighbours are the original
 * {@code makeExtra} cells and carry a {@link ChimneyPartEntity}; every other shell has no block
 * entity. The two stacks share this block class and one block entity type, distinguished by the
 * {@code industrial} flag the registration passes in.
 */
public class ChimneyPartBlock extends UtilMachinePartBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, ChimneyLayout.RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 22);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, ChimneyLayout.RADIUS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    private final boolean industrial;

    public ChimneyPartBlock(Properties properties, boolean industrial) {
        super(properties);
        this.industrial = industrial;
        registerDefaultState(stateDefinition.any().setValue(DX, ChimneyLayout.RADIUS)
                .setValue(DY, 0).setValue(DZ, ChimneyLayout.RADIUS).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public UtilMachineShape shape() { return this.industrial ? ChimneyLayout.INDUSTRIAL : ChimneyLayout.BRICK; }
    @Override public Block coreBlock() {
        return this.industrial ? UtilMachinesRegistration.CHIMNEY_INDUSTRIAL.get() : UtilMachinesRegistration.CHIMNEY_BRICK.get();
    }
    @Override protected boolean isPort(BlockState state) { return state.getValue(PORT); }
    @Override protected boolean hasMenu() { return false; }

    @Override protected BlockEntity createPortEntity(BlockPos pos, BlockState state) {
        return new ChimneyPartEntity(pos, state);
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) {
        return pos.offset(ChimneyLayout.RADIUS - state.getValue(DX), -state.getValue(DY),
                ChimneyLayout.RADIUS - state.getValue(DZ));
    }
}
