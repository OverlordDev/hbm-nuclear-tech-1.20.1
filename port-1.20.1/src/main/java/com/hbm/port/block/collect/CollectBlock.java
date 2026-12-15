package com.hbm.port.block.collect;

import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class CollectBlock extends Block implements EntityBlock {
    static final IntegerProperty ROTATION = BlockStateProperties.ROTATION_16;
    private static final VoxelShape BOBBLE = box(5.5, 0, 5.5, 10.5, 10, 10.5);
    final CollectType type;

    CollectBlock(CollectType type) {
        super(Properties.of().strength(0, 0).noOcclusion().sound(type.plushie() ? SoundType.WOOL : SoundType.STONE)
                .mapColor(type.plushie() ? MapColor.WOOL : MapColor.METAL));
        this.type = type;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROTATION);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(ROTATION, Mth.floor((context.getRotation() + 180) * 16 / 360 + .5) & 15);
    }

    @Override public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(ROTATION, rotation.rotate(state.getValue(ROTATION), 16));
    }

    @Override public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(ROTATION, mirror.mirror(state.getValue(ROTATION), 16));
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return type.plushie() ? Shapes.block() : BOBBLE;
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Display(pos, state); }

    static final class Display extends BlockEntity {
        int squish;
        Display(BlockPos pos, BlockState state) { super(CollectRegistration.DISPLAY.get(), pos, state); }
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> entityType) {
        if (!level.isClientSide || !type.plushie()) return null;
        return (world, pos, current, entity) -> {
            if (entity instanceof Display display && display.squish > 0) display.squish--;
        };
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        if (type.plushie() && type.inscription != null) lines.add(Component.literal(type.inscription));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            if (!type.plushie()) CollectClient.inspect(type);
            else if (level.getBlockEntity(pos) instanceof Display display) display.squish = 11;
        } else if (type.plushie()) {
            boolean howl = type == CollectType.HUNDUN;
            HbmSounds.play(level, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5,
                    howl ? "block.hunduns_magnificent_howl" : "block.squeakyToy", howl ? 100F : .25F, 1F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && !player.isCreative() && level.getBlockEntity(pos) instanceof Display) {
            level.addFreshEntity(new ItemEntity(level, pos.getX() + .5, pos.getY(), pos.getZ() + .5, new ItemStack(this), 0, 0, 0));
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state, BlockEntity entity, ItemStack tool) {
        player.awardStat(Stats.BLOCK_MINED.get(this));
        player.causeFoodExhaustion(.025F);
    }
}
