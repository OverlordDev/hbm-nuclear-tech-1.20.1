package com.hbm.port.machine.satellite;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Port of {@code com.hbm.items.tool.ItemSatDesignator}: right click ray traces up to 300 blocks
 * with the original 1.0 partial tick and hands the block face in front of the hit to the satellite
 * selected by the stack's frequency, through {@code SatelliteBase.onCoordAction}.
 */
public class SatDesignatorItem extends Item implements SatChip {
    /** {@code ItemSatDesignator}: {@code Library.rayTrace(player, 300, 1)}. */
    public static final int RANGE = 300;

    public SatDesignatorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            SatelliteBase satellite = SatelliteSavedData.get(level).getSatFromFreq(this.getFreq(stack));
            if (satellite != null) {
                HitResult hit = player.pick(RANGE, 1F, false);
                if (hit instanceof BlockHitResult blockHit) {
                    Direction side = blockHit.getDirection();
                    BlockPos pos = blockHit.getBlockPos().offset(side.getStepX(), side.getStepY(), side.getStepZ());
                    SatelliteControl.coordinateAction(level, satellite, player, pos.getX(), pos.getY(), pos.getZ());
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("satchip.frequency").append(Component.literal(": " + this.getFreq(stack)))
                .withStyle(ChatFormatting.AQUA));
    }
}
