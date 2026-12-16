package com.hbm.port.block.fluidvalves;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.sound.LoopAudio;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.network.FluidSwitch}: the redstone-controlled fluid valve. It
 * shares {@link FluidValveEntity} with the manual valve, opens when
 * {@code isBlockIndirectlyGettingPowered} is true ({@code Level.hasNeighborSignal}) and plays
 * {@code hbm:block.reactorStart} at pitch 1.0 on rising and 0.85 on falling edges. Right click
 * only runs the identifier handling, like the inherited {@code FluidDuctBase.onBlockActivated}.
 */
public class FluidSwitchBlock extends BaseEntityBlock {
    public FluidSwitchBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FluidValves.OPEN, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FluidValves.OPEN);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FluidValves.OPEN,
                context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidValveEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, FluidValvesRegistration.FLUID_VALVE_ENTITY.get(), FluidValveEntity::serverTick);
    }

    /** {@code FluidSwitch.onNeighborBlockChange}. */
    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide) return;
        boolean on = level.hasNeighborSignal(pos);
        boolean wasOpen = state.getValue(FluidValves.OPEN);
        if (on == wasOpen) return;
        level.setBlock(pos, state.setValue(FluidValves.OPEN, on), 2);
        HbmSounds.play(level, pos.getX(), pos.getY(), pos.getZ(), "block.reactorStart", 1.0F, LoopAudio.valvePitch(on));
        if (level.getBlockEntity(pos) instanceof FluidValveEntity valve) valve.updateState();
    }

    /** Inherited {@code FluidDuctBase.onBlockActivated}: identifier only, never toggles. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (FluidValves.handleIdentifier(level, pos, player, player.getItemInHand(hand))) return InteractionResult.CONSUME;
        return InteractionResult.PASS;
    }
}
