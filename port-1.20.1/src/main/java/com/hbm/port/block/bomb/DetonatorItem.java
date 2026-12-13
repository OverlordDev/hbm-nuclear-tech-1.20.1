package com.hbm.port.block.bomb;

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
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.items.tool.ItemDetonator}: sneak-right-click a block to link its
 * {@code x/y/z} into the item NBT, right-click to detonate the linked block.
 *
 * <p>Original values: stack size 1, no durability, no range limit (the "range" is whatever the
 * player can walk to), and the {@code x}, {@code y}, {@code z} integer NBT keys. The item only
 * triggers blocks implementing the old {@code IBomb} interface.</p>
 */
public class DetonatorItem extends Item {
    public static final String KEY_X = "x";
    public static final String KEY_Y = "y";
    public static final String KEY_Z = "z";

    public DetonatorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        CompoundTag tag = stack.getOrCreateTag();
        BlockPos pos = context.getClickedPos();
        tag.putInt(KEY_X, pos.getX());
        tag.putInt(KEY_Y, pos.getY());
        tag.putInt(KEY_Z, pos.getZ());
        if (!context.getLevel().isClientSide) {
            player.displayClientMessage(prefix().append(Component.literal("Position set!")
                    .withStyle(ChatFormatting.GREEN)), false);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(KEY_X)) {
            if (!level.isClientSide) player.displayClientMessage(prefix().append(
                    Component.literal("No position set!").withStyle(ChatFormatting.RED)), false);
            return InteractionResultHolder.success(stack);
        }
        BlockPos pos = new BlockPos(tag.getInt(KEY_X), tag.getInt(KEY_Y), tag.getInt(KEY_Z));
        if (!level.isClientSide) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BombBlock bomb && bomb.detonatorTriggerable()) {
                BombBlock.BombReturnCode code = bomb.explode(level, pos);
                player.displayClientMessage(prefix().append(Component.translatable(
                        code.getUnlocalizedMessage()).withStyle(code.wasSuccessful()
                        ? ChatFormatting.YELLOW : ChatFormatting.RED)), false);
            } else {
                player.displayClientMessage(prefix().append(Component.translatable(
                        BombBlock.BombReturnCode.ERROR_NO_BOMB.getUnlocalizedMessage())
                        .withStyle(ChatFormatting.RED)), false);
            }
        }
        return InteractionResultHolder.success(stack);
    }

    private static MutableComponent prefix() {
        return Component.literal("[").withStyle(ChatFormatting.DARK_AQUA)
                .append(Component.translatable("item.hbm.detonator").withStyle(ChatFormatting.DARK_AQUA))
                .append(Component.literal("] ").withStyle(ChatFormatting.DARK_AQUA));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        tooltip.add(Component.literal("Shift right-click to set position,"));
        tooltip.add(Component.literal("right-click to detonate!"));
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(KEY_X)) {
            tooltip.add(Component.literal("No position set!").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.literal("Linked to " + tag.getInt(KEY_X) + ", " + tag.getInt(KEY_Y)
                    + ", " + tag.getInt(KEY_Z)).withStyle(ChatFormatting.YELLOW));
        }
    }
}
