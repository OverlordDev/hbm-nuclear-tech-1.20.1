package com.hbm.port.machine.epresschamber;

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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code MachineEPress}: a {@code BlockDummyable} with {@code getDimensions() ==
 * {2, 0, 0, 0, 0, 0}}, {@code getOffset() == 0}, Material.iron, hardness 5, resistance 10 and the
 * {@code machine_epress} texture. The clicked block becomes the core and the two cells above it are
 * invisible shells.
 *
 * <p>The original {@code onScrew} hand-drill un-multiblocking is not ported because this slice has
 * no hand drill; breaking any of the three cells removes the whole structure instead.</p>
 */
public class EPressBlock extends BaseEntityBlock {
    public EPressBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new EPressEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, EPressChamberRegistration.EPRESS_ENTITY.get(), EPressEntity::tick);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        return canPlace(context.getLevel(), context.getClickedPos()) ? this.defaultBlockState() : null;
    }

    @Override public void setPlacedBy(Level level, BlockPos core, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) createParts(level, core);
    }

    public static void createParts(Level level, BlockPos core) {
        for (int dy = 1; dy <= EPressChamberLayout.EPRESS_PART_COUNT; dy++) {
            level.setBlock(core.above(dy), EPressChamberRegistration.EPRESS_PART.get().defaultBlockState()
                    .setValue(EPressPartBlock.DY, dy), 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof EPressEntity press && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, press, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, true);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes the three cells; the contents and the block item drop once, at the core. */
    public static void dismantle(Level level, BlockPos core, boolean dropContents) {
        if (!level.hasChunkAt(core)) return;
        if (!DISMANTLING.get().add(core.immutable())) return;
        try {
            if (dropContents && level.getBlockEntity(core) instanceof EPressEntity press) {
                Containers.dropContents(level, core, press);
            }
            if (level.getBlockState(core).is(EPressChamberRegistration.EPRESS.get())) level.removeBlock(core, false);
            for (int dy = 1; dy <= EPressChamberLayout.EPRESS_PART_COUNT; dy++) {
                BlockPos part = core.above(dy);
                if (level.hasChunkAt(part) && level.getBlockState(part).is(EPressChamberRegistration.EPRESS_PART.get())) {
                    level.removeBlock(part, false);
                }
            }
        } finally {
            DISMANTLING.get().remove(core);
            if (DISMANTLING.get().isEmpty()) DISMANTLING.remove();
        }
    }

    /** {@code MultiblockHandlerXR.checkSpace}: the whole column must be replaceable. */
    public static boolean canPlace(Level level, BlockPos core) {
        for (int dy = 0; dy <= EPressChamberLayout.EPRESS_PART_COUNT; dy++) {
            BlockPos pos = core.above(dy);
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) return false;
            if (!level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);
}
