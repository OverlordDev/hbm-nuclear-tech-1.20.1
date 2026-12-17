package com.hbm.port.machine.assemblyfactory;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.blocks.machine.MachineAssemblyFactory}: a dummyable multiblock with
 * dimensions {@code {2, 0, 2, 2, 2, 2}}, placement offset 2, hardness 5, resistance 30 and the
 * {@code block_steel} texture. The core sits in the middle of the 5 x 3 x 5 footprint; the sixteen
 * original port cells of {@code TilePortShapes.purex} are the core-level ring, and they are the only
 * parts upgraded to proxies (they carry an {@link AssemblyFactoryPartEntity}).
 *
 * <p>Every dummy cell is invisible, exactly like the original {@code BlockDummyable}; the core
 * renders the steel texture. The original TESR, the arm animation and the sound loop are not ported;
 * see {@code merge/assemblyfactory/NOTES.md}.</p>
 */
public class AssemblyFactoryBlock extends BaseEntityBlock implements IMultiblock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {2, 0, 2, 2, 2, 2}} with {@code getOffset() 2}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{2, 0, 2, 2, 2, 2}, 2);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public AssemblyFactoryBlock(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = AssemblyFactoryLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!AssemblyFactoryLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AssemblyFactoryEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_ENTITY.get(), AssemblyFactoryEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = AssemblyFactoryLayout.coreFromAnchor(pos, state.getValue(FACING));
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : AssemblyFactoryLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + AssemblyFactoryLayout.RADIUS;
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ() + AssemblyFactoryLayout.RADIUS;
            BlockState part = AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_PART.get().defaultBlockState()
                    .setValue(AssemblyFactoryPartBlock.DX, dx)
                    .setValue(AssemblyFactoryPartBlock.DY, dy)
                    .setValue(AssemblyFactoryPartBlock.DZ, dz)
                    .setValue(AssemblyFactoryPartBlock.PORT, AssemblyFactoryLayout.isPortOffset(dx - AssemblyFactoryLayout.RADIUS, dy, dz - AssemblyFactoryLayout.RADIUS));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the machine menu unless the player is sneaking. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof AssemblyFactoryEntity factory && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, factory, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.is(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get())
                && level.getBlockEntity(pos) instanceof AssemblyFactoryEntity factory) {
            Containers.dropContents(level, pos, factory);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part and then the core. {@code destroyCore} is used when a shell is broken: the
     * core is destroyed with its loot and contents, while a broken core removes only its shells.
     * {@code knownCoreState} carries the state because 1.20 replaces the block before
     * {@code onRemove} runs.
     */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);

            if (coreState.is(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get())) {
                for (BlockPos pos : AssemblyFactoryLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_PART.get())
                            && AssemblyFactoryPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get())) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof AssemblyFactoryEntity factory) Containers.dropContents(level, core, factory);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY.get())) {
                // Original BlockDummyable.breakBlock also spills the core inventory when the core is broken.
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof AssemblyFactoryEntity factory) Containers.dropContents(level, core, factory);
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
