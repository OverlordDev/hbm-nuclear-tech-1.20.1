package com.hbm.port.energy.wiring;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

final class CableDrum extends Item {
    CableDrum() { super(new Properties()); }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        BlockPos clicked = ctx.getClickedPos();
        BlockState state = level.getBlockState(clicked);
        if (player == null || player.isShiftKeyDown() || !(state.getBlock() instanceof WiringBlock block) || block.range == 0) return InteractionResult.PASS;
        BlockPos pos = block.core(state, clicked);
        if (!(level.getBlockEntity(pos) instanceof WiringEntity end)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        ItemStack stack = ctx.getItemInHand();
        CompoundTag tag = stack.getOrCreateTag();
        String message;
        if (!tag.contains("x")) {
            tag.putInt("x", pos.getX());
            tag.putInt("y", pos.getY());
            tag.putInt("z", pos.getZ());
            message = "Wire start";
        } else {
            BlockPos start = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
            message = level.hasChunkAt(start) && level.getBlockEntity(start) instanceof WiringEntity first ? switch (first.connect(end)) {
                case 0 -> "Wire end";
                case 1 -> "Wire error - Pylons are not the same type";
                case 2 -> "Wire error - Cannot connect to the same pylon";
                default -> "Wire error - Pylon is too far away";
            } : "Wire error";
            for (String key : List.of("x", "y", "z")) stack.removeTagKey(key);
        }
        player.displayClientMessage(Component.literal(message), false);
        return InteractionResult.CONSUME;
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains("x")) lines.add(Component.literal("Right-click poles to connect"));
        else for (String key : List.of("x", "y", "z")) lines.add(Component.literal("Wire start " + key + ": " + tag.getInt(key)));
    }
}
