package com.hbm.port.machine.battery;

import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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

import java.util.List;

/**
 * Port of {@code com.hbm.blocks.machine.MachineBattery}: one block class parameterised by capacity,
 * used by {@code machine_battery} (1,000,000), {@code machine_battery_potato} (10,000),
 * {@code machine_lithium_battery} (50,000,000), {@code machine_schrabidium_battery}
 * (25,000,000,000) and {@code machine_dineutronium_battery} (1,000,000,000,000).
 *
 * <p>1.7.10 stored the facing in the block metadata (2..5, one icon per side); 1.20.1 uses a
 * {@link #FACING} property. The original top/bottom used the {@code battery_top} icon for every
 * variant, so {@link #getRenderShape} stays a normal model and the per-variant textures live in the
 * block models.</p>
 */
public class BatteryBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final long capacity;

    public BatteryBlock(long capacity, Properties properties) {
        super(properties);
        this.capacity = capacity;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** {@code MachineBattery.maxPower}. */
    public long capacity() { return this.capacity; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Original {@code onBlockPlacedBy} yaw table: the front faces the player. */
    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BatteryEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, BatteryRegistration.BATTERY_ENTITY.get(), BatteryEntity::serverTick);
    }

    /** Original {@code onBlockActivated}: sneaking does nothing, otherwise the GUI opens. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BatteryEntity battery) player.openMenu(battery);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Original {@code breakBlock}: the two slots are dumped. */
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof BatteryEntity battery) {
                Containers.dropContents(level, pos, battery);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BatteryEntity battery ? battery.getComparatorPower() : 0;
    }

    /** {@code MachineBattery.addInformation}: capacity, charge and discharge speed. */
    public static class Item extends net.minecraft.world.item.BlockItem {
        public Item(Block block, Properties properties) { super(block, properties); }

        @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            if (!(this.getBlock() instanceof BatteryBlock battery)) return;
            long capacity = battery.capacity();
            tooltip.add(Component.literal("Stores up to " + BatteryFormat.shortNumber(capacity) + "HE")
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("Charge speed: " + BatteryFormat.shortNumber(capacity / 200L) + "HE")
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("Discharge speed: " + BatteryFormat.shortNumber(capacity / 600L) + "HE")
                    .withStyle(ChatFormatting.GOLD));
        }
    }
}
