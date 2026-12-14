package com.hbm.port.machine.autosawicf;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineAutosaw}. The block is a plain single-block
 * container: the multiblock handler never sees it and the original has no shells.
 *
 * <p>Right-clicking with a fluid identifier retypes the fuel tank when the chosen fluid is one of
 * the five accepted fuels and prints the original "Changed type to ...!" chat line; the screwdriver
 * toggles {@code isSuspended} through {@link ISpecialToolable}, exactly like
 * {@code MachineAutosaw.onScrew}. The look-overlay of {@code ILookOverlay.printHook} has no 1.20.1
 * counterpart in the port and is not ported (the same tank line is visible in the F3 debug screen
 * through the block entity NBT).</p>
 */
public class AutosawBlock extends BaseEntityBlock implements ISpecialToolable {
    public AutosawBlock(Properties properties) { super(properties); }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AutosawEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, AutosawIcfRegistration.MACHINE_AUTOSAW_ENTITY.get(), AutosawEntity::serverTick);
    }

    /** {@code MachineAutosaw.onBlockActivated}: only the fluid identifier does something useful. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof ItemFluidIdentifier)) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof AutosawEntity saw)) return InteractionResult.PASS;

        HbmFluid type = ItemFluidIdentifier.getPrimary(held);
        if (!saw.acceptedFuels.contains(type)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            saw.tank.setTankType(type);
            saw.setChanged();
            player.displayClientMessage(Component.literal("Changed type to ").withStyle(ChatFormatting.YELLOW)
                    .append(Component.translatable(type.getUnlocalizedName()))
                    .append(Component.literal("!")), false);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** {@code MachineAutosaw.onScrew}: the screwdriver flips the suspended flag. */
    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX, float hitY,
            float hitZ, SpecialToolType tool) {
        if (tool != SpecialToolType.SCREWDRIVER) return false;
        if (!(level.getBlockEntity(pos) instanceof AutosawEntity saw)) return false;
        if (!level.isClientSide) {
            saw.isSuspended = !saw.isSuspended;
            saw.setChanged();
            player.displayClientMessage(Component.translatable("block.hbm.machine_autosaw.suspended")
                    .withStyle(saw.isSuspended ? ChatFormatting.RED : ChatFormatting.GREEN), true);
        }
        return true;
    }
}
