package com.hbm.port.block.machines7;

import com.hbm.port.block.machines7.Machines7Registration.Kind;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

class MachineBlock extends BaseEntityBlock {
    static final DirectionProperty FACE = BlockStateProperties.FACING;
    static final BooleanProperty PART = BooleanProperty.create("part");
    final Kind kind;

    MachineBlock(Kind kind) {
        super(properties(kind));
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(FACE, Direction.NORTH).setValue(PART, false));
    }

    private static Properties properties(Kind k) {
        Properties properties = Properties.of().strength(5, k == Kind.COMPUTER ? 30 : 10).sound(SoundType.STONE).requiresCorrectToolForDrops();
        return k == Kind.SIREN ? properties : properties.noOcclusion();
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACE, PART); }
    @Override public RenderShape getRenderShape(BlockState s) { return kind == Kind.SIREN ? RenderShape.MODEL : RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return s.getValue(PART) ? new Part(p, s) : new MachineEntity(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return createTickerHelper(t, Machines7Registration.ENTITY.get(), MachineEntity::tick);
    }

    @Override public VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        if (kind == Kind.DRUM) return box(2, 0, 2, 14, 16, 14);
        if (kind == Kind.TAPE) return switch (s.getValue(FACE)) {
            case EAST -> box(0, 0, 0, 12, 16, 16);
            case WEST -> box(4, 0, 0, 16, 16, 16);
            case SOUTH -> box(0, 0, 0, 16, 16, 12);
            default -> box(0, 0, 4, 16, 16, 16);
        };
        return super.getShape(s, l, p, c);
    }

    Set<BlockPos> cells(BlockPos core, Direction face) {
        if (kind == Kind.PRESS) return Set.of(core, core.above(), core.above(2));
        if (kind != Kind.COMPUTER) return Set.of(core);
        Set<BlockPos> cells = new LinkedHashSet<>();
        for (int[] dim : new int[][]{{5,0,3,3,3,3}, {6,-6,3,3,1,1}, {6,-6,1,1,3,3}, {7,-7,1,1,1,1}, {2,0,-3,8,1,1}}) {
            for (int y = -dim[1]; y <= dim[0]; y++) for (int z = -dim[2]; z <= dim[3]; z++) {
                for (int x = -dim[4]; x <= dim[5]; x++) cells.add(core.above(y).relative(face, z).relative(face.getClockWise(), x));
            }
        }
        return cells;
    }

    private BlockPos core(BlockPos p, Direction face) { return kind == Kind.COMPUTER ? p.relative(face, -8) : p; }

    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction face = kind == Kind.INSERTER ? c.getNearestLookingDirection().getOpposite() : c.getHorizontalDirection().getOpposite();
        BlockPos root = core(c.getClickedPos(), face);
        for (BlockPos p : cells(root, face)) {
            if (c.getLevel().isOutsideBuildHeight(p) || !c.getLevel().getWorldBorder().isWithinBounds(p)
                    || !c.getLevel().getBlockState(p).canBeReplaced()) return null;
        }
        return defaultBlockState().setValue(FACE, face).setValue(PART, kind == Kind.COMPUTER);
    }

    @Override public void setPlacedBy(Level l, BlockPos pos, BlockState s, LivingEntity placer, ItemStack stack) {
        if (l.isClientSide) return;
        Direction face = s.getValue(FACE);
        BlockPos root = core(pos, face);
        l.setBlock(root, s.setValue(PART, false), UPDATE_ALL);
        for (BlockPos p : cells(root, face)) if (!p.equals(root)) {
            l.setBlock(p, s.setValue(PART, true), UPDATE_ALL);
            if (l.getBlockEntity(p) instanceof Part part) part.bind(root);
        }
    }

    MachineEntity root(Level l, BlockPos p) {
        BlockEntity be = l.getBlockEntity(p);
        return be instanceof Part part ? part.machine() : be instanceof MachineEntity m ? m : null;
    }

    @Override public void playerWillDestroy(Level l, BlockPos p, BlockState s, Player player) {
        if (!l.isClientSide && player.isCreative() && s.getValue(PART) && root(l, p) != null) l.destroyBlock(root(l, p).getBlockPos(), false);
        super.playerWillDestroy(l, p, s, player);
    }

    @Override public void onRemove(BlockState s, Level l, BlockPos p, BlockState next, boolean moved) {
        if (s.is(next.getBlock())) return;
        if (!l.isClientSide && l.getBlockEntity(p) instanceof MachineEntity m) {
            Containers.dropContents(l, p, m);
            super.onRemove(s, l, p, next, moved);
            for (BlockPos q : cells(p, s.getValue(FACE))) {
                if (l.getBlockEntity(q) instanceof Part part && p.equals(part.core)) l.removeBlock(q, false);
            }
            return;
        }
        if (!l.isClientSide && l.getBlockEntity(p) instanceof Part part && part.machine() != null) l.destroyBlock(part.core, true);
        super.onRemove(s, l, p, next, moved);
    }

    @Override public void neighborChanged(BlockState s, Level l, BlockPos p, Block b, BlockPos from, boolean moved) {
        if (kind == Kind.INSERTER && !l.isClientSide && root(l, p) != null) root(l, p).signal();
    }

    @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player player, InteractionHand hand, BlockHitResult hit) {
        if (kind == Kind.INSERTER) {
            Direction d = s.getValue(FACE);
            if (hit.getDirection() != d || !player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
            if (!l.isClientSide && root(l, p) instanceof MachineEntity) {
                MachineEntity m = root(l, p);
                if (player.isShiftKeyDown()) {
                    if (m.retract && !m.isEmpty()) {
                        Vec3 v = Vec3.atLowerCornerOf(d.getNormal());
                        Vec3 q = Vec3.atCenterOf(p).add(v.scale(.75));
                        ItemEntity item = new ItemEntity(l, q.x, q.y, q.z, m.removeItem(0, 1));
                        item.setDeltaMovement(v.scale(.25));
                        l.addFreshEntity(item);
                    }
                } else if (m.isEmpty()) m.setItem(0, player.getItemInHand(hand).split(1));
            }
        } else {
            if (player.isShiftKeyDown()) return InteractionResult.PASS;
            MachineEntity m = root(l, p);
            if (player instanceof ServerPlayer sp && m != null) NetworkHooks.openScreen(sp, m, m.getBlockPos());
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
