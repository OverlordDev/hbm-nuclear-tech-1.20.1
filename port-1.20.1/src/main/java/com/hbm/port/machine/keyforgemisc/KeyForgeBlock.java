package com.hbm.port.machine.keyforgemisc;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineKeyForge}. The original is a plain
 * {@code BlockContainer} with the {@code machine_keyforge_side} texture on the four sides and the
 * dedicated top and bottom sprites; the port keeps that face split in the block model. The block
 * has no facing, no light level and no renderer.
 *
 * <p>Right-clicking opens the locksmith table unless the player is sneaking, exactly like the
 * original; breaking the block scatters the three slots.</p>
 */
public class KeyForgeBlock extends BaseEntityBlock {
    public KeyForgeBlock(Properties properties) {
        super(properties);
    }

    /** The original {@code tile.machine_keyforge.name} key. */
    @Override public String getDescriptionId() { return "tile.machine_keyforge.name"; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new KeyForgeEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, KeyForgeMiscRegistration.MACHINE_KEYFORGE_ENTITY.get(), KeyForgeEntity::serverTick);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof KeyForgeEntity keyforge) player.openMenu(keyforge);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof KeyForgeEntity keyforge) Containers.dropContents(level, pos, keyforge);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
