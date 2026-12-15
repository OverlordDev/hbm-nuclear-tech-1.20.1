package com.hbm.port.block.plants;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraftforge.common.IForgeShearable;
import net.minecraftforge.common.ToolActions;

final class BlockHangingVine extends Block implements IForgeShearable {
    static final IntegerProperty END = IntegerProperty.create("end", 0, 3);

    BlockHangingVine(Properties properties) { super(properties); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(END);
    }

    private BlockState appearance(LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        int end = below.isFaceSturdy(level, pos.below(), Direction.UP) ? 1 : below.is(this) ? 0 : below.isAir() ? 2 : 3;
        return defaultBlockState().setValue(END, end);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return appearance(context.getLevel(), context.getClickedPos());
    }

    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return above.is(this) || above.isFaceSturdy(level, pos.above(), Direction.UP);
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!state.canSurvive(level, pos)) level.removeBlock(pos, false);
        else if (from.equals(pos.below())) level.setBlock(pos, appearance(level, pos), UPDATE_CLIENTS);
    }

    @Override public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.setDeltaMovement(entity.getDeltaMovement().scale(0.5D));
        entity.fallDistance = 0F;
    }

    @Override public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) { return true; }

    @Override public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        ItemStack tool = player.getMainHandItem();
        return tool.canPerformAction(ToolActions.SHEARS_HARVEST) || tool.getEnchantmentLevel(Enchantments.SILK_TOUCH) > 0
                || super.canHarvestBlock(state, level, pos, player);
    }

    @Override public boolean isShearable(ItemStack item, Level level, BlockPos pos) { return true; }

    @Override public List<ItemStack> onSheared(Player player, ItemStack item, Level level, BlockPos pos, int fortune) {
        return List.of(new ItemStack(this));
    }
}
