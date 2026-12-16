package com.hbm.port.machine.chemical;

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
 * Port of {@code com.hbm.blocks.machine.MachineChemicalPlant}: a dummyable multiblock with
 * dimensions {@code {2, 0, 1, 1, 1, 1}}, placement offset 1, hardness 5, resistance 30 and the
 * {@code block_steel} texture. The eight original port cells of {@code TilePortShapes.assembler}
 * are the core-level ring; they are the only parts upgraded to proxies (they carry a
 * {@link ChemicalPlantPartEntity}).
 *
 * <p>Every dummy cell is invisible, exactly like the original {@code BlockDummyable}; the core
 * renders the steel texture. The original TESR and the client animation are not ported; see
 * {@code merge/chemplant/NOTES.md}.</p>
 */
public class ChemicalPlantBlock extends BaseEntityBlock implements IMultiblock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {2, 0, 1, 1, 1, 1}} with {@code getOffset() 1}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{2, 0, 1, 1, 1, 1}, 1);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public ChemicalPlantBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = ChemicalPlantLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!ChemicalPlantLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChemicalPlantEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return createTickerHelper(type, ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_ENTITY.get(), ChemicalPlantEntity::clientTick);
        return createTickerHelper(type, ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_ENTITY.get(), ChemicalPlantEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = ChemicalPlantLayout.coreFromAnchor(pos, state.getValue(FACING));
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : ChemicalPlantLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + ChemicalPlantLayout.RADIUS;
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ() + ChemicalPlantLayout.RADIUS;
            BlockState part = ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_PART.get().defaultBlockState()
                    .setValue(ChemicalPlantPartBlock.DX, dx)
                    .setValue(ChemicalPlantPartBlock.DY, dy)
                    .setValue(ChemicalPlantPartBlock.DZ, dz)
                    .setValue(ChemicalPlantPartBlock.PORT, ChemicalPlantLayout.isPortOffset(dx, dy, dz));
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
        if (level.getBlockEntity(core) instanceof ChemicalPlantEntity chemicalPlant && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, chemicalPlant, core);
        }
        return InteractionResult.CONSUME;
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

            // Shell-initiated dismantles pass no known core state; after an explosion the
            // core cell may already be gone while its shells remain (dummyable2).
            if (knownCoreState == null || coreState.is(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get())) {
                for (BlockPos pos : ChemicalPlantLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_PART.get())
                            && ChemicalPlantPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get())) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof ChemicalPlantEntity chemicalPlant) Containers.dropContents(level, core, chemicalPlant);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
