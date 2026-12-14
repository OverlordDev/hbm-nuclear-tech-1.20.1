package com.hbm.port.block.crate;

import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code BlockSupplyCrate}: a non-opaque crate with an unbounded list of items instead of an
 * inventory. Harvesting packs the list into the dropped crate item ({@code slotN} + {@code amount}),
 * while a crowbar empties the list onto the ground and removes the crate with no drop.
 */
final class SupplyCrateBlock extends BaseEntityBlock {
    SupplyCrateBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SupplyCrateEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof SupplyCrateEntity crate) crate.unpack(stack);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.getItemInHand(hand).is(CrateRegistration.CROWBAR.get())) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof SupplyCrateEntity crate) {
                for (ItemStack item : crate.items) {
                    if (!item.isEmpty()) CrateLoot.eject(level, pos, level.random, item);
                }
            }
            level.removeBlock(pos, false);
            HbmSounds.play(level, pos.getX(), pos.getY(), pos.getZ(), "block.crateBreak", .5F, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // Original removedByPlayer: only a surviving player harvest spawns the packed crate; creative,
    // non-player and non-harvest removals drop nothing (getItemDropped returned null).
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (!(params.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof Player)) return List.of();
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof SupplyCrateEntity crate) {
            drops.replaceAll(stack -> stack.is(asItem()) ? crate.pack() : stack);
        }
        return drops;
    }
}
