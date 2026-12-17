package com.hbm.port.missile;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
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
 * Port of {@code com.hbm.blocks.bomb.LaunchPadLarge}: material iron, hardness 5, resistance 10,
 * decorative {@code block_steel} texture, a 9 x 9 footprint ({@code getDimensions() {0,0,4,4,4,4}},
 * offset 4) and the eight {@code makeExtra} cells of the original.
 *
 * <p>Like the normal pad of this slice, the core plus eighty {@link PadPartBlock} cells
 * materialise the original dummyable footprint, a placement with any obstructed cell is refused
 * and breaking any cell dismantles the whole pad. The original rendered the {@code launch_pad_large}
 * OBJ model with the erector animation; the port ships a static 9 x 9 platform instead of a 3D
 * renderer, as allowed by the stage contract.</p>
 *
 * <p>Migrated to the shared dummyable layer in {@code dummyable3}: exact shape/offset on
 * {@link IMultiblock}, up-front placement refusal, and per-cell proxy flags (the eight
 * {@code makeExtra} cells are inventory/power/fluid, the other 72 inventory-only, like the
 * original).</p>
 */
public class LaunchPadLargeBlock extends BaseEntityBlock implements MissilePad, IMultiblock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {0, 0, 4, 4, 4, 4}} with {@code getOffset() 4}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{0, 0, 4, 4, 4, 4}, 4);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return Missile3Registration.LAUNCH_PAD_LARGE_PART.get(); }

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);
    private static final ThreadLocal<Set<BlockPos>> PLACING = ThreadLocal.withInitial(HashSet::new);

    public LaunchPadLargeBlock(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos anchor = context.getClickedPos();
        if (!SHAPE.canPlace(context.getLevel(), SHAPE.coreFromAnchor(anchor, facing), anchor, facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LaunchPadLargeEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Missile3Registration.LAUNCH_PAD_LARGE_ENTITY.get(), LaunchPadLargeEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos anchor, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = SHAPE.coreFromAnchor(anchor, facing);
        if (!core.equals(anchor)) {
            Set<BlockPos> placing = PLACING.get();
            BlockPos key = anchor.immutable();
            placing.add(key);
            try {
                level.removeBlock(anchor, false);
            } finally {
                placing.remove(key);
                if (placing.isEmpty()) PLACING.remove();
            }
            level.setBlock(core, state, 3);
        }
        createParts(level, core);
    }

    public static void createParts(Level level, BlockPos core) {
        for (int i = 0; i < PadPartBlock.count(true); i++) {
            BlockPos part = core.offset(PadPartBlock.offsetX(true, i), 0, PadPartBlock.offsetZ(true, i));
            level.setBlock(part, Missile3Registration.LAUNCH_PAD_LARGE_PART.get().defaultBlockState()
                    .setValue(PadPartBlock.PART, i), 3);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LaunchPadLargeEntity pad) player.openMenu(pad);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (PLACING.get().contains(pos)) {
                super.onRemove(state, level, pos, next, moving);
                return;
            }
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof LaunchPadLargeEntity pad) Containers.dropContents(level, pos, pad);
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(Missile3Registration.LAUNCH_PAD_LARGE.get())) level.destroyBlock(core, true);
            for (int i = 0; i < PadPartBlock.count(true); i++) {
                BlockPos pos = core.offset(PadPartBlock.offsetX(true, i), 0, PadPartBlock.offsetZ(true, i));
                if (!level.hasChunkAt(pos)) continue;
                BlockState partState = level.getBlockState(pos);
                if (partState.is(Missile3Registration.LAUNCH_PAD_LARGE_PART.get())
                        && PadPartBlock.core(pos, partState).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
