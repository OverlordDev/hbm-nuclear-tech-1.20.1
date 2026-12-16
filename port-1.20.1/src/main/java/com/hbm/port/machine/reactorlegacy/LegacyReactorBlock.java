package com.hbm.port.machine.reactorlegacy;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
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

/**
 * The core block of both legacy reactors. {@code ModBlocks.machine_reactor} (breeding) and
 * {@code ModBlocks.machine_reactor_small} (research) are Material.iron, hardness 5 and resistance
 * 10; both are {@code BlockDummyable}s with a 1 x 1 x 3 column and offset 0. The original TESRs
 * ({@code RenderBreeder}, {@code RenderSmallReactor}) are out of scope, so the core renders as its
 * original block texture on a cube and the two cells above are invisible parts.
 */
public class LegacyReactorBlock extends BaseEntityBlock {
    public enum Kind { BREEDING, RESEARCH }

    private final Kind kind;

    public LegacyReactorBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public Kind kind() { return this.kind; }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        return ReactorLegacyLayout.canPlace(context.getLevel(), context.getClickedPos()) ? this.defaultBlockState() : null;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (this.kind) {
            case BREEDING -> new BreedingReactorEntity(pos, state);
            case RESEARCH -> new ResearchReactorEntity(pos, state);
        };
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return switch (this.kind) {
            case BREEDING -> createTickerHelper(type, ReactorLegacyRegistration.MACHINE_REACTOR_ENTITY.get(),
                    BreedingReactorEntity::serverTick);
            case RESEARCH -> createTickerHelper(type, ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_ENTITY.get(),
                    ResearchReactorEntity::serverTick);
        };
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        if (level.isClientSide) return;
        ReactorLegacyLayout.createParts(level, pos, partBlock());
    }

    private Block partBlock() {
        return this.kind == Kind.BREEDING ? ReactorLegacyRegistration.MACHINE_REACTOR_PART.get()
                : ReactorLegacyRegistration.MACHINE_REACTOR_SMALL_PART.get();
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && this.kind == Kind.RESEARCH) {
            com.hbm.port.entity.mob2.Mob2Hooks.markFBI(player);
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof MenuProvider provider) {
            player.openMenu(provider);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                BlockEntity entity = level.getBlockEntity(pos);
                if (entity instanceof BreedingReactorEntity breeder) Containers.dropContents(level, pos, breeder);
                if (entity instanceof ResearchReactorEntity reactor) Containers.dropContents(level, pos, reactor);
                ReactorLegacyLayout.dismantle(level, pos, false);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
