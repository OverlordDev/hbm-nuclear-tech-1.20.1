package com.hbm.port.block.crate;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

final class BlockStorageCrate extends Block implements EntityBlock {
    final int size;

    BlockStorageCrate(Properties properties, int size) {
        super(properties);
        this.size = size;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrateEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof CrateEntity crate) crate.unpack(stack);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CrateEntity crate) crate.open(player, hand);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // Forge removes the block before playerDestroy evaluates loot. Decide whether to spill here,
    // keeping the detached entity intact for the ensuing player loot context.
    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean harvest, FluidState fluid) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CrateEntity crate) {
            if (CrateRegistration.KEEP_CONTENTS.get()) {
                crate.suppressSpill = !harvest || player.isCreative() || !StorageCrateItem.tooLarge(crate.pack(), player);
            } else {
                crate.suppressSpill = crate.locked();
                if (!harvest && !player.isCreative()) popResource(level, pos, new ItemStack(this));
            }
        }
        return super.onDestroyedByPlayer(state, level, pos, player, harvest, fluid);
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (!(params.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof Player)) return List.of();
        List<ItemStack> drops = super.getDrops(state, params);
        if (CrateRegistration.KEEP_CONTENTS.get() && params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CrateEntity crate
                && crate.suppressSpill) drops.replaceAll(stack -> stack.is(asItem()) ? crate.pack() : stack);
        return drops;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && !level.isClientSide && level.getBlockEntity(pos) instanceof CrateEntity crate) {
            if (!crate.suppressSpill) Containers.dropContents(level, pos, crate);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }
}
