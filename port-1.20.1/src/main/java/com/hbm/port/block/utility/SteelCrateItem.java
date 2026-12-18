package com.hbm.port.block.utility;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.network.NetworkHooks;

final class SteelCrateItem extends BlockItem {
    SteelCrateItem(Block block) { super(block, new Properties()); }

    @Override public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() != null && !context.getPlayer().isShiftKeyDown()) return InteractionResult.PASS;
        return super.useOn(context);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getCount() != 1) return InteractionResultHolder.pass(stack);
        if (player instanceof ServerPlayer server) {
            Held crate = new Held(player, hand);
            NetworkHooks.openScreen(server, crate, buf -> {
                buf.writeBoolean(true);
                buf.writeEnum(hand);
            });
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** The original crate tooltip: up to ten stacks of what is inside, then "...and N more." */
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        CompoundTag data = BlockItem.getBlockEntityData(stack);
        if (data == null) return;
        if (data.getBoolean("spiders")) {
            lines.add(Component.literal("Skittering emanates from within...").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            return;
        }
        NonNullList<ItemStack> items = NonNullList.withSize(54, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(data, items);
        int count = 0;
        for (ItemStack item : items) {
            if (item.isEmpty()) continue;
            if (++count > 10) continue;
            if (count == 1) lines.add(Component.literal("Contains:").withStyle(ChatFormatting.AQUA));
            lines.add(Component.literal(" - ").append(item.getHoverName())
                    .append(item.getCount() > 1 ? " x" + item.getCount() : "").withStyle(ChatFormatting.AQUA));
        }
        if (count > 10) lines.add(Component.literal("...and " + (count - 10) + " more.").withStyle(ChatFormatting.AQUA));
    }

    static boolean oversized(CompoundTag tag) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            NbtIo.writeCompressed(tag, bytes);
            return bytes.size() > 6000;
        } catch (IOException ignored) {
            return false;
        }
    }

    static final class Held extends UtilityEntity {
        final ItemStack target;
        final int lockedSlot;
        Held(Player player, InteractionHand hand) {
            super(player.blockPosition(), UtilityRegistration.ALL.get("crate_steel").get().defaultBlockState());
            setLevel(player.level());
            target = player.getItemInHand(hand);
            lockedSlot = hand == InteractionHand.MAIN_HAND ? player.getInventory().selected : 40;
            CompoundTag tag = BlockItem.getBlockEntityData(target);
            if (tag != null) load(tag);
            if (target.hasCustomHoverName()) name = target.getHoverName();
        }
        @Override public boolean stillValid(Player player) {
            return player.getInventory().getItem(lockedSlot) == target && target.getCount() == 1;
        }
        @Override public void setChanged() {
            if (level == null || level.isClientSide || target == null) return;
            if (isEmpty() && !spiders) {
                target.removeTagKey("BlockEntityTag");
                target.removeTagKey("stacklock");
            } else {
                BlockItem.setBlockEntityData(target, getType(), saveWithoutMetadata());
                target.getOrCreateTag().putLong("stacklock", level.random.nextLong());
            }
        }
        @Override public void stopOpen(Player player) {
            super.stopOpen(player);
            if (target.hasTag() && oversized(target.getTag())) {
                player.displayClientMessage(Component.literal("Warning: Container NBT exceeds 6kB, contents will be ejected!"), false);
                Containers.dropContents(level, player.blockPosition(), this);
            }
            setChanged();
        }
    }
}
