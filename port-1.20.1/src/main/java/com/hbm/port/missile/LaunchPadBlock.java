package com.hbm.port.missile;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.bomb.LaunchPad}. The original {@code BlockDummyable} had
 * {@code getDimensions() {0,0,1,1,1,1}} and {@code getOffset() 1}, i.e. a 3 x 3 footprint with the
 * core in the middle; the port materialises the same nine cells as one core plus eight
 * {@link LaunchPadPartBlock} cells. The original block was material iron, hardness 5, resistance
 * 10 and used the {@code launch_pad} texture.
 *
 * <p>The core and the parts share the flat {@code launch_pad} model. The original used the
 * {@code launch_pad_silo} OBJ model with its raised cross; the port deliberately ships a static
 * 3 x 3 platform instead of a 3D renderer, as allowed by the stage contract.</p>
 */
public class LaunchPadBlock extends BaseEntityBlock implements MissilePad {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public LaunchPadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) { return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite()); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LaunchPadEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MissileRegistration.LAUNCH_PAD_ENTITY.get(), LaunchPadEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos core, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        for (int i = 0; i < LaunchPadPartBlock.DX.length; i++) {
            BlockPos part = LaunchPadPartBlock.part(core, i);
            if (!level.getBlockState(part).canBeReplaced()) {
                /* The original dummy block failed placement when a cell was obstructed. */
                level.removeBlock(core, false);
                Block.popResource(level, core, new ItemStack(MissileRegistration.LAUNCH_PAD_ITEM.get()));
                return;
            }
        }
        createParts(level, core);
    }

    public static void createParts(Level level, BlockPos core) {
        for (int i = 0; i < LaunchPadPartBlock.DX.length; i++) {
            BlockPos part = LaunchPadPartBlock.part(core, i);
            level.setBlock(part, MissileRegistration.LAUNCH_PAD_PART.get().defaultBlockState()
                    .setValue(LaunchPadPartBlock.PART, i), 3);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LaunchPadEntity pad) player.openMenu(pad);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof LaunchPadEntity pad) Containers.dropContents(level, pos, pad);
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(MissileRegistration.LAUNCH_PAD.get())) level.destroyBlock(core, true);
            for (int i = 0; i < LaunchPadPartBlock.DX.length; i++) {
                BlockPos pos = LaunchPadPartBlock.part(core, i);
                if (!level.hasChunkAt(pos)) continue;
                BlockState state = level.getBlockState(pos);
                if (state.is(MissileRegistration.LAUNCH_PAD_PART.get()) && LaunchPadPartBlock.core(pos, state).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
