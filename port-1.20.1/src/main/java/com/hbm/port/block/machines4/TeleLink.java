package com.hbm.port.block.machines4;

import com.hbm.port.sound.HbmSounds;
import java.util.List;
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

final class TeleLink extends Item {
    TeleLink() { super(new Properties().stacksTo(1)); }

    static void store(ItemStack stack, BlockPos pos) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt("x", pos.getX());
        tag.putInt("y", pos.getY());
        tag.putInt("z", pos.getZ());
    }

    static BlockPos read(CompoundTag tag) { return new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z")); }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        var player = ctx.getPlayer();
        if (player == null || player.isShiftKeyDown()) return InteractionResult.PASS;
        Level level = ctx.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos pos = ctx.getClickedPos();
        ItemStack stack = ctx.getItemInHand();
        String message;
        if (level.getBlockEntity(pos) instanceof TeleporterEntity pad) {
            if (stack.getTag() == null || !stack.getTag().contains("dim")) {
                HbmSounds.playAt(player, "item.techBoop", 1, 1);
                player.sendSystemMessage(Component.literal("[TeleLink] No destination set!").withStyle(ChatFormatting.RED));
                return InteractionResult.PASS;
            }
            pad.link(read(stack.getTag()), TeleporterEntity.readDimension(stack.getTag()));
            message = "Teleporters destination has been set!";
        } else {
            store(stack, pos);
            TeleporterEntity.writeDimension(stack.getOrCreateTag(), level.dimension());
            message = "Set teleporter exit to " + pos.toShortString() + ".";
        }
        HbmSounds.playAt(player, "item.techBleep", 1, 1);
        player.sendSystemMessage(Component.literal("[TeleLink] " + message).withStyle(ChatFormatting.AQUA));
        return InteractionResult.CONSUME;
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        if (stack.getTag() == null || !stack.getTag().contains("dim")) lines.add(Component.literal("Select exit location first!").withStyle(ChatFormatting.RED));
        else {
            CompoundTag tag = stack.getTag();
            lines.add(Component.literal("X: " + tag.getInt("x")));
            lines.add(Component.literal("Y: " + tag.getInt("y")));
            lines.add(Component.literal("Z: " + tag.getInt("z")));
            lines.add(Component.literal("D: " + tag.get("dim").getAsString()));
        }
    }
}
