package com.hbm.port.block.crane;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.network.BlockCraneBase}: material iron, hardness 5, resistance 10,
 * six-direction facing placed like {@code BlockPistonBase.determineOrientation}, the screwdriver
 * input/output edit, GUI opening and the content drop.
 *
 * <p>The two-mode face renderer of the original ({@code getIcon} switching between the in/out and
 * the twelve directional overlays) is replaced by six static cube models per block; the output
 * override is still kept and used for item movement but is not drawn as a rotated overlay. The
 * {@code ItemTooling}/{@code ItemConveyorWand} early-outs collapse into the screwdriver dispatch
 * through {@link ISpecialToolable}.</p>
 */
public abstract class CraneBlock extends BaseEntityBlock implements ISpecialToolable {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    protected CraneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    /** {@code BlockPistonBase.determineOrientation}: the face points at the placing player. */
    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        Direction facing = Direction.NORTH;
        if (player != null) {
            if (Math.abs(player.getX() - pos.getX()) < 2.0D && Math.abs(player.getZ() - pos.getZ()) < 2.0D) {
                double eye = player.getY() + 1.82D;
                if (eye - pos.getY() > 2.0D) return defaultBlockState().setValue(FACING, Direction.UP);
                if (pos.getY() - eye > 0.0D) return defaultBlockState().setValue(FACING, Direction.DOWN);
            }
            facing = Direction.fromYRot(player.getYRot()).getOpposite();
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    /** {@code BlockCraneBase.onBlockActivated}: sneak keeps the block free for the screwdriver. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof CraneBlockEntity crane)) return InteractionResult.PASS;
        if (!(crane instanceof net.minecraft.world.MenuProvider provider)) return InteractionResult.PASS;
        if (!level.isClientSide) player.openMenu(provider);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** {@code BlockCraneBase.onScrew}: plain click sets the input, shift-click the output override. */
    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX, float hitY,
            float hitZ, SpecialToolType tool) {
        if (tool != SpecialToolType.SCREWDRIVER) return false;
        if (!(level.getBlockEntity(pos) instanceof CraneBlockEntity crane)) return false;
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) crane.setOutputOverride(side);
            else crane.setInput(side);
        }
        return true;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof CraneBlockEntity crane) crane.dropOnBreak();
            super.onRemove(state, level, pos, newState, moving);
        }
    }
}
