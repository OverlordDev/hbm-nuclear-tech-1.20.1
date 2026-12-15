package com.hbm.port.block.wands;

import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.item.lock.ItemLock;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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

/** Port of {@code com.hbm.blocks.generic.BlockWandLoot}. */
public class WandLootBlock extends Block implements EntityBlock, ISpecialToolable, BombBlock {
    public static final IntegerProperty ROTATION = IntegerProperty.create("rotation", 0, 3);

    WandLootBlock(Properties properties) {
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
        if (placer == null || !(level.getBlockEntity(pos) instanceof WandLootEntity loot)) return;
        loot.placedRotation = placer.getYRot();
        loot.setChanged();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WandLootEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != WandsRegistration.WAND_LOOT_ENTITY.get() ? null
                : (l, p, s, t) -> ((WandLootEntity) t).serverTick();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WandLootEntity loot)) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            Block block = getLootableBlock(held);
            if (block != null) {
                if (!level.isClientSide) {
                    loot.replaceBlock = block;
                    loot.replaceMeta = 0;
                    List<String> poolNames = WandLootEntity.getPoolNames(block == WandUtil.decoLoot());
                    if (!poolNames.contains(loot.poolName)) loot.poolName = poolNames.get(0);
                    loot.setChanged();
                    level.sendBlockUpdated(pos, state, state, 3);
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        if (held.getItem() instanceof ItemLock padlock && !level.isClientSide) {
            loot.lockMod = (float) padlock.lockMod;
            loot.lockCode = ItemLock.getPins(held);
            loot.setChanged();
            level.sendBlockUpdated(pos, state, state, 3);
        }
        return InteractionResult.PASS;
    }

    private static Block getLootableBlock(ItemStack stack) {
        Block block = WandUtil.blockFromStack(stack);
        if (block == null) return null;
        if (block == WandUtil.decoLoot()) return block;
        if (block instanceof EntityBlock entityBlock) {
            BlockState state = block.defaultBlockState();
            BlockEntity te = entityBlock.newBlockEntity(BlockPos.ZERO, state);
            if (te instanceof Container) return block;
        }
        return null;
    }

    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX, float hitY,
            float hitZ, SpecialToolType tool) {
        if (!(level.getBlockEntity(pos) instanceof WandLootEntity loot)) return false;
        if (tool != SpecialToolType.SCREWDRIVER && tool != SpecialToolType.HAND_DRILL && tool != SpecialToolType.DEFUSER) return false;
        if (!level.isClientSide) {
            switch (tool) {
                case SCREWDRIVER:
                    if (player.isShiftKeyDown()) {
                        loot.minItems--;
                        if (loot.minItems < 0) loot.minItems = 0;
                    } else {
                        loot.minItems++;
                        loot.maxItems = Math.max(loot.minItems, loot.maxItems);
                    }
                    break;
                case HAND_DRILL:
                    if (player.isShiftKeyDown()) {
                        loot.maxItems--;
                        if (loot.maxItems < 0) loot.maxItems = 0;
                        loot.minItems = Math.min(loot.minItems, loot.maxItems);
                    } else {
                        loot.maxItems++;
                    }
                    break;
                case DEFUSER: {
                    List<String> poolNames = WandLootEntity.getPoolNames(loot.replaceBlock == WandUtil.decoLoot());
                    int index = poolNames.indexOf(loot.poolName);
                    index += player.isShiftKeyDown() ? -1 : 1;
                    index = Mth.clamp(index, 0, poolNames.size() - 1);
                    loot.poolName = poolNames.get(index);
                    break;
                }
                default:
                    return false;
            }
            loot.setChanged();
        }
        return true;
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof WandLootEntity loot)) return BombReturnCode.UNDEFINED;
        if (!level.isClientSide) {
            loot.triggerReplace = true;
            loot.setChanged();
        }
        return BombReturnCode.TRIGGERED;
    }
}
