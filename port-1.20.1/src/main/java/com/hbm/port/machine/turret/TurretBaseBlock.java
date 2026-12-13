package com.hbm.port.machine.turret;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shared block class of the ported turrets, replacing {@code com.hbm.blocks.turret.TurretBaseNT}.
 *
 * <p>The original was a {@code BlockDummyable} with dimensions {@code {0, 0, 1, 0, 1, 0}}: a 2x2
 * base at one block height whose core carried the block entity and whose three proxies were
 * invisible, half-height collision boxes. This port uses a single block per turret instead (no
 * proxies, no {@code getHorizontalOffset} corner offsets); the placement rotation, the hardness,
 * the resistance, the half-height collision box, the pickaxe requirement and the NBT-backed
 * inventory drop are kept. The simplification is documented in {@code merge/turrets/NOTES.md}.</p>
 */
public class TurretBaseBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape COLLISION = Shapes.box(0D, 0D, 0D, 1D, 0.5D, 1D);

    /** Creates the matching block entity; every turret registers its own type. */
    public interface EntityFactory {
        TurretEntity create(BlockPos pos, BlockState state);
    }

    private final EntityFactory factory;
    private final boolean hasGui;
    private final boolean dropsContents;

    public TurretBaseBlock(Properties properties, EntityFactory factory, boolean hasGui) {
        this(properties, factory, hasGui, true);
    }

    /**
     * @param dropsContents {@code false} for {@code turret_sentry_damaged}, whose original block
     *     overrode no {@code breakBlock} and therefore lost its inventory silently.
     */
    public TurretBaseBlock(Properties properties, EntityFactory factory, boolean hasGui,
            boolean dropsContents) {
        super(properties);
        this.factory = factory;
        this.hasGui = hasGui;
        this.dropsContents = dropsContents;
        registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Original {@code BlockDummyable.onBlockPlacedBy}: the core faces the placing player. */
    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof TurretEntity turret) turret.tick();
        };
    }

    /** Original {@code standardOpenBehavior}: the turret GUI, except for the damaged one. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!this.hasGui || player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof TurretEntity turret) {
            player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, player2) -> TurretMenu.server(id, inventory, turret),
                    turret.getDisplayName()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Original {@code BlockDummyable.breakBlock}: every slot is dropped. */
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && this.dropsContents
                    && level.getBlockEntity(pos) instanceof TurretEntity turret) {
                Containers.dropContents(level, pos, turret);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
