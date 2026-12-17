package com.hbm.port.item.leftovers;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** {@code ItemReactorSensor}: right click a research reactor to store its position. */
public class ReactorSensorItem extends Item {
    public ReactorSensorItem() {
        super(new Item.Properties().stacksTo(64));
    }

    public static boolean isResearchReactor(Level level, BlockPos pos) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        return key.getNamespace().equals("hbm") && key.getPath().equals("reactor_research");
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!isResearchReactor(level, pos)) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        if (!level.isClientSide) {
            CompoundTag tag = stack.getOrCreateTag();
            tag.putInt("x", pos.getX());
            tag.putInt("y", pos.getY());
            tag.putInt("z", pos.getZ());
            if (context.getPlayer() != null) {
                context.getPlayer().sendSystemMessage(Component.literal("[").withStyle(ChatFormatting.DARK_AQUA)
                        .append(Component.translatable(stack.getDescriptionId()).withStyle(ChatFormatting.DARK_AQUA))
                        .append(Component.literal("] ").withStyle(ChatFormatting.DARK_AQUA))
                        .append(Component.literal("Position set!").withStyle(ChatFormatting.GREEN)));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("x")) {
            tooltip.add(Component.literal("x: " + tag.getInt("x")));
            tooltip.add(Component.literal("y: " + tag.getInt("y")));
            tooltip.add(Component.literal("z: " + tag.getInt("z")));
        } else {
            tooltip.add(Component.literal("No reactor selected!"));
        }
    }
}
