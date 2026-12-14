package com.hbm.port.block.steel;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ItemGrateBlock extends Block {
    static final IntegerProperty HEIGHT = IntegerProperty.create("height", 0, 9);

    ItemGrateBlock(Properties properties) { super(properties); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HEIGHT);
    }

    private static boolean fits(Level level, BlockPos pos, boolean below, boolean placing) {
        BlockPos neighbor = below ? pos.below() : pos.above();
        BlockState state = level.getBlockState(neighbor);
        if (placing && state.isAir()) return false;
        VoxelShape shape = state.getCollisionShape(level, neighbor);
        return shape.isEmpty() || (below ? shape.max(Direction.Axis.Y) < 0.95 : shape.min(Direction.Axis.Y) > 0.05);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        int height = switch (ctx.getClickedFace()) {
            case DOWN -> 7;
            case UP -> 0;
            default -> (int) Math.floor((ctx.getClickLocation().y - pos.getY()) * 8);
        };
        if (ctx.isSecondaryUseActive() && (height == 0 || height == 7) && fits(ctx.getLevel(), pos, height == 0, true)) {
            height = height == 0 ? 9 : 8;
        }
        return defaultBlockState().setValue(HEIGHT, height);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        int height = state.getValue(HEIGHT);
        if (!level.isClientSide && height >= 8 && !fits(level, pos, height == 9, false)) level.destroyBlock(pos, true);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        int height = state.getValue(HEIGHT);
        float y = height == 9 ? -0.125F : height * 0.125F;
        return Shapes.box(0, y, 0, 1, y + 0.125F - 0.001F, 1);
    }

    @Override
    public VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return switch (state.getValue(HEIGHT)) {
            case 0 -> box(0, 0, 0, 16, 2, 16);
            case 7 -> box(0, 14, 0, 16, 16, 16);
            default -> Shapes.empty();
        };
    }

    private static boolean passes(Entity entity) { return entity instanceof ItemEntity || entity instanceof ExperienceOrb; }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return ctx instanceof EntityCollisionContext ec && passes(ec.getEntity()) ? Shapes.empty() : getShape(state, level, pos, ctx);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (passes(entity) && entity.getY() < pos.getY() + state.getValue(HEIGHT) * 0.125 + 0.375) {
            entity.setDeltaMovement(0, -0.25, 0);
            entity.setPos(entity.getX(), entity.getY() - 0.125, entity.getZ());
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".desc"));
    }
}
