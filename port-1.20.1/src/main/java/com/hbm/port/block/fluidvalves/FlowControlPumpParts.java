package com.hbm.port.block.fluidvalves;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Placement, removal and dismantling helpers of the 3 x 1 x 1 flow control pump. */
public final class FlowControlPumpParts {
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    private FlowControlPumpParts() { }

    /** Fills the two cells along the facing axis with invisible part blocks. */
    public static void placeParts(Level level, BlockPos core, BlockState coreState) {
        Direction facing = coreState.getValue(FlowControlPumpBlock.FACING);
        BlockState out = FluidValvesRegistration.FLOW_CONTROL_PUMP_PART.get().defaultBlockState()
                .setValue(FlowControlPumpPartBlock.FACING, facing).setValue(FlowControlPumpPartBlock.OUT, true);
        BlockState in = FluidValvesRegistration.FLOW_CONTROL_PUMP_PART.get().defaultBlockState()
                .setValue(FlowControlPumpPartBlock.FACING, facing).setValue(FlowControlPumpPartBlock.OUT, false);
        level.setBlock(core.relative(facing), out, 3);
        level.setBlock(core.relative(facing.getOpposite()), in, 3);
    }

    /** Removes both part cells belonging to the core, without touching foreign blocks. */
    public static void removeParts(Level level, BlockPos core, BlockState coreState) {
        Direction facing = coreState.getValue(FlowControlPumpBlock.FACING);
        removePart(level, core, core.relative(facing));
        removePart(level, core, core.relative(facing.getOpposite()));
    }

    private static void removePart(Level level, BlockPos core, BlockPos partPos) {
        BlockState state = level.getBlockState(partPos);
        if (state.is(FluidValvesRegistration.FLOW_CONTROL_PUMP_PART.get())
                && FlowControlPumpPartBlock.corePos(partPos, state).equals(core)) {
            level.removeBlock(partPos, false);
        }
    }

    /**
     * Called when one of the part cells is broken: removes the other cell and the core with its
     * loot (self drop). The re-entrancy guard keeps the nested part removal from recursing.
     */
    public static void dismantle(Level level, BlockPos core) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = level.getBlockState(core);
            if (coreState.is(FluidValvesRegistration.FLOW_CONTROL_PUMP.get())) {
                removeParts(level, core, coreState);
                level.destroyBlock(core, true);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
