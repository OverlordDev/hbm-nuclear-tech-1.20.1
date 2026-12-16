package com.hbm.port.machine.bedrock;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.machine.excavator.ItemDrillbit;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code BlockBedrockOreTE}: unbreakable bedrock carrying a {@link BedrockOreEntity}.
 *
 * <p>The original properties are kept: {@code Material.rock} (stone sound), unbreakable, blast
 * resistance 1,000,000, no creature spawning and no drops ({@code getItemDropped} returns null,
 * ported as {@code noLootTable}). The original customises a block in creative mode only: a drill
 * bit sets the tier, a fluid container sets the acid requirement and anything else becomes the
 * resource stack with a fresh random overlay shape. The two-pass coloured overlay rendering
 * (bedrock pass plus the tinted {@code ore_random_*} pass) has no 1.20.1 cube-model equivalent and
 * is documented in {@code merge/bedrock2/NOTES.md}; the block renders the bedrock pass.</p>
 */
public class BedrockOreBlock extends BaseEntityBlock {

    public BedrockOreBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BedrockOreEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean isPathfindable(BlockState state, net.minecraft.world.level.BlockGetter level,
            BlockPos pos, PathComputationType type) {
        return false;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() || !player.getAbilities().instabuild) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        if (level.getBlockEntity(pos) instanceof BedrockOreEntity ore) {
            if (stack.getItem() instanceof ItemDrillbit drillbit) {
                ore.tier = drillbit.type().tier;
            } else if (stack.getItem() instanceof FluidContainerItem) {
                HbmFluid fluid = FluidContainerItem.getFluid(stack);
                if (fluid != HbmFluids.NONE) {
                    ore.acidFluid = fluid;
                    ore.acidAmount = FluidContainerRegistry.getAmount(stack);
                }
            } else {
                ore.resource = stack.copy();
                ore.shape = level.random.nextInt(10);
            }
            ore.setChanged();
            level.sendBlockUpdated(pos, state, state, 2);
        }
        return InteractionResult.CONSUME;
    }

    /** {@code canCreatureSpawn}: false in the original. */
    public boolean canCreatureSpawn(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return false;
    }
}
