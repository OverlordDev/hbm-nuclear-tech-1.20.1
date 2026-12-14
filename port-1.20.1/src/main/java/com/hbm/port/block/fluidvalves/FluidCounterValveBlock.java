package com.hbm.port.block.fluidvalves;

import com.hbm.port.machine.storage.ItemFluidIdentifier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * Port of {@code com.hbm.blocks.network.FluidCounterValve}: a full-cube valve with the original
 * {@code fluid_counter_valve_off}/{@code fluid_counter_valve_on} textures. The original block
 * only handled the fluid identifier on right click; opening/closing went through OpenComputers or
 * Redstone-over-Radio {@code setState}. Neither exists in the port, so a plain right click without
 * an identifier toggles {@link FluidCounterValveEntity#setState(int)} as a documented deviation.
 */
public class FluidCounterValveBlock extends BaseEntityBlock {
    public FluidCounterValveBlock(Properties properties) {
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
        return new FluidCounterValveEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, FluidValvesRegistration.FLUID_COUNTER_VALVE_ENTITY.get(), FluidCounterValveEntity::serverTick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof ItemFluidIdentifier) {
            return FluidValves.handleIdentifier(level, pos, player, held) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.getBlockEntity(pos) instanceof FluidCounterValveEntity valve) {
            valve.setState(valve.isOpen() ? 0 : 1);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }
}
