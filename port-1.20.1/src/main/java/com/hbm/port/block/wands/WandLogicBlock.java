package com.hbm.port.block.wands;

import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.radio.LogicBlockActions;
import com.hbm.port.block.radio.LogicBlockConditions;
import com.hbm.port.block.radio.LogicBlockInteractions;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Port of {@code com.hbm.blocks.generic.BlockWandLogic}. */
public class WandLogicBlock extends Block implements EntityBlock, ISpecialToolable, BombBlock {
    public static final IntegerProperty ROTATION = IntegerProperty.create("rotation", 0, 3);

    WandLogicBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ROTATION, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROTATION);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        if (player == null) return defaultBlockState();
        return defaultBlockState().setValue(ROTATION, WandUtil.legacyRotationMeta(WandUtil.yawQuadrant(player.getYRot())));
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (placer == null || !(level.getBlockEntity(pos) instanceof WandLogicEntity logic)) return;
        int i = WandUtil.yawQuadrant(placer.getYRot());
        logic.placedRotation = switch (i) {
            case 0 -> Direction.SOUTH.get3DDataValue();
            case 1 -> Direction.WEST.get3DDataValue();
            case 2 -> Direction.NORTH.get3DDataValue();
            default -> Direction.EAST.get3DDataValue();
        };
        logic.setChanged();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WandLogicEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != WandsRegistration.WAND_LOGIC_ENTITY.get() ? null
                : (l, p, s, t) -> ((WandLogicEntity) t).serverTick();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WandLogicEntity logic)) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.isEmpty() && stack.getItem() instanceof BlockItem item && !player.isShiftKeyDown()) {
            Block block = item.getBlock();
            if (block != this && block.defaultBlockState().isSolidRender(level, pos)) {
                if (!level.isClientSide) {
                    logic.disguise = block;
                    logic.disguiseMeta = 0;
                    logic.setChanged();
                    level.sendBlockUpdated(pos, state, state, 3);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX, float hitY,
            float hitZ, SpecialToolType tool) {
        if (!(level.getBlockEntity(pos) instanceof WandLogicEntity logic)) return false;
        switch (tool) {
            case SCREWDRIVER: {
                List<String> names = LogicBlockActions.getActionNames();
                int index = names.indexOf(logic.actionID);
                index += player.isShiftKeyDown() ? -1 : 1;
                index = Mth.clamp(index, 0, names.size() - 1);
                if (!level.isClientSide) {
                    logic.actionID = names.get(index);
                    logic.setChanged();
                }
                return true;
            }
            case DEFUSER: {
                List<String> names = LogicBlockConditions.getConditionNames();
                int index = names.indexOf(logic.conditionID);
                index += player.isShiftKeyDown() ? -1 : 1;
                index = Mth.clamp(index, 0, names.size() - 1);
                if (!level.isClientSide) {
                    logic.conditionID = names.get(index);
                    logic.setChanged();
                }
                return true;
            }
            case HAND_DRILL: {
                List<String> names = LogicBlockInteractions.getInteractionNames();
                int index = names.indexOf(logic.interactionID);
                index += player.isShiftKeyDown() ? -1 : 1;
                index = Mth.clamp(index, 0, names.size() - 1);
                if (!level.isClientSide) {
                    logic.interactionID = names.get(index);
                    logic.setChanged();
                }
                return true;
            }
            default:
                return false;
        }
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof WandLogicEntity logic)) return BombReturnCode.UNDEFINED;
        if (!level.isClientSide) {
            logic.triggerReplace = true;
            logic.setChanged();
        }
        return BombReturnCode.TRIGGERED;
    }
}
