package com.hbm.port.machine.cyclotron;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
 * Port of {@code com.hbm.blocks.machine.MachineCyclotron}: a dummyable multiblock with dimensions
 * {@code {2, 0, 2, 2, 2, 2}}, placement offset 2, hardness 5, resistance 10 and the
 * {@code cyclotron} block texture.
 *
 * <p>{@code onBlockActivated} tried the four plug items first and opened the GUI otherwise; the
 * plug bits and the original {@code hbm:item.upgradePlug} sound are kept, but two of the four plug
 * items ({@code book_of_}, {@code diamond_gavel}) are not ported, so only plugs 0 and 3 can be
 * installed. The original TESR model is replaced by the flat core texture; see
 * {@code merge/cyclotron/NOTES.md}.</p>
 */
public class CyclotronBlock extends BaseEntityBlock implements IMultiblock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {2, 0, 2, 2, 2, 2}} with {@code getOffset() 2}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{2, 0, 2, 2, 2, 2}, 2);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return CyclotronRegistration.MACHINE_CYCLOTRON_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public CyclotronBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = CyclotronLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!CyclotronLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CyclotronEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CyclotronRegistration.MACHINE_CYCLOTRON_ENTITY.get(), CyclotronEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = CyclotronLayout.coreFromAnchor(pos, state.getValue(FACING));
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : CyclotronLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + CyclotronLayout.RADIUS;
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ() + CyclotronLayout.RADIUS;
            BlockState part = CyclotronRegistration.MACHINE_CYCLOTRON_PART.get().defaultBlockState()
                    .setValue(CyclotronPartBlock.DX, dx)
                    .setValue(CyclotronPartBlock.DY, dy)
                    .setValue(CyclotronPartBlock.DZ, dz)
                    .setValue(CyclotronPartBlock.PORT, CyclotronLayout.isPortOffset(dx, dy, dz));
            level.setBlock(pos, part, 3);
        }
    }

    /** The original {@code onBlockActivated}: plug item first, then the GUI. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof CyclotronEntity cyclotron && !player.isShiftKeyDown()) {
            ItemStack held = player.getItemInHand(hand);
            for (int i = 0; i < CyclotronEntity.PLUG_COUNT; i++) {
                Item plug = CyclotronEntity.plugItem(i);
                if (plug == null || held.isEmpty() || !held.is(plug) || cyclotron.getPlug(i)) continue;
                if (!player.getAbilities().instabuild) held.shrink(1);
                cyclotron.setPlug(i);
                level.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                        CyclotronRegistration.UPGRADE_PLUG.get(), SoundSource.BLOCKS, 1.5F, 1.0F);
                return InteractionResult.CONSUME;
            }
            NetworkHooks.openScreen((ServerPlayer) player, cyclotron, pos);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    /** {@code standardOpenBehavior} for the shell parts: opens the core menu unless sneaking. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof CyclotronEntity cyclotron && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, cyclotron, core);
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
     */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);

            if (coreState.is(CyclotronRegistration.MACHINE_CYCLOTRON.get())) {
                for (BlockPos pos : CyclotronLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(CyclotronRegistration.MACHINE_CYCLOTRON_PART.get())
                            && CyclotronPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(CyclotronRegistration.MACHINE_CYCLOTRON.get())) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof CyclotronEntity cyclotron) Containers.dropContents(level, core, cyclotron);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(CyclotronRegistration.MACHINE_CYCLOTRON.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
