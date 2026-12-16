package com.hbm.port.block.fluidvalves;

import com.hbm.port.sound.HbmSounds;
import com.hbm.port.sound.LoopAudio;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
 * Port of {@code com.hbm.blocks.network.FluidValve}: a full-cube manual valve (metadata 0 off,
 * 1 on). Right click without sneaking toggles the state and plays {@code hbm:block.reactorStart}
 * at pitch 1.0 (opening) or 0.85 (closing). The off/on textures are the original
 * {@code fluid_valve_off}/{@code fluid_valve_on} icons. Holding the fluid identifier applies the
 * original {@code FluidDuctBase.handleActivation} rules instead of toggling.
 */
public class FluidValveBlock extends BaseEntityBlock {
    public FluidValveBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FluidValves.OPEN, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FluidValves.OPEN);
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

    /** {@code FluidValve.onBlockActivated}: client always accepts; server identifier first, then toggle. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (FluidValves.handleIdentifier(level, pos, player, player.getItemInHand(hand))) return InteractionResult.CONSUME;
        if (!player.isShiftKeyDown()) {
            boolean open = !state.getValue(FluidValves.OPEN);
            level.setBlock(pos, state.setValue(FluidValves.OPEN, open), 2);
            HbmSounds.play(level, pos.getX(), pos.getY(), pos.getZ(), "block.reactorStart", 1.0F, LoopAudio.valvePitch(open));
            if (level.getBlockEntity(pos) instanceof FluidValveEntity valve) valve.updateState();
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }
}
