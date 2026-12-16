package com.hbm.port.block.bomb.nuke;

import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.nuke.NukeConfig;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
 * Port of the second-generation {@code BlockContainer} warheads: {@code NukeCustom},
 * {@code NukeFleija}, {@code NukeTsar}, {@code NukePrototype}, {@code NukeSolinium}, {@code NukeN2}
 * and {@code NukeBalefire}.
 *
 * <p>All seven are iron blocks with hardness 5 and resistance 200 and the original 16 x 16 texture;
 * the six {@code BlockContainer} bombs use the original quarter-turned placement table, the
 * {@code BlockMachineBase}-derived balefire bomb uses the vanilla table. Right-click opens the
 * schematic GUI (sneak bypasses it), a redstone signal detonates only when the original arming check
 * passes - except the custom nuke and the balefire bomb, which detonate unconditionally and return a
 * missing-component code when the balefire egg/battery is absent, exactly like the originals.
 * {@code NukePrototype} additionally detonates on right-click with the {@code igniter} item.</p>
 *
 * <p>Deviations: the original custom 3D renderers ({@code getRenderType() == -1}) are replaced by a
 * static full-cube cutout model using the original bomb textures, and the original
 * {@code breakBlock} item spray is replaced by {@link Containers#dropContents}; the self drop is the
 * generated loot table. Documented in {@code merge/bombs2/NOTES.md}.</p>
 */
public class NukeBomb2Block extends BaseEntityBlock implements BombBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final NukeBomb2Kind kind;

    public NukeBomb2Block(Properties properties, NukeBomb2Kind kind) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public NukeBomb2Kind kind() { return this.kind; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        Direction facing = player == null ? Direction.NORTH : this.kind.facingForYaw(player.getYRot());
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NukeBomb2Entity(pos, state);
    }

    /** Only the custom nuke and the balefire bomb had {@code updateEntity}; the rest no-op. */
    @Override @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return (tickLevel, pos, tickState, entity) -> {
            if (entity instanceof NukeBomb2Entity bomb) bomb.tick();
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (this.kind == NukeBomb2Kind.PROTOTYPE
                && player.getItemInHand(hand).is(NukeBomb2Registration.IGNITER.get())) {
            if (!level.isClientSide) this.explode(level, pos);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb) {
            player.openMenu(bomb);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** {@code onNeighborBlockChange}: {@code isBlockIndirectlyGettingPowered} plus the arming check. */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide || !level.hasNeighborSignal(pos)) return;
        if (!(level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb)) return;
        if (this.kind == NukeBomb2Kind.CUSTOM || this.kind == NukeBomb2Kind.BALEFIRE) {
            this.explode(level, pos);
            return;
        }
        if (bomb.isReady()) this.explode(level, pos);
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        if (!(level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb)) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        if (this.kind == NukeBomb2Kind.CUSTOM) return this.explodeCustom(level, pos, bomb);
        if (this.kind == NukeBomb2Kind.BALEFIRE) {
            if (!bomb.isLoaded()) return BombReturnCode.ERROR_MISSING_COMPONENT;
            bomb.explode();
            return BombReturnCode.DETONATED;
        }
        if (this.kind == NukeBomb2Kind.TSAR) {
            if (bomb.isFilled()) {
                this.detonate(level, pos, bomb, HbmConfig.tsarRadius());
                return BombReturnCode.DETONATED;
            }
            if (bomb.isReady()) {
                this.detonate(level, pos, bomb, HbmConfig.manRadius());
                return BombReturnCode.DETONATED;
            }
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        if (!bomb.isReady()) return BombReturnCode.ERROR_MISSING_COMPONENT;
        this.detonateStandard(level, pos, bomb);
        return BombReturnCode.DETONATED;
    }

    /** {@code NukeCustom.explode}: the falling upgrade spawns {@code EntityFallingNuke}. */
    private BombReturnCode explodeCustom(Level level, BlockPos pos, NukeBomb2Entity bomb) {
        NukeCustomNuke.Levels levels = bomb.recompute();
        if (!bomb.isFalling()) {
            bomb.clearSlots();
            level.removeBlock(pos, false);
            NukeBomb2Effects.custom(level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                    pos.getZ() + 0.5D, levels);
            return BombReturnCode.DETONATED;
        }
        NukeFallingBomb falling = new NukeFallingBomb(level, levels);
        falling.setFacing(legacyFacing(level.getBlockState(pos).getValue(FACING)));
        falling.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        // NukeCustom.explode: setPositionAndRotation(x + 0.5, y, z + 0.5, 0, 0).
        falling.setYRot(0F);
        falling.setXRot(0F);
        falling.yRotO = 0F;
        falling.xRotO = 0F;
        bomb.clearSlots();
        level.removeBlock(pos, false);
        level.addFreshEntity(falling);
        return BombReturnCode.TRIGGERED;
    }

    /** The original {@code world.getBlockMetadata} orientation: 2=NORTH, 3=SOUTH, 4=WEST, 5=EAST. */
    private static int legacyFacing(Direction facing) {
        return switch (facing) {
            case NORTH -> 2;
            case SOUTH -> 3;
            case WEST -> 4;
            case EAST -> 5;
            default -> 3;
        };
    }

    private void detonateStandard(Level level, BlockPos pos, NukeBomb2Entity bomb) {
        this.detonate(level, pos, bomb, this.kind.radius());
    }

    private void detonate(Level level, BlockPos pos, NukeBomb2Entity bomb, int radius) {
        bomb.clearSlots();
        level.removeBlock(pos, false);
        switch (this.kind) {
            case FLEIJA -> NukeBomb2Effects.fleija(level, pos);
            case PROTOTYPE -> NukeBomb2Effects.prototype(level, pos);
            case SOLINIUM -> NukeBomb2Effects.solinium(level, pos);
            case N2 -> NukeBomb2Effects.n2(level, pos);
            case TSAR -> NukeBomb2Effects.tsar(level, pos, radius);
            case BALEFIRE -> NukeBomb2Effects.balefire(level, pos.getX() + 0.5D,
                    pos.getY() + 0.5D, pos.getZ() + 0.5D, radius);
            case CUSTOM -> NukeBomb2Effects.custom(level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                    pos.getZ() + 0.5D, NukeCustomNuke.Levels.EMPTY);
        }
    }

    /** {@code breakBlock}: the inventory is dropped, then the block itself through its loot table. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof NukeBomb2Entity bomb) {
            Containers.dropContents(level, pos, bomb);
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
