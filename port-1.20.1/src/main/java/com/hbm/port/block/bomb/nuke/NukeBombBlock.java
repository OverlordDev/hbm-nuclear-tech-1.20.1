package com.hbm.port.block.bomb.nuke;

import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeRegistration;
import com.hbm.port.nuke.NukeTorex;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.bomb.NukeGadget/NukeBoy/NukeMan/NukeMike}: a {@code BlockContainer}
 * with an iron material, hardness 5 and resistance 200, right-click opening the schematic GUI,
 * redstone ignition, the {@code IBomb} detonator entry point, self drop and inventory drop on
 * break.
 *
 * <p>Original placement metadata is reproduced exactly: {@code onBlockPlacedBy} computes
 * {@code floor(yaw * 4 / 360 + 0.5) & 3} and maps 0..3 to metadata 5/3/4/2, i.e. east/south/west/
 * north. That is one quarter turn away from vanilla's table (a 1.7.10 quirk of this block family),
 * and it is kept here as {@link NukeBombKind#facingForYaw(float)}.</p>
 *
 * <p>Ignition: a redstone signal detonates the bomb only when the component set is complete, and
 * {@link #explode} returns the original {@code DETONATED} / {@code ERROR_MISSING_COMPONENT} /
 * {@code UNDEFINED} codes. The 1.7.10 {@code igniteTestBomb} spawned
 * {@code EntityNukeExplosionMK5.statFac(world, BombConfig.*Radius, x+0.5, y+0.5, z+0.5)} and the
 * matching {@code EntityNukeTorex}; both are reproduced. Ivy Mike's original
 * {@code igniteTestBomb(world, x, y, z, int r)} ignores its radius argument and always uses
 * {@code BombConfig.mikeRadius} - the port keeps that dead parameter behaviour (see
 * {@code merge/nukebombs/NOTES.md}).</p>
 *
 * <p>Deviations: the original custom 3D renderer ({@code getRenderType() == -1}) is replaced by a
 * static full-cube cutout model using the original 16 x 16 bomb texture; {@code noOcclusion()}
 * stands in for the original {@code isOpaqueCube() == false}, and the original bomb silhouette is
 * not reproduced. The original {@code breakBlock} item spray is replaced by
 * {@link Containers#dropContents}, and the self drop by the generated loot table.</p>
 */
public class NukeBombBlock extends BaseEntityBlock implements BombBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final NukeBombKind kind;

    public NukeBombBlock(Properties properties, NukeBombKind kind) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public NukeBombKind kind() { return this.kind; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        Direction facing = player == null ? Direction.NORTH : NukeBombKind.facingForYaw(player.getYRot());
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NukeBombEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof NukeBombEntity bomb) {
            player.openMenu(bomb);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** {@code onNeighborBlockChange}: {@code isBlockIndirectlyGettingPowered} plus {@code isReady}. */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide || !level.hasNeighborSignal(pos)) return;
        if (level.getBlockEntity(pos) instanceof NukeBombEntity bomb && bomb.isReady()) {
            this.detonate(level, pos, bomb);
        }
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        if (!(level.getBlockEntity(pos) instanceof NukeBombEntity bomb) || !bomb.isReady()) {
            return BombReturnCode.ERROR_MISSING_COMPONENT;
        }
        this.detonate(level, pos, bomb);
        return BombReturnCode.DETONATED;
    }

    private void detonate(Level level, BlockPos pos, NukeBombEntity bomb) {
        bomb.clearSlots();
        level.removeBlock(pos, false);
        double x = pos.getX() + 0.5D;
        double y = pos.getY() + 0.5D;
        double z = pos.getZ() + 0.5D;
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.0F,
                0.9F + level.random.nextFloat() * 0.1F);
        level.addFreshEntity(NukeExplosion.statFac(level, this.kind.radius(), x, y, z));
        this.spawnCloud(level, x, y, z);
    }

    /**
     * The original cloud call per bomb: Little Boy spawned a bare torex at y + 1 with scale 1.5,
     * the other three used {@code EntityNukeTorex.statFacStandard}. The original 1,000 block
     * tracking override ({@code TrackerUtil.setTrackingRange}) has no per-entity equivalent in
     * 1.20.1 - tracking range belongs to the entity type - so it is omitted.
     */
    private void spawnCloud(Level level, double x, double y, double z) {
        if (this.kind.boyCloud()) {
            NukeTorex torex = new NukeTorex(NukeRegistration.TOREX.get(), level);
            torex.setScale(1.5F);
            torex.setPos(x, y + 0.5D, z);
            level.addFreshEntity(torex);
            return;
        }
        NukeTorex.statFacStandard(level, x, y, z, this.kind.radius());
    }

    /** {@code breakBlock}: the inventory is dropped, then the block itself through its loot table. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof NukeBombEntity bomb) {
            Containers.dropContents(level, pos, bomb);
        }
        super.onRemove(state, level, pos, next, moved);
    }
}
