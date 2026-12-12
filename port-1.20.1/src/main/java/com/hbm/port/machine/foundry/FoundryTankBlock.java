package com.hbm.port.machine.foundry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Port of {@code com.hbm.blocks.machine.FoundryTank}; a static cube with the original tank texture. */
public class FoundryTankBlock extends BaseEntityBlock implements FoundryAcceptor {
    public FoundryTankBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FoundryTankEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (lvl, pos, st, entity) -> {
            if (entity instanceof FoundryTankEntity tank) tank.tickServer();
        };
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FoundryTankEntity tank)) return InteractionResult.PASS;
        if (player.getItemInHand(hand).is(net.minecraft.tags.ItemTags.SHOVELS) && tank.amount > 0) {
            ItemStack scrap = ItemScraps.create(new MoltenStack(tank.type, tank.amount));
            if (!player.getInventory().add(scrap)) player.drop(scrap, false);
            tank.amount = 0;
            tank.type = null;
            tank.setChanged();
        }
        return InteractionResult.SUCCESS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof FoundryTankEntity tank) {
            if (tank.amount > 0 && tank.type != null) {
                Block.popResource(level, pos, ItemScraps.create(new MoltenStack(tank.type, tank.amount)));
                tank.amount = 0;
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public boolean canAcceptPartialPour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return level.getBlockEntity(pos) instanceof FoundryTankEntity tank
                && tank.canAcceptPartialPour(level, pos, hitX, hitY, hitZ, side, stack);
    }
    @Override public MoltenStack pour(Level level, BlockPos pos, double hitX, double hitY, double hitZ, Direction side, MoltenStack stack) {
        return level.getBlockEntity(pos) instanceof FoundryTankEntity tank
                ? tank.pour(level, pos, hitX, hitY, hitZ, side, stack) : stack;
    }
    @Override public boolean canAcceptPartialFlow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        return level.getBlockEntity(pos) instanceof FoundryTankEntity tank && tank.canAcceptPartialFlow(level, pos, side, stack);
    }
    @Override public MoltenStack flow(Level level, BlockPos pos, Direction side, MoltenStack stack) {
        return level.getBlockEntity(pos) instanceof FoundryTankEntity tank ? tank.flow(level, pos, side, stack) : stack;
    }
}
