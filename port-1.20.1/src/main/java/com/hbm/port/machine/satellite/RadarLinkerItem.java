package com.hbm.port.machine.satellite;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code com.hbm.items.tool.ItemRadarLinker} / {@code ItemCoordinateBase}: right click a
 * radar screen (or any cell of one) to save its core position in {@code posX}/{@code posY}/
 * {@code posZ}, with the original {@code X:}/{@code Y:}/{@code Z:} tooltip and the red
 * {@code No position set!} line.
 *
 * <p>The original accepted every {@code IRadarCommandReceiver} as well; that interface does not
 * exist in the port yet, so only the radar screen can be linked (documented in
 * {@code merge/satellite/NOTES.md}). The {@code techBleep} sound is not ported.</p>
 */
public class RadarLinkerItem extends Item {
    public RadarLinkerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** {@code ItemCoordinateBase.getPosition}: null while no target has been saved. */
    @Nullable
    public static BlockPos getPosition(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("posX") || !tag.contains("posZ")) return null;
        return new BlockPos(tag.getInt("posX"), tag.getInt("posY"), tag.getInt("posZ"));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockPos target = level.getBlockState(pos).getBlock() instanceof SatellitePartBlock
                ? SatellitePartBlock.core(pos, level.getBlockState(pos)) : pos;
        if (!(level.getBlockEntity(target) instanceof RadarScreenEntity)) return InteractionResult.PASS;

        if (!level.isClientSide) {
            CompoundTag tag = context.getItemInHand().getOrCreateTag();
            tag.putInt("posX", target.getX());
            tag.putInt("posY", target.getY());
            tag.putInt("posZ", target.getZ());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        BlockPos pos = getPosition(stack);
        if (pos != null) {
            tooltip.add(Component.literal("X: " + pos.getX()));
            tooltip.add(Component.literal("Y: " + pos.getY()));
            tooltip.add(Component.literal("Z: " + pos.getZ()));
        } else {
            tooltip.add(Component.literal("No position set!").withStyle(ChatFormatting.RED));
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) { return getPosition(stack) != null; }
}
