package com.hbm.port.machine.converters;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineDrain}: {@code Material.iron}, hardness 5,
 * resistance 10, the {@code concrete} texture, no GUI.
 *
 * <p>The original is a {@code BlockDummyable} whose {@code getDimensions()} is
 * {@code {0, 0, 2, 0, 0, 0}} and whose {@code getOffset()} is 0, i.e. a one-block core with two
 * invisible dummy cells behind it. Those dummy cells are purely visual and carry no ports, so the
 * port keeps the core as a single block with the same four horizontal facings and the same pipe
 * direction; the two dummy cells are a documented deviation. Right-clicking with a fluid identifier
 * sets the tank type without sneaking, exactly like the original {@code onBlockActivated}.</p>
 */
public class MachineDrainBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public MachineDrainBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineDrainEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                ConverterRegistration.MACHINE_DRAIN_ENTITY.get(), MachineDrainEntity::serverTick);
    }

    /** {@code MachineDrain.onBlockActivated}: identifier in, no sneaking, no GUI. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;

        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof ItemFluidIdentifier)) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof MachineDrainEntity drain)) return InteractionResult.PASS;

        HbmFluid type = ItemFluidIdentifier.getPrimary(held);
        drain.tank.setTankType(type);
        drain.setChanged();
        player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!")
                .withStyle(ChatFormatting.YELLOW), false);
        return InteractionResult.CONSUME;
    }
}
