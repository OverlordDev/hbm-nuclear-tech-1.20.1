package com.hbm.port.machine.press;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/** Port of MachinePress: a dummyable multiblock whose core is the bottom block, with two invisible parts above. */
public class PressBlock extends BaseEntityBlock {
    public PressBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PressEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PressRegistration.PRESS_ENTITY.get(), PressEntity::tick);
    }

    @Override public void setPlacedBy(Level level, BlockPos core, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) createParts(level, core);
    }

    public static void createParts(Level level, BlockPos core) {
        for (int dy = 1; dy <= 2; dy++) {
            level.setBlock(core.above(dy), PressRegistration.PRESS_PART.get().defaultBlockState()
                    .setValue(PressPartBlock.DY, dy), 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof PressEntity press && player instanceof ServerPlayer serverPlayer) {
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

    /** Removes the whole structure. Contents are dropped at the core once; parts are removed without loot. */
    public static void dismantle(Level level, BlockPos core, boolean dropContents) {
        if (!level.hasChunkAt(core)) return;
        if (!DISMANTLING.get().add(core.immutable())) return;
        try {
            if (dropContents && level.getBlockEntity(core) instanceof PressEntity press) {
                Containers.dropContents(level, core, press);
            }
            if (level.getBlockState(core).is(PressRegistration.PRESS.get())) level.removeBlock(core, false);
            for (int dy = 1; dy <= 2; dy++) {
                BlockPos part = core.above(dy);
                if (level.hasChunkAt(part) && level.getBlockState(part).is(PressRegistration.PRESS_PART.get())) {
                    level.removeBlock(part, false);
                }
            }
        } finally {
            DISMANTLING.get().remove(core);
            if (DISMANTLING.get().isEmpty()) DISMANTLING.remove();
        }
    }

    public static boolean canPlace(Level level, BlockPos core) {
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos pos = core.above(dy);
            if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).canBeReplaced()) return false;
        }
        return true;
    }

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);
}
