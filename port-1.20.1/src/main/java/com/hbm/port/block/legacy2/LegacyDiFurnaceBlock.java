package com.hbm.port.block.legacy2;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineDiFurnace}: the legacy blast furnace. The original
 * registered {@code machine_difurnace_off} and {@code machine_difurnace_on} (light 15) as two
 * blocks sharing {@code TileEntityDiFurnace}; the port registers only
 * {@code machine_difurnace_off} with the {@link #LIT} property and light level 15 when lit, like
 * the port's brick furnace.
 *
 * <p>The original {@code getIcon(IBlockAccess)} reads the block above at render time and swaps to
 * the tall front/side textures with a firebrick top when it is the extension; that is modelled by
 * the derived {@link #COVERED} property, refreshed from {@code updateShape} when the block above
 * changes. Facing metadata 2..5 maps to the horizontal facing property. Particles and the
 * extension's smoke height offset follow {@code randomDisplayTick}.</p>
 */
public class LegacyDiFurnaceBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty COVERED = BooleanProperty.create("covered");

    public LegacyDiFurnaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(COVERED, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, LIT, COVERED); }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(COVERED, context.getLevel().getBlockState(context.getClickedPos().above()).is(Legacy2Registration.MACHINE_DIFURNACE_EXTENSION.get()));
    }

    @Override public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (direction == Direction.UP) {
            return state.setValue(COVERED, neighborState.is(Legacy2Registration.MACHINE_DIFURNACE_EXTENSION.get()));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LegacyDiFurnaceEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Legacy2Registration.DIFURNACE_ENTITY.get(), LegacyDiFurnaceEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (stack.hasCustomHoverName() && level.getBlockEntity(pos) instanceof LegacyDiFurnaceEntity furnace) {
            furnace.setCustomName(stack.getHoverName().getString());
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LegacyDiFurnaceEntity furnace) player.openMenu(furnace);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof LegacyDiFurnaceEntity furnace) Containers.dropContents(level, pos, furnace);
            super.onRemove(state, level, pos, newState, moving);
        }
    }

    @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        Direction facing = state.getValue(FACING);
        double x0 = pos.getX() + 0.5D;
        double y0 = pos.getY() + 0.25D + random.nextFloat() * 6.0F / 16.0F;
        double z0 = pos.getZ() + 0.5D;
        double sideRand = random.nextFloat() * 0.5F - 0.25F;
        double xOff = random.nextFloat() * 0.375F + 0.3125F;
        double zOff = random.nextFloat() * 0.375F + 0.3125F;
        double smokeY = pos.getY() + 1;
        if (state.getValue(COVERED)) smokeY += 1;
        double flameX = x0 + (facing == Direction.EAST ? 0.52D : facing == Direction.WEST ? -0.52D : sideRand);
        double flameZ = z0 + (facing == Direction.SOUTH ? 0.52D : facing == Direction.NORTH ? -0.52D : sideRand);
        level.addParticle(ParticleTypes.FLAME, flameX, y0, flameZ, 0.0D, 0.0D, 0.0D);
        level.addParticle(ParticleTypes.SMOKE, pos.getX() + xOff, smokeY, pos.getZ() + zOff, 0.0D, 0.0D, 0.0D);
    }
}
