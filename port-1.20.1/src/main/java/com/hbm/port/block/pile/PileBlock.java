package com.hbm.port.block.pile;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

final class PileBlock extends Block implements EntityBlock, ISpecialToolable {
    static final IntegerProperty ROLE = IntegerProperty.create("role", 0, 8);
    PileBlock() { super(PileRegistration.metal(15)); }
    static BlockState state(int role) { return PileRegistration.PILE.get().defaultBlockState().setValue(ROLE, role); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ROLE); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new PileEntity(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> type) {
        return l.isClientSide ? null : (level, pos, state, tile) -> ((PileEntity) tile).tick();
    }

    @Override public boolean onToolUse(Level l, Player player, BlockPos p, Direction side, float x, float y, float z, SpecialToolType tool) {
        if (tool != SpecialToolType.HAND_DRILL) return false;
        if (l.isClientSide) return true;
        if (l.getBlockState(p) == state(1)) return PileBrick.error(player, "Cannot intersect core", false);
        if (l.getBlockEntity(p) instanceof PileEntity e && e.controller() != null) return e.controller().drill(p, side.getOpposite(), player);
        return PileBrick.error(player, "No core found", false);
    }

    @Override public void onRemove(BlockState s, Level l, BlockPos p, BlockState next, boolean moved) {
        if (next.is(this)) return;
        PileEntity part = l.getBlockEntity(p) instanceof PileEntity e ? e : null;
        Simulation sim = part == null || l.isClientSide ? null : part.controller();
        super.onRemove(s, l, p, next, moved);
        if (sim != null) {
            if (part.sim != null) sim.ejectAll();
            else l.setBlockAndUpdate(part.core, PileRegistration.BRICK.get().defaultBlockState());
        }
        if (!l.isClientSide && next.isAir() && part != null && part.core != null && !Simulation.melting) {
            l.setBlockAndUpdate(p, PileRegistration.BRICK.get().defaultBlockState());
        }
    }
}
