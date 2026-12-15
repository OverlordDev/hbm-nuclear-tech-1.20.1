package com.hbm.port.block.legacy2;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineDiFurnaceExtension}: the blast furnace extension
 * placed above the furnace. The original is a custom-rendered non-opaque full-cube collision
 * block (the model is a tapered hood, see {@link LegacyDiFurnaceExtensionRenderer}) whose tile
 * entity is an inventory/fluid proxy to the furnace below. Right-clicking (not sneaking) opens the
 * core furnace GUI; shift-right-click passes. The port entity proxies the item capability to the
 * core; the fluid proxy is dropped because {@code TileEntityDiFurnace} has no fluid interface, so
 * the original proxy exposed zero tanks and never moved fluid.
 */
public class LegacyDiFurnaceExtensionBlock extends BaseEntityBlock {
    public LegacyDiFurnaceExtensionBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.ENTITYBLOCK_ANIMATED; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LegacyDiFurnaceExtensionEntity(pos, state); }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (level.getBlockEntity(pos.below()) instanceof LegacyDiFurnaceEntity furnace) {
            if (!level.isClientSide) player.openMenu(furnace);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    /** {@code MachineDiFurnaceExtension.getCore}: the tile entity one block below. */
    public static LegacyDiFurnaceEntity getCore(Level level, BlockPos pos) {
        if (level == null) return null;
        return level.getBlockEntity(pos.below()) instanceof LegacyDiFurnaceEntity furnace ? furnace : null;
    }
}
