package com.hbm.port.block.pa;

import com.hbm.port.block.pa.PARegistration.Kind;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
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
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

public final class PABlock extends BaseEntityBlock implements ISpecialToolable {
    // A distinct property prevents the generic screwdriver fallback rotating just the core.
    static final DirectionProperty FACING = DirectionProperty.create("pa_facing", Direction.Plane.HORIZONTAL);
    static final BooleanProperty WINDOW = BooleanProperty.create("window");
    final Kind kind;

    static Properties properties() {
        return Properties.of().strength(5, 10).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops();
    }

    PABlock(Kind kind) {
        super(properties());
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WINDOW, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, WINDOW); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PAEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, kind.entity.get(), (world, pos, s, tile) -> tile.tick());
    }

    Iterable<BlockPos> cells(BlockPos pos, Direction facing) {
        BlockPos extent = BlockPos.ZERO.relative(facing.getClockWise(), kind.length).relative(facing, kind.radius).above(kind.radius);
        return BlockPos.betweenClosed(pos.subtract(extent), pos.offset(extent));
    }

    static int project(BlockPos d, Direction axis) { return d.getX() * axis.getStepX() + d.getZ() * axis.getStepZ(); }

    // Local x follows ForgeDirection.getRotation(UP), local z follows the machine facing.
    boolean port(int x, int y, int z) {
        return switch (kind) {
            case SOURCE -> x == 4 && y == 0 && z == 0 || x % 2 == 0 && Math.abs(x) <= 2 && y <= 0 && Math.abs(z) - y == 1;
            case DETECTOR -> x == -4 && Math.abs(y) + Math.abs(z) <= 1;
            case DIPOLE -> y != 0 && Math.abs(x) + Math.abs(z) == 1;
            case QUADRUPOLE -> x == 0 && Math.abs(y) + Math.abs(z) == 1;
            case RFC -> y != 0 && z == 0 && x % 3 == 0;
            case BEAMLINE -> false;
        };
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        Level level = context.getLevel();
        for (BlockPos p : cells(context.getClickedPos(), facing)) {
            if (!level.isInWorldBounds(p) || !level.hasChunkAt(p) || !level.getBlockState(p).canBeReplaced(context)) return null;
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        for (BlockPos p : cells(pos, facing)) {
            if (p.equals(pos)) continue;
            BlockPos d = p.subtract(pos);
            boolean port = port(project(d, facing.getClockWise()), d.getY(), project(d, facing));
            level.setBlock(p.immutable(), PARegistration.PART.get().defaultBlockState().setValue(PAPart.X, d.getX() + 4)
                    .setValue(PAPart.Y, d.getY() + 2).setValue(PAPart.Z, d.getZ() + 4).setValue(PAPart.PORT, port), 3);
        }
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (next.is(this)) return;
        if (!level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof PAEntity tile) Containers.dropContents(level, pos, tile.items);
            for (BlockPos p : cells(pos, state.getValue(FACING))) {
                BlockState part = level.getBlockState(p);
                if (part.is(PARegistration.PART.get()) && PAPart.core(p, part).equals(pos)) level.removeBlock(p.immutable(), false);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    static PAEntity resolve(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof PAPart) pos = PAPart.core(pos, state);
        return level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof PAEntity tile ? tile : null;
    }

    static InteractionResult open(Level level, BlockPos pos, Player player) {
        PAEntity tile = resolve(level, pos);
        if (tile == null || tile.kind == Kind.BEAMLINE || player.isShiftKeyDown()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) NetworkHooks.openScreen(server, tile, tile.getBlockPos());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    static boolean toggle(Level level, BlockPos pos, SpecialToolType tool) {
        PAEntity tile = resolve(level, pos);
        if (tool != SpecialToolType.SCREWDRIVER || tile == null || tile.kind != Kind.BEAMLINE) return false;
        if (!level.isClientSide) {
            tile.window = !tile.window;
            level.setBlockAndUpdate(tile.getBlockPos(), tile.getBlockState().setValue(WINDOW, tile.window));
            tile.setChanged();
        }
        return true;
    }

    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
        return toggle(level, pos, tool);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return open(level, pos, player);
    }
}

final class PAPart extends BaseEntityBlock implements ISpecialToolable {
    static final IntegerProperty X = IntegerProperty.create("dx", 0, 8);
    static final IntegerProperty Y = IntegerProperty.create("dy", 0, 4);
    static final IntegerProperty Z = IntegerProperty.create("dz", 0, 8);
    static final BooleanProperty PORT = BooleanProperty.create("port");

    PAPart() { super(PABlock.properties().noLootTable()); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(X, Y, Z, PORT); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return state.getValue(PORT) ? new PAPort(pos, state) : null; }
    static BlockPos core(BlockPos p, BlockState s) { return p.offset(4 - s.getValue(X), 2 - s.getValue(Y), 4 - s.getValue(Z)); }
    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float x, float y, float z, SpecialToolType tool) {
        return PABlock.toggle(level, pos, tool);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return PABlock.open(level, pos, player);
    }
    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && level.getBlockState(core(pos, state)).getBlock() instanceof PABlock)
            level.removeBlock(core(pos, state), false);
        super.playerWillDestroy(level, pos, state, player);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (next.is(this)) return;
        BlockPos core = core(pos, state);
        if (!level.isClientSide && level.getBlockState(core).getBlock() instanceof PABlock) level.destroyBlock(core, true);
        super.onRemove(state, level, pos, next, moving);
    }
}
