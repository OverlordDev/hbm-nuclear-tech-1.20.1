package com.hbm.port.block.kits;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

/**
 * Port of {@code ModBlocks.statue_elb_f} / {@code BlockDecoBlockAlt} ({@code DecoBlockAlt}):
 * hardness and resistance infinite, light level 1, half-block collision box, red key
 * (cracked key consumed) removes it, and the {@code TileEntityDecoBlockAltF} tick heals and
 * feeds players within four blocks. 1.7.10 registered this NEI-hidden block under the
 * unlocalized name {@code #undef}, which is not a legal 1.20.1 resource location; the port uses
 * the original Java field name {@code statue_elb_f}. Its original {@code ModelStatue} TESR is
 * not ported, so the block renders with the original {@code code} texture cube.
 */
public class StatueBlock extends BaseEntityBlock {
    public static final IntegerProperty ROTATION = IntegerProperty.create("rotation", 0, 3);
    private static final VoxelShape SHAPE = Shapes.box(0D, 0D, 0D, 1D, 0.5D, 1D);

    public StatueBlock(Properties properties) {
        super(properties.lightLevel(state -> 1));
        registerDefaultState(defaultBlockState().setValue(ROTATION, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(ROTATION);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, net.minecraft.world.level.BlockGetter level,
            BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StatueEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return createTickerHelper(type, com.hbm.port.item.kits.KitRegistration.STATUE_ENTITY.get(), StatueEntity::tick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        boolean cracked = held.is(BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "key_red_cracked")));
        boolean redKey = cracked || held.is(BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "key_red")));
        if (!redKey) return InteractionResult.PASS;
        if (cracked && !player.getAbilities().instabuild) held.shrink(1);
        level.destroyBlock(pos, true);
        return InteractionResult.CONSUME;
    }
}
