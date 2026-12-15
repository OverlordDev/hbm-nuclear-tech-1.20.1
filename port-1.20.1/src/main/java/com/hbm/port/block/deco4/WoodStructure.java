package com.hbm.port.block.deco4;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class WoodStructure extends Block {
    enum Kind { ROOF, SCAFFOLD, CEILING }
    private final Kind kind;
    private static final VoxelShape ROOF = box(0, 0, 0, 16, 3, 16);
    private static final VoxelShape FRAME = box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape CEILING = box(0, 14, 0, 16, 16, 16);
    private static final BooleanProperty[] LINKS = {BlockStateProperties.UP, BlockStateProperties.NORTH,
            BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST};

    WoodStructure(Kind kind) {
        super(Properties.of().strength(5, 15).sound(SoundType.WOOD).ignitedByLava().noOcclusion());
        this.kind = kind;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LINKS);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state = defaultBlockState();
        for (Direction side : Direction.values()) {
            if (side != Direction.DOWN) state = link(state, side, ctx.getLevel().getBlockState(ctx.getClickedPos().relative(side)));
        }
        return state;
    }

    private BlockState link(BlockState state, Direction side, BlockState neighbor) {
        if (kind == Kind.CEILING || side == Direction.DOWN || kind == Kind.ROOF && side.getAxis() != Direction.Axis.X) return state;
        return state.setValue(LINKS[side.ordinal() - 1], neighbor.is(this));
    }

    @Override public BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos other) {
        return link(state, side, neighbor);
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (kind) { case ROOF -> ROOF; case SCAFFOLD -> Shapes.block(); case CEILING -> CEILING; };
    }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind == Kind.SCAFFOLD ? FRAME : getShape(state, level, pos, context);
    }

    @Override public VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return kind == Kind.SCAFFOLD ? box(0, 14, 0, 16, 16, 16) : Shapes.empty();
    }

    @Override public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return kind == Kind.SCAFFOLD && entity instanceof Player;
    }

    @Override public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (kind != Kind.SCAFFOLD || !(entity instanceof Player player)) return;
        // The player's bounding box touches the frame while their feet are in the adjacent block.
        var motion = player.getDeltaMovement();
        double y = player.horizontalCollision ? 0.2 : Math.max(motion.y, player.isShiftKeyDown() ? 0 : -0.15);
        player.setDeltaMovement(Mth.clamp(motion.x, -0.15, 0.15), y, Mth.clamp(motion.z, -0.15, 0.15));
        player.fallDistance = 0;
    }
}
