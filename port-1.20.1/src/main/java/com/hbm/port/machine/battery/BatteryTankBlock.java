package com.hbm.port.machine.battery;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineBigAssTank9000}: the 5 x 5 x 3 core with the two
 * 3 x 3 x 5 side wings of the original extra fill passes. {@code ModBlocks.machine_bat9000} is
 * Material.iron, hardness 5, resistance 10 and uses the {@code block_steel} texture.
 *
 * <p>The 1.7.10 block used the big-ass tank TESR; the port renders the steel cube and keeps the
 * original barrel GUI, modes and 2,048,000 mB tank.</p>
 */
public class BatteryTankBlock extends BatteryMultiblockBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }


    public BatteryTankBlock(Properties properties) {
        super(BatteryLayout.Kind.TANK, properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BatteryTankEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, BatteryRegistration.BATTERY_TANK_ENTITY.get(), BatteryTankEntity::serverTick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BatteryTankEntity tank) {
            ItemStack held = player.getItemInHand(hand);
            return tank.use(player, held);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BatteryTankEntity tank ? tank.getComparatorPower() : 0;
    }
}
