package com.hbm.port.block.drone;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

final class DroneLinker extends Item {
    DroneLinker() { super(new Properties().stacksTo(1)); }

    @Override public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockEntity(pos) instanceof DroneLinkable endpoint)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack stack = context.getItemInHand();
        if (!stack.hasTag()) {
            message(context.getPlayer(), "Set initial position!", ChatFormatting.AQUA);
        } else {
            CompoundTag tag = stack.getTag();
            BlockPos previous = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
            if (level.getBlockEntity(previous) instanceof DroneLinkable source) {
                BlockPos point = endpoint.getPoint();
                source.setNextTarget(point.getX(), point.getY(), point.getZ());
                message(context.getPlayer(), "Link set!", ChatFormatting.AQUA);
            } else message(context.getPlayer(), "Previous link lost!", ChatFormatting.RED);
        }
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt("x", pos.getX());
        tag.putInt("y", pos.getY());
        tag.putInt("z", pos.getZ());
        return InteractionResult.CONSUME;
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && stack.hasTag()) {
            stack.setTag(null);
            message(player, "Position cleared!", ChatFormatting.GREEN);
        }
        return InteractionResultHolder.pass(stack);
    }

    private void message(Player player, String text, ChatFormatting color) {
        if (player != null) player.displayClientMessage(Component.literal("[").append(getDescription()).append("] ")
                .withStyle(ChatFormatting.DARK_AQUA).append(Component.literal(text).withStyle(color)), false);
    }
}
