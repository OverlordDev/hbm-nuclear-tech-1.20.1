package com.hbm.port.machine.orbusprecass;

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
 * Port of {@code com.hbm.blocks.machine.MachinePrecAss}. It extends
 * {@code MachineAssemblyMachine}, so it keeps dimensions {@code {2, 0, 1, 1, 1, 1}}, placement
 * offset 1, hardness 5, resistance 30 and the {@code block_steel} texture. The eight core-level
 * ring cells are the original {@code TilePortShapes.assembler} port cells and carry the proxy
 * entity; every other dummy cell is a plain invisible shell.
 *
 * <p>The original TESR with the rotating ring, arms and strikers is ported by the render2
 * slice ({@code PrecAssRenderer}); the core block model is the empty TESR model.</p>
 */
public class PrecAssBlock extends BaseEntityBlock implements IMultiblock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code MachineAssemblyMachine.getDimensions() {2, 0, 1, 1, 1, 1}} with {@code getOffset() 1}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{2, 0, 1, 1, 1, 1}, 1);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return OrbusPrecassRegistration.PRECASS_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public PrecAssBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = PrecAssLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!PrecAssLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PrecAssEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return (tickLevel, pos, tickState, entity) -> {
                if (entity instanceof PrecAssEntity precAss) precAss.clientTick();
            };
        }
        return createTickerHelper(type, OrbusPrecassRegistration.PRECASS_ENTITY.get(), PrecAssEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = PrecAssLayout.coreFromAnchor(pos, state.getValue(FACING));
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core);
    }

    static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : PrecAssLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + PrecAssLayout.RADIUS;
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ() + PrecAssLayout.RADIUS;
            BlockState part = OrbusPrecassRegistration.PRECASS_PART.get().defaultBlockState()
                    .setValue(PrecAssPartBlock.DX, dx)
                    .setValue(PrecAssPartBlock.DY, dy)
                    .setValue(PrecAssPartBlock.DZ, dz)
                    .setValue(PrecAssPartBlock.PORT, PrecAssLayout.isPortOffset(dx, dy, dz));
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
        if (level.getBlockEntity(core) instanceof PrecAssEntity precAss && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, precAss, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.is(OrbusPrecassRegistration.MACHINE_PRECASS.get())) {
                for (BlockPos pos : PrecAssLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(OrbusPrecassRegistration.PRECASS_PART.get()) && PrecAssPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }
            if (destroyCore && level.getBlockState(core).is(OrbusPrecassRegistration.MACHINE_PRECASS.get())) {
                if (level.getBlockEntity(core) instanceof PrecAssEntity precAss) Containers.dropContents(level, core, precAss);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(OrbusPrecassRegistration.MACHINE_PRECASS.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
