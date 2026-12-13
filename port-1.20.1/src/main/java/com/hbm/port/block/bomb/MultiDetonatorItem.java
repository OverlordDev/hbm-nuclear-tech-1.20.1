package com.hbm.port.block.bomb;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.tool.ItemMultiDetonator}: the "remote" detonator.
 *
 * <p>Sneak-right-click a block appends its coordinates to the original {@code xValues},
 * {@code yValues} and {@code zValues} int arrays; right-click triggers every linked block and
 * reports {@code Triggered n/total!}; sneak-right-click in the air clears the arrays. Stack size 1,
 * no durability, no range limit, exactly the original.</p>
 */
public class MultiDetonatorItem extends Item {
    public static final String KEY_X = "xValues";
    public static final String KEY_Y = "yValues";
    public static final String KEY_Z = "zValues";

    public MultiDetonatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        addLocation(context.getItemInHand(), context.getClickedPos());
        if (!context.getLevel().isClientSide) {
            player.displayClientMessage(prefix().append(Component.literal("Position added!")
                    .withStyle(ChatFormatting.GREEN)), false);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        List<BlockPos> locations = getLocations(stack);
        if (locations.isEmpty()) {
            if (!level.isClientSide) player.displayClientMessage(prefix().append(
                    Component.literal("No position set!").withStyle(ChatFormatting.RED)), false);
            return InteractionResultHolder.success(stack);
        }
        if (player.isShiftKeyDown()) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putIntArray(KEY_X, new int[0]);
            tag.putIntArray(KEY_Y, new int[0]);
            tag.putIntArray(KEY_Z, new int[0]);
            if (!level.isClientSide) player.displayClientMessage(prefix().append(
                    Component.literal("Locations cleared!").withStyle(ChatFormatting.RED)), false);
            return InteractionResultHolder.success(stack);
        }
        if (!level.isClientSide) {
            int success = 0;
            for (BlockPos pos : locations) {
                if (level.getBlockState(pos).getBlock() instanceof BombBlock bomb
                        && bomb.detonatorTriggerable()
                        && bomb.explode(level, pos).wasSuccessful()) {
                    success++;
                }
            }
            player.displayClientMessage(prefix().append(Component.literal(
                    "Triggered " + success + "/" + locations.size() + "!").withStyle(ChatFormatting.YELLOW)),
                    false);
        }
        return InteractionResultHolder.success(stack);
    }

    public static void addLocation(ItemStack stack, BlockPos pos) {
        CompoundTag tag = stack.getOrCreateTag();
        int[] xs = tag.getIntArray(KEY_X);
        int[] ys = tag.getIntArray(KEY_Y);
        int[] zs = tag.getIntArray(KEY_Z);
        tag.putIntArray(KEY_X, append(xs, pos.getX()));
        tag.putIntArray(KEY_Y, append(ys, pos.getY()));
        tag.putIntArray(KEY_Z, append(zs, pos.getZ()));
    }

    public static List<BlockPos> getLocations(ItemStack stack) {
        List<BlockPos> locations = new ArrayList<>();
        CompoundTag tag = stack.getTag();
        if (tag == null) return locations;
        int[] xs = tag.getIntArray(KEY_X);
        int[] ys = tag.getIntArray(KEY_Y);
        int[] zs = tag.getIntArray(KEY_Z);
        int count = Math.min(xs.length, Math.min(ys.length, zs.length));
        for (int i = 0; i < count; i++) locations.add(new BlockPos(xs[i], ys[i], zs[i]));
        return locations;
    }

    private static int[] append(int[] values, int value) {
        int[] result = Arrays.copyOf(values, values.length + 1);
        result[values.length] = value;
        return result;
    }

    private static MutableComponent prefix() {
        return Component.literal("[").withStyle(ChatFormatting.DARK_AQUA)
                .append(Component.translatable("item.hbm.detonator_multi")
                        .withStyle(ChatFormatting.DARK_AQUA))
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        tooltip.add(Component.literal("Shift right-click block to add position,"));
        tooltip.add(Component.literal("right-click to detonate!"));
        tooltip.add(Component.literal("Shift right-click in the air to clear positions."));
        List<BlockPos> locations = getLocations(stack);
        if (locations.isEmpty()) {
            tooltip.add(Component.literal("No position set!").withStyle(ChatFormatting.RED));
        } else {
            for (BlockPos pos : locations) {
                tooltip.add(Component.literal(pos.getX() + " / " + pos.getY() + " / " + pos.getZ())
                        .withStyle(ChatFormatting.YELLOW));
            }
        }
    }
}
