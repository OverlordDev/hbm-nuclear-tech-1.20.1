package com.hbm.port.block.signals;

import com.hbm.port.block.signals.SignalsRegistration.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

public final class RadioTorch extends Block implements EntityBlock {
    static final DirectionProperty FACE = BlockStateProperties.FACING;
    static final BooleanProperty LIT = BlockStateProperties.LIT;
    final Kind kind;

    RadioTorch(Kind kind) {
        super(Properties.of().strength(0.1F, 10F).noCollission().noOcclusion());
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(FACE, Direction.UP).setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACE, LIT); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACE, context.getClickedFace()); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new RadioEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != kind.type.get() ? null : (world, pos, s, tile) -> ((RadioEntity) tile).tick();
    }

    @Override public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction d = s.getValue(FACE);
        return box(d.getStepX() == 1 ? 0 : 6, d.getStepY() == 1 ? 0 : 6, d.getStepZ() == 1 ? 0 : 6,
                d.getStepX() == -1 ? 16 : 10, d.getStepY() == -1 ? 16 : 10, d.getStepZ() == -1 ? 16 : 10);
    }

    @Override public boolean canSurvive(BlockState s, LevelReader level, BlockPos pos) {
        Direction face = s.getValue(FACE);
        BlockPos base = pos.relative(face.getOpposite());
        BlockState support = level.getBlockState(base);
        BlockEntity tile = level.getBlockEntity(base);
        boolean solid = support.isFaceSturdy(level, base, face) || support.isSolidRender(level, base);
        return switch (kind) {
            case READER -> RadioEndpoint.reader(tile) != null;
            case CONTROLLER -> RadioEndpoint.controller(tile) != null;
            case COUNTER -> solid || RadioEntity.inventory(tile) != null;
            case RELAY -> solid;
            default -> solid || support.hasAnalogOutputSignal() || support.isSignalSource();
        };
    }

    @Override public void neighborChanged(BlockState s, Level level, BlockPos pos, Block b, BlockPos from, boolean moving) {
        if (!level.isClientSide && !canSurvive(s, level, pos)) level.destroyBlock(pos, true);
    }

    @Override public boolean isSignalSource(BlockState state) { return kind == Kind.RECEIVER || kind == Kind.LOGIC; }
    @Override public int getSignal(BlockState s, BlockGetter level, BlockPos pos, Direction side) {
        return isSignalSource(s) && level.getBlockEntity(pos) instanceof RadioEntity radio ? radio.signal : 0;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof RadioEntity radio) {
            NetworkHooks.openScreen(server, radio, buf -> buf.writeBlockPos(pos).writeNbt(radio.saveWithoutMetadata()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
