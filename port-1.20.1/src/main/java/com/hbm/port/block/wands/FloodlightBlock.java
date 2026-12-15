package com.hbm.port.block.wands;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/** Port of {@code com.hbm.blocks.machine.Floodlight}. */
public class FloodlightBlock extends Block implements EntityBlock, ISpecialToolable {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /** Upper metadata bit 6/7: floor/ceiling mount with the 90-degree yaw variant. */
    public static final BooleanProperty HORIZONTAL = BooleanProperty.create("horizontal");

    FloodlightBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN).setValue(HORIZONTAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HORIZONTAL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace()).setValue(HORIZONTAL, false);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer != null) setAngle(level, pos, placer, true);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FloodlightEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != WandsRegistration.FLOODLIGHT_ENTITY.get() ? null
                : (l, p, s, t) -> ((FloodlightEntity) t).tick();
    }

    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX, float hitY,
            float hitZ, SpecialToolType tool) {
        if (tool != SpecialToolType.SCREWDRIVER) return false;
        if (!level.isClientSide) setAngle(level, pos, player, false);
        return true;
    }

    /** Original {@code Floodlight.setAngle}. */
    public static void setAngle(Level level, BlockPos pos, LivingEntity player, boolean updateMeta) {
        int i = Mth.floor(player.getYRot() * 4.0F / 360.0F + 0.5D) & 3;
        float rotation = player.getXRot();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof FloodlightBlock) || !(level.getBlockEntity(pos) instanceof FloodlightEntity floodlight)) return;
        int meta = state.getValue(FACING).get3DDataValue();
        boolean horizontal = updateMeta && (i == 0 || i == 2) && (meta == 0 || meta == 1);
        if (meta == 1 && (i == 0 || i == 1)) rotation = 180F - rotation;
        if (meta == 0 && (i == 0 || i == 3)) rotation = 180F - rotation;
        floodlight.rotation = -Math.round(rotation / 5F) * 5F;
        if (floodlight.isOn) floodlight.destroyLights();
        if (horizontal) {
            state = state.setValue(HORIZONTAL, true);
            level.setBlock(pos, state, 3);
            if (level.getBlockEntity(pos) instanceof FloodlightEntity current) {
                current.rotation = floodlight.rotation;
                current.isOn = floodlight.isOn;
                current.setChanged();
                level.sendBlockUpdated(pos, state, state, 3);
                return;
            }
        }
        floodlight.setChanged();
        level.sendBlockUpdated(pos, state, state, 3);
    }
}
