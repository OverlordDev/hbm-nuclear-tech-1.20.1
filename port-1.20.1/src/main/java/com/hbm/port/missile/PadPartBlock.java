package com.hbm.port.missile;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One invisible cell of the large (9 x 9) or rusted (3 x 3) launch pad footprint.
 *
 * <p>The original {@code LaunchPadLarge} declared {@code getDimensions() {0,0,4,4,4,4}} plus eight
 * {@code makeExtra} cells, i.e. a 9 x 9 platform with the core in the middle; {@code
 * LaunchPadRusted} declared {@code {0,0,1,1,1,1}}, i.e. the same 3 x 3 footprint as the normal pad.
 * Both are materialised here as one core block plus {@code PART} cells whose index encodes the
 * offset inside that footprint, so a part can find its core after a reload without storing
 * coordinates (the technique {@code LaunchPadPartBlock} and {@code HeatBoilerPartBlock} already
 * use).</p>
 *
 * <p>Every non-core cell of the large pad carries a {@link PadPartEntity} that forwards
 * energy/fluid/item capabilities and the nodespace proxies to the core, the counterpart of the
 * original {@code TileEntityProxyCombo} cells; the rusted pad's cells had no proxy in the original
 * and get none here.</p>
 */
public class PadPartBlock extends BaseEntityBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 79);

    /** {@code LaunchPadLarge.getDimensions()} radius: 4, so 9 x 9 cells. */
    public static final int LARGE_RADIUS = 4;
    /** {@code LaunchPadRusted.getDimensions()} radius: 1, so 3 x 3 cells. */
    public static final int RUSTED_RADIUS = 1;

    /** The eight small offsets, in the order {@code LaunchPadPartBlock} uses. */
    private static final int[] SMALL_DX = {-1, 0, 1, -1, 1, -1, 0, 1};
    private static final int[] SMALL_DZ = {-1, -1, -1, 0, 0, 1, 1, 1};

    private final boolean large;

    public PadPartBlock(Properties properties, boolean large) {
        super(properties);
        this.large = large;
        registerDefaultState(stateDefinition.any().setValue(PART, 0));
    }

    public boolean isLarge() { return this.large; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    /** Only the large pad's cells carry a proxy; the original rusted pad had none. */
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.large ? new PadPartEntity(pos, state) : null;
    }

    /** Number of cells around the core: eighty for the large pad, eight for the rusted one. */
    public static int count(boolean large) { return large ? 80 : SMALL_DX.length; }

    /** X offset of a part index from the core. */
    public static int offsetX(boolean large, int index) {
        if (large) return linear(index) / 9 - LARGE_RADIUS;
        return SMALL_DX[index];
    }

    /** Z offset of a part index from the core. */
    public static int offsetZ(boolean large, int index) {
        if (large) return linear(index) % 9 - LARGE_RADIUS;
        return SMALL_DZ[index];
    }

    /** Part index of an offset, or -1 when the offset is the core or outside the footprint. */
    public static int indexOf(boolean large, int dx, int dz) {
        if (large) {
            if (dx < -LARGE_RADIUS || dx > LARGE_RADIUS || dz < -LARGE_RADIUS || dz > LARGE_RADIUS) return -1;
            if (dx == 0 && dz == 0) return -1;
            int linear = (dx + LARGE_RADIUS) * 9 + (dz + LARGE_RADIUS);
            return linear > (LARGE_RADIUS * 9 + LARGE_RADIUS) ? linear - 1 : linear;
        }
        for (int i = 0; i < SMALL_DX.length; i++) if (SMALL_DX[i] == dx && SMALL_DZ[i] == dz) return i;
        return -1;
    }

    /** {@code index} with the skipped core cell added back, i.e. the plain row-major 9 x 9 index. */
    private static int linear(int index) { return index >= LARGE_RADIUS * 9 + LARGE_RADIUS ? index + 1 : index; }

    public static BlockPos core(BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof PadPartBlock part)) return pos;
        int index = state.getValue(PART);
        return pos.offset(-offsetX(part.large, index), 0, -offsetZ(part.large, index));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        BlockEntity entity = level.getBlockEntity(core);
        if (entity instanceof MenuProvider provider) {
            if (!level.isClientSide && !player.isShiftKeyDown()) player.openMenu(provider);
            return player.isShiftKeyDown() ? InteractionResult.PASS : InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            BlockPos core = core(pos, state);
            if (level.getBlockState(core).getBlock() instanceof LaunchPadLargeBlock) LaunchPadLargeBlock.dismantle(level, core, true);
            else if (level.getBlockState(core).getBlock() instanceof LaunchPadRustedBlock) LaunchPadRustedBlock.dismantle(level, core, true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
