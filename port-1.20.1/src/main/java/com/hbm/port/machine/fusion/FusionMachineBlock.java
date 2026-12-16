package com.hbm.port.machine.fusion;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of the six stage 2 fusion multiblock blocks: {@code MachineFusionBreeder},
 * {@code MachineFusionCollector}, {@code MachineFusionBoiler}, {@code MachineFusionMHDT},
 * {@code MachineFusionCoupler} and {@code MachineFusionPlasmaForge}.
 *
 * <p>Like the stage 1 klystron, each {@code BlockDummyable} is collapsed into one functional block
 * that keeps the original front facing (the side the player faces when placing). The original
 * bodies are 6 x 4 x 5 (breeder, collector), 8 x 4 x 9 (boiler), 8 x 3 x 14 plus side pods (MHDT),
 * 3 x 4 x 3 (coupler) and a large symmetric frame (plasma forge); the visible shape came from the
 * original TESRs, so the port renders a static steel cube instead and drops the dummyables, the
 * proxy blocks and the render bounding boxes.</p>
 *
 * <p>The fusion network nodes keep the original height of {@code y + 2}. The original offsets are
 * measured from the multiblock core; with the body gone, the port shortens them to the cell just
 * outside the block, which is what stage 1 did for the klystron:</p>
 * <ul>
 *   <li>{@link #rearNode} - one cell behind the block. The original breeder/collector node was two
 *       blocks in front of the core, the boiler's four and the MHDT's six, all facing away from the
 *       front face and all with an outward connection one cell further.</li>
 *   <li>{@link #lateralNode} - one cell to the side, for the coupler and the plasma forge, whose
 *       original nodes sit on the left/right axis ({@code getRotation(UP)}). The coupler therefore
 *       keeps its klystron node on one side and its plasma node on the other, as in the original.</li>
 * </ul>
 */
public class FusionMachineBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return this.machine == Machine.PLASMA_FORGE ? super.getOcclusionShape(state, level, pos) : net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public enum Machine {
        BREEDER,
        COLLECTOR,
        BOILER,
        MHDT,
        COUPLER,
        PLASMA_FORGE;

        public boolean hasMenu() {
            return this == BREEDER || this == PLASMA_FORGE;
        }
    }

    private final Machine machine;

    public FusionMachineBlock(Machine machine, Properties properties) {
        super(properties);
        this.machine = machine;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public Machine machine() {
        return this.machine;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (this.machine) {
            case BREEDER -> new FusionBreederEntity(pos, state);
            case COLLECTOR -> new FusionCollectorEntity(pos, state);
            case BOILER -> new FusionBoilerEntity(pos, state);
            case MHDT -> new FusionMhdtEntity(pos, state);
            case COUPLER -> new FusionCouplerEntity(pos, state);
            case PLASMA_FORGE -> new FusionPlasmaForgeEntity(pos, state);
        };
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return this.machine == Machine.MHDT
                    ? createTickerHelper(type, FusionStage2Registration.FUSION_MHDT_ENTITY.get(), FusionMhdtEntity::clientTick)
                    : null;
        }
        return switch (this.machine) {
            case BREEDER -> createTickerHelper(type, FusionStage2Registration.FUSION_BREEDER_ENTITY.get(), FusionBreederEntity::serverTick);
            case COLLECTOR -> createTickerHelper(type, FusionStage2Registration.FUSION_COLLECTOR_ENTITY.get(), FusionCollectorEntity::serverTick);
            case BOILER -> createTickerHelper(type, FusionStage2Registration.FUSION_BOILER_ENTITY.get(), FusionBoilerEntity::serverTick);
            case MHDT -> createTickerHelper(type, FusionStage2Registration.FUSION_MHDT_ENTITY.get(), FusionMhdtEntity::serverTick);
            case COUPLER -> createTickerHelper(type, FusionStage2Registration.FUSION_COUPLER_ENTITY.get(), FusionCouplerEntity::serverTick);
            case PLASMA_FORGE -> createTickerHelper(type, FusionStage2Registration.FUSION_PLASMA_FORGE_ENTITY.get(), FusionPlasmaForgeEntity::serverTick);
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!this.machine.hasMenu() || player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof net.minecraft.world.MenuProvider provider) player.openMenu(provider);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static Direction facing(BlockState state) {
        return state.hasProperty(FACING) ? state.getValue(FACING) : Direction.NORTH;
    }

    /** The plasma/klystron node of the breeder, collector, boiler and MHDT: behind, {@code y + 2}. */
    public static BlockPos rearNode(BlockPos pos, BlockState state) {
        return pos.relative(facing(state).getOpposite()).above(2);
    }

    /** {@code dir.getRotation(ForgeDirection.UP)}: the left/right axis of the coupler and forge. */
    public static Direction lateral(BlockState state) {
        return facing(state).getClockWise();
    }

    /** The node of the coupler and plasma forge: one cell along the lateral axis, {@code y + 2}. */
    public static BlockPos lateralNode(BlockPos pos, BlockState state, boolean positive) {
        Direction lateral = lateral(state);
        return pos.relative(positive ? lateral : lateral.getOpposite()).above(2);
    }
}
