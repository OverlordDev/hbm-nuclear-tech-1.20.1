package com.hbm.port.missile.assembly;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code com.hbm.blocks.bomb.CompactLauncher}: iron material, hardness 5, resistance 10,
 * the original 3 x 3 footprint at the block's own y level, the original obstruction test and the
 * original drop fan-out.
 *
 * <p>The original {@code onBlockPlacedBy} placed eight dummies around the core: four
 * {@code dummy_port_compact_launcher} at the diagonals and four {@code dummy_plate_compact_launcher}
 * on the edges. The port keeps exactly that order and geometry in one
 * {@link CompactLauncherPartBlock} that stores the original dummy index, like the launch table
 * slice does.</p>
 *
 * <p>The original core and the plate dummies had a zero-height collision box at
 * {@code y + 1} ({@code setBlockBounds(0, 1, 0, 1, 1, 1)} and {@code setBounds(0, 16, 0, 16, 16, 16)}
 * in 1/16 units); the ports were full cubes. The port keeps the full cube for the ports and uses a
 * one pixel plate at the top of the block for the core and the plates, so the walkable surface stays
 * at exactly {@code y + 1}. The original 3D launcher renderer is not ported, so the core is a cube
 * using the original {@code compact_launcher} texture.</p>
 *
 * <p>Deviations, all listed in {@code merge/compact/NOTES.md}: the original drop
 * ({@code struct_launcher_core}) is not ported, so the launcher drops itself; the
 * {@code IBomb.explode} detonator hook is not ported because this slice has no detonator block
 * API; the redstone, designator and GUI paths are unchanged.</p>
 */
public class CompactLauncherBlock extends BaseEntityBlock {
    /** {@code placeDummy} covers the eight cells at {@code (-1..1, 0, -1..1)} except the core. */
    public static final int RANGE = 1;
    public static final int PART_COUNT = 8;
    /** Original {@code placeDummy} order: the four port corners and the four plate edges. */
    private static final int[] DX = {1, 1, 1, 0, -1, -1, -1, 0};
    private static final int[] DZ = {1, 0, -1, -1, -1, 0, 1, 1};
    /** The original zero-height top plane, kept as a one pixel plate so the top stays at y + 1. */
    private static final VoxelShape TOP_PLATE = Block.box(0.0D, 15.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public CompactLauncherBlock(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return TOP_PLATE; }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return TOP_PLATE; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CompactLauncherEntity(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CompactLauncherRegistration.COMPACT_LAUNCHER_ENTITY.get(), CompactLauncherEntity::serverTick);
    }

    /**
     * Original {@code onBlockPlacedBy}: the eight dummies may only replace air-like blocks,
     * otherwise the just-placed core is destroyed again.
     */
    @Override
    public void setPlacedBy(Level level, BlockPos core, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        for (int index = 0; index < PART_COUNT; index++) {
            if (!level.getBlockState(partPos(core, index)).canBeReplaced()) {
                level.destroyBlock(core, true);
                return;
            }
        }
        createParts(level, core);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CompactLauncherEntity launcher) player.openMenu(launcher);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Original {@code breakBlock}: the eight slots drop with their stacks and NBT intact. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof CompactLauncherEntity launcher) {
                Containers.dropContents(level, pos, launcher);
            }
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    public static int partX(int index) { return DX[index]; }
    public static int partZ(int index) { return DZ[index]; }

    /** The four diagonals were ports, the four edge midpoints were plates. */
    public static boolean isPort(int index) { return index % 2 == 0; }

    public static BlockPos partPos(BlockPos core, int index) {
        return core.offset(DX[index], 0, DZ[index]);
    }

    public static void createParts(Level level, BlockPos core) {
        for (int index = 0; index < PART_COUNT; index++) {
            level.setBlock(partPos(core, index), CompactLauncherRegistration.COMPACT_LAUNCHER_PART.get()
                    .defaultBlockState().setValue(CompactLauncherPartBlock.PART, index), 3);
        }
    }

    /** Removes the eight parts of a core, optionally destroying the core first. */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(CompactLauncherRegistration.COMPACT_LAUNCHER.get())) {
                level.destroyBlock(core, true);
            }
            for (int index = 0; index < PART_COUNT; index++) {
                BlockPos pos = partPos(core, index);
                if (!level.hasChunkAt(pos)) continue;
                if (level.getBlockState(pos).is(CompactLauncherRegistration.COMPACT_LAUNCHER_PART.get())) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
