package com.hbm.port.machine.mininglaser;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.blocks.machine.MachineMiningLaser}: a dummyable 3 x 3 x 3 multiblock with
 * dimensions {@code {1, 1, 1, 1, 1, 1}}, placement offset 0, height offset -1, hardness 5,
 * blast resistance 100 and the {@code machine_mining_laser} texture.
 *
 * <p>The original had no horizontal geometry: every dimension is symmetric and all four side
 * ports for {@code TilePortShapes.flare} point outward, so the port keeps no facing property.
 * The item form carries the original two hard-coded tooltip lines.</p>
 */
public class MiningLaserBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public MiningLaserBlock(Properties properties) {
        super(properties);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos core = MiningLaserLayout.coreFromAnchor(context.getClickedPos());
        if (!MiningLaserLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState();
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MiningLaserEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MiningLaserRegistration.MACHINE_MINING_LASER_ENTITY.get(), MiningLaserEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = MiningLaserLayout.coreFromAnchor(pos);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : MiningLaserLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + MiningLaserLayout.RADIUS;
            int dy = pos.getY() - core.getY() + 1;
            int dz = pos.getZ() - core.getZ() + MiningLaserLayout.RADIUS;
            MiningLaserLayout.PortType type = MiningLaserLayout.portType(dx, dy, dz);
            BlockState part = MiningLaserRegistration.MACHINE_MINING_LASER_PART.get().defaultBlockState()
                    .setValue(MiningLaserPartBlock.DX, dx)
                    .setValue(MiningLaserPartBlock.DY, dy)
                    .setValue(MiningLaserPartBlock.DZ, dz)
                    .setValue(MiningLaserPartBlock.PORT, type == null ? 0 : type == MiningLaserLayout.PortType.ENERGY ? 1 : 2);
            level.setBlock(pos, part, 3);
        }
    }

    /** The original {@code onBlockActivated}: any non-sneaking click opens the core menu. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(pos) instanceof MiningLaserEntity laser && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, laser, pos);
        }
        return InteractionResult.CONSUME;
    }

    /** {@code standardOpenBehavior} for the shell parts. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof MiningLaserEntity laser && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, laser, core);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Drops the core inventory and removes every shell. {@code destroyCore} is used when a shell is
     * broken: the core is destroyed with its block loot and contents, while a broken core removes
     * only its shells. The contents are dropped here so a broken shell loses the inventory exactly
     * once, through the core's own {@code onRemove}.
     */
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (state.is(MiningLaserRegistration.MACHINE_MINING_LASER.get())
                        && level.getBlockEntity(pos) instanceof MiningLaserEntity laser) {
                    Containers.dropContents(level, pos, laser);
                }
                dismantle(level, pos, false, state);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);

            if (coreState.is(MiningLaserRegistration.MACHINE_MINING_LASER.get())) {
                for (BlockPos pos : MiningLaserLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(MiningLaserRegistration.MACHINE_MINING_LASER_PART.get())
                            && MiningLaserPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(MiningLaserRegistration.MACHINE_MINING_LASER.get())) {
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(MiningLaserRegistration.MACHINE_MINING_LASER.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
