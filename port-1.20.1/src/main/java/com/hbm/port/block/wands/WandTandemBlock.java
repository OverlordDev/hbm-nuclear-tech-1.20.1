package com.hbm.port.block.wands;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Port of {@code com.hbm.blocks.generic.BlockWandTandem}. */
public class WandTandemBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    WandTandemBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, WandUtil.pistonOrientation(context));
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
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WandTandemEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != WandsRegistration.WAND_TANDEM_ENTITY.get() ? null
                : (l, p, s, t) -> ((WandTandemEntity) t).serverTick();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WandTandemEntity tandem)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() == Items.PAPER) {
            if (!level.isClientSide) {
                WandTandemEntity.copyMode = true;
                if (!held.hasTag()) {
                    var tag = new net.minecraft.nbt.CompoundTag();
                    tandem.writeToNbt(tag, true);
                    held.setTag(tag);
                } else {
                    tandem.readFromNbt(held.getTag(), true);
                    tandem.setChanged();
                    level.sendBlockUpdated(pos, state, state, 3);
                }
                WandTandemEntity.copyMode = false;
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        Block block = WandUtil.blockFromStack(held);
        if (block == WandsRegistration.WAND_AIR.get()) block = Blocks.AIR;
        if (block != null && !WandUtil.isStructureBlock(block, false)) {
            if (!level.isClientSide) {
                tandem.replaceBlock = block;
                tandem.replaceMeta = 0;
                tandem.setChanged();
                level.sendBlockUpdated(pos, state, state, 3);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!held.isEmpty() && held.getItem() == WandsRegistration.WAND_S_ITEM.get()) return InteractionResult.PASS;
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WandTandemScreen.open(level, pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
