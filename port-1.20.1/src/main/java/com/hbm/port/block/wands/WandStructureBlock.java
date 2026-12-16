package com.hbm.port.block.wands;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Port of {@code com.hbm.blocks.generic.BlockWandStructure} (metadata 0 save, 1 load). */
public class WandStructureBlock extends Block implements EntityBlock {
    public static final BooleanProperty LOAD = BooleanProperty.create("load");

    WandStructureBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LOAD, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOAD);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WandStructureEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WandStructureEntity structure)) return InteractionResult.PASS;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            ItemStack held = player.getItemInHand(hand);
            Block block = WandUtil.blockFromStack(held);
            if (block != null && !WandUtil.isStructureBlock(block, true)) {
                WandUtil.BlockMeta bm = new WandUtil.BlockMeta(block, 0);
                if (structure.blacklist.contains(bm)) structure.blacklist.remove(bm);
                else structure.blacklist.add(bm);
                structure.setChanged();
                level.sendBlockUpdated(pos, state, state, 3);
            }
        }
        if (level.isClientSide && WandUtil.blockFromStack(player.getItemInHand(hand)) == null) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WandStructureScreen.open(level, pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
