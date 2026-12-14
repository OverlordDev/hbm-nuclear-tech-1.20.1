package com.hbm.port.machine.ammopress;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code MachineAutocrafter}. A single block, material iron, hardness 10, resistance 20,
 * with the original {@code machine_autocrafter_top/side/bottom} textures.
 */
public class AutocrafterBlock extends BaseEntityBlock {
    public AutocrafterBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AutocrafterEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, AmmoPressRegistration.AUTOCRAFTER_ENTITY.get(), AutocrafterEntity::tick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AutocrafterEntity crafter && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, crafter, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Original {@code breakBlock} drops slots 10..20 only; the nine template slots and the preview
     * are lost. The random scatter offsets are replaced by a centred drop.
     */
    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof AutocrafterEntity crafter) {
            for (int slot = AutocrafterEntity.RECIPE_SLOT; slot < AutocrafterEntity.SLOT_COUNT; slot++) {
                ItemStack stack = crafter.getItem(slot);
                if (stack.isEmpty()) continue;
                Block.popResource(level, pos, stack.copy());
                crafter.setItem(slot, ItemStack.EMPTY);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
