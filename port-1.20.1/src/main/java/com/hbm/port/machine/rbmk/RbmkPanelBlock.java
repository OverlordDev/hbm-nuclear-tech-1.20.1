package com.hbm.port.machine.rbmk;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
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
 * One block class for the ten control/monitoring panels. The original used three families
 * ({@code RBMKConsole}/{@code RBMKCraneConsole} multiblocks and {@code RBMKMiniPanelBase}
 * half-depth panels); stage 2a collapses all of them to single blocks with a static cube model.
 *
 * <p>The original orientation was block metadata 2..5, set from the placer's yaw; the panel
 * hit test for levers and keypads reads that metadata. Here the same value is a
 * {@link #FACING} block-state property. There is no screwdriver item in the port, so
 * shift-right-click replaces the original screwdriver action: it rotates the console/display/
 * crane console, and opens the configuration GUI of the graph/gauge/indicator/numitron/lever/
 * keypad panels.</p>
 */
public class RbmkPanelBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return this.kind == RbmkPanelKind.CRANE ? net.minecraft.world.phys.shapes.Shapes.empty() : super.getOcclusionShape(state, level, pos);
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private final RbmkPanelKind kind;

    public RbmkPanelBlock(Properties properties, RbmkPanelKind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public RbmkPanelKind getKind() {
        return this.kind;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (this.kind) {
            case CONSOLE -> new RbmkConsoleEntity(pos, state);
            case CRANE -> new RbmkCraneConsoleEntity(pos, state);
            case DISPLAY -> new RbmkDisplayEntity(pos, state);
            case GRAPH -> new RbmkGraphEntity(pos, state);
            case GAUGE -> new RbmkGaugeEntity(pos, state);
            case INDICATOR -> new RbmkIndicatorEntity(pos, state);
            case NUMITRON -> new RbmkNumitronEntity(pos, state);
            case LEVER -> new RbmkLeverEntity(pos, state);
            case KEYPAD -> new RbmkKeyPadEntity(pos, state);
            case TERMINAL -> new RbmkTerminalEntity(pos, state);
        };
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (blockEntity instanceof RbmkPanelEntity panel) panel.serverTick();
        };
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RbmkPanelEntity panel) panel.onPlaced();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof RbmkPanelEntity panel) {
            boolean sneak = player.isShiftKeyDown();
            if (sneak && (this.kind == RbmkPanelKind.CONSOLE || this.kind == RbmkPanelKind.DISPLAY
                    || this.kind == RbmkPanelKind.CRANE)) {
                if (!level.isClientSide) panel.rotatePanel();
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!level.isClientSide && (this.kind == RbmkPanelKind.LEVER || this.kind == RbmkPanelKind.KEYPAD)
                    && !sneak) {
                int index = this.hitIndex(state, pos, hit);
                if (index >= 0) panel.handleButton(player, index);
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            if (!level.isClientSide && this.kind.hasGui()) {
                if (this.kind == RbmkPanelKind.CONSOLE) com.hbm.port.entity.mob2.Mob2Hooks.markFBI(player);
                net.minecraft.server.level.ServerPlayer server = (net.minecraft.server.level.ServerPlayer) player;
                net.minecraftforge.network.NetworkHooks.openScreen(server, panel, buffer -> {
                    buffer.writeBlockPos(pos);
                    buffer.writeByte(this.kind.ordinal());
                });
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    /** Original {@code RBMKLever}/{@code RBMKKeyPad} hit-splitting, in 1.20 local hit coordinates. */
    private int hitIndex(BlockState state, BlockPos pos, BlockHitResult hit) {
        if (!hit.getDirection().getAxis().isHorizontal()) return -1;
        double lx = hit.getLocation().x - pos.getX();
        double ly = hit.getLocation().y - pos.getY();
        double lz = hit.getLocation().z - pos.getZ();
        int index = 0;
        Direction facing = state.getValue(FACING);
        if (facing == Direction.NORTH && lx < 0.5D) index = 1;
        if (facing == Direction.SOUTH && lx > 0.5D) index = 1;
        if (facing == Direction.WEST && lz > 0.5D) index = 1;
        if (facing == Direction.EAST && lz < 0.5D) index = 1;
        if (this.kind == RbmkPanelKind.KEYPAD && ly < 0.5D) index += 2;
        return index;
    }
}
