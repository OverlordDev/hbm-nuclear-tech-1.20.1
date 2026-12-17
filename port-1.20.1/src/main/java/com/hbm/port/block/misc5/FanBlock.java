package com.hbm.port.block.misc5;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Port of {@code com.hbm.blocks.machine.MachineFan}: a redstone powered fan that pushes (or, in suck mode, pulls)
 * everything in a ten block line in front of it. Placed like a piston (facing the placer). Screwdriver flips the
 * direction, hand drill toggles the distance falloff and the defuser toggles suck mode.
 */
public final class FanBlock extends BaseEntityBlock implements ISpecialToolable {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public FanBlock() {
        super(Properties.of().strength(5F, 10F).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion());
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FanEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == Misc5Registration.FAN_ENTITY.get() ? (lvl, pos, st, be) -> ((FanEntity) be).tick(lvl, pos, st) : null;
    }

    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX, float hitY, float hitZ,
            SpecialToolType tool) {
        BlockState state = level.getBlockState(pos);
        if (tool == SpecialToolType.SCREWDRIVER) {
            if (!level.isClientSide) level.setBlock(pos, state.setValue(FACING, state.getValue(FACING).getOpposite()), 3);
            return true;
        }
        if (!(level.getBlockEntity(pos) instanceof FanEntity fan)) return false;
        if (tool == SpecialToolType.HAND_DRILL) {
            fan.falloff = !fan.falloff;
            this.message(level, player, pos, fan, fan.falloff ? "block.hbm.fan.falloffOn" : "block.hbm.fan.falloffOff");
            return true;
        }
        if (tool == SpecialToolType.DEFUSER) {
            fan.suck = !fan.suck;
            this.message(level, player, pos, fan, fan.suck ? "block.hbm.fan.suckOn" : "block.hbm.fan.suckOff");
            return true;
        }
        return false;
    }

    private void message(Level level, Player player, BlockPos pos, FanEntity fan, String key) {
        fan.setChanged();
        if (level.isClientSide) return;
        level.sendBlockUpdated(pos, fan.getBlockState(), fan.getBlockState(), 3);
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD), true);
        level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.UI_BUTTON_CLICK.value(),
                SoundSource.BLOCKS, 0.5F, 0.5F);
    }
}
