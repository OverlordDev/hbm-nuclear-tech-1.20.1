package com.hbm.port.machine.turret;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import com.hbm.port.block.multiblock.MultiblockHelper;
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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.network.NetworkHooks;

/**
 * Shared block class of the ported turrets, replacing {@code com.hbm.blocks.turret.TurretBaseNT}.
 *
 * <p>The originals were {@code BlockDummyable}s: {@code TurretBaseNT} with dimensions
 * {@code {0, 0, 1, 0, 1, 0}} and offset 0 (a 2x2 base whose core carried the block entity), and
 * {@code TurretArty}/{@code TurretHIMARS} with {@code {1, 0, 2, 1, 2, 1}} and offset 1. Migrated
 * to the shared dummyable layer ({@code dummyable1}): placement fills the invisible
 * {@link TurretPartBlock} shells, breaking any cell dismantles the turret with a single core drop,
 * and shell interaction resolves to the core. The sentry pair stays single-block, exactly like the
 * original {@code BlockContainer} classes. The half-height collision box, hardness, resistance and
 * pickaxe requirement are kept.</p>
 */
public class TurretBaseBlock extends BaseEntityBlock implements IMultiblock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape COLLISION = Shapes.box(0D, 0D, 0D, 1D, 0.5D, 1D);
    /** {@code TurretBaseNT.getDimensions() {0, 0, 1, 0, 1, 0}}, {@code getOffset() 0}. */
    public static final MultiblockShape LIGHT_SHAPE = new MultiblockShape(new int[]{0, 0, 1, 0, 1, 0}, 0);
    /** {@code TurretArty}/{@code TurretHIMARS.getDimensions() {1, 0, 2, 1, 2, 1}}, {@code getOffset() 1}. */
    public static final MultiblockShape ARTILLERY_SHAPE = new MultiblockShape(new int[]{1, 0, 2, 1, 2, 1}, 1);

    /** Creates the matching block entity; every turret registers its own type. */
    public interface EntityFactory {
        TurretEntity create(BlockPos pos, BlockState state);
    }

    private final EntityFactory factory;
    private final boolean hasGui;
    private final boolean dropsContents;
    @Nullable
    private final MultiblockShape shape;

    @Override @Nullable public MultiblockShape shape() { return this.shape; }
    @Override @Nullable public Block dummyBlock() {
        return this.shape == null ? null : TurretRegistration.TURRET_PART.get();
    }

    public TurretBaseBlock(Properties properties, EntityFactory factory, boolean hasGui) {
        this(properties, factory, hasGui, true);
    }

    /**
     * @param dropsContents {@code false} for {@code turret_sentry_damaged}, whose original block
     *     overrode no {@code breakBlock} and therefore lost its inventory silently.
     */
    public TurretBaseBlock(Properties properties, EntityFactory factory, boolean hasGui,
            boolean dropsContents) {
        this(properties, factory, hasGui, dropsContents, LIGHT_SHAPE);
    }

    /** @param shape the original dummyable footprint, or {@code null} for the single-block sentries. */
    public TurretBaseBlock(Properties properties, EntityFactory factory, boolean hasGui,
            boolean dropsContents, @Nullable MultiblockShape shape) {
        super(properties);
        this.factory = factory;
        this.hasGui = hasGui;
        this.dropsContents = dropsContents;
        this.shape = shape;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Original {@code BlockDummyable.onBlockPlacedBy} + {@code checkRequirement}: the core faces the placing player and the footprint must be clear. */
    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        if (this.shape != null) {
            BlockPos anchor = context.getClickedPos().relative(context.getClickedFace());
            BlockPos core = this.shape.coreFromAnchor(anchor, facing);
            if (!this.shape.canPlace(context.getLevel(), core, anchor, facing)) return null;
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    /** Original {@code fillSpace}: shells around the core; the anchor cell becomes a shell when the core is offset. */
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide || this.shape == null) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = this.shape.coreFromAnchor(pos, facing);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    /** Fills every non-core footprint cell with the shared turret shell. */
    public void createParts(LevelAccessor level, BlockPos core, Direction facing) {
        if (this.shape == null) return;
        for (MultiblockShape.Cell cell : this.shape.cells(facing)) {
            if (cell.core()) continue;
            BlockPos rel = cell.relative();
            BlockState part = TurretRegistration.TURRET_PART.get().defaultBlockState()
                    .setValue(TurretPartBlock.DX, rel.getX() + 2)
                    .setValue(TurretPartBlock.DY, rel.getY())
                    .setValue(TurretPartBlock.DZ, rel.getZ() + 2);
            level.setBlock(core.offset(rel), part, 3);
        }
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    /** Original {@code getCollisionBoundingBoxFromPool}: only the bottom half is solid. */
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return COLLISION;
    }

    @Nullable @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.factory.create(pos, state);
    }

    @Nullable @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,
            BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            // The original updateEntity ran on both sides; the client half only advances the
            // renderer interpolation/animation state from the synced fields.
            return (tickLevel, pos, tickState, entity) -> {
                if (entity instanceof TurretEntity turret) turret.clientTick();
            };
        }
        return (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof TurretEntity turret) turret.tick();
        };
    }

    /** Original {@code standardOpenBehavior}: the turret GUI, except for the damaged one. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!this.hasGui || player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TurretEntity turret) {
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                NetworkHooks.openScreen(serverPlayer, new net.minecraft.world.SimpleMenuProvider(
                        (id, inventory, player2) -> TurretMenu.server(id, inventory, turret),
                        turret.getDisplayName()), pos);
            } else {
                player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                        (id, inventory, player2) -> TurretMenu.server(id, inventory, turret),
                        turret.getDisplayName()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Original {@code BlockDummyable.breakBlock}: every slot is dropped once, and a broken core
     * removes its shells (a broken shell destroys the core through the helper, which spills the
     * contents before the core's own {@code onRemove} runs under the safe-removal guard).
     */
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && !MultiblockHelper.isSafeRemove()) {
                if (this.dropsContents && level.getBlockEntity(pos) instanceof TurretEntity turret) {
                    Containers.dropContents(level, pos, turret);
                }
                if (this.shape != null) {
                    MultiblockHelper.dismantle(level, pos, this, TurretRegistration.TURRET_PART.get(), false, state);
                }
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
