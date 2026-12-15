package com.hbm.port.block.wands;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code com.hbm.items.tool.ItemWand} (registry item {@code wand_k}). */
public class ConstructionWandItem extends Item {
    public ConstructionWandItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Creative-only item"));
        tooltip.add(Component.literal("\"Destruction brings creation\""));
        tooltip.add(Component.literal("(Set positions with right click,"));
        tooltip.add(Component.literal("set block with shift-right click!)"));
        CompoundTag tag = stack.getTag();
        if (tag != null && !(tag.getInt("x") == 0 && tag.getInt("y") == 0 && tag.getInt("z") == 0)) {
            tooltip.add(Component.literal("Pos: " + tag.getInt("x") + ", " + tag.getInt("y") + ", " + tag.getInt("z")));
        } else {
            tooltip.add(Component.literal("Positions not set!"));
        }
        if (tag != null) {
            Block block = BuiltInRegistries.BLOCK.byId(tag.getInt("block"));
            tooltip.add(Component.literal("Block saved: " + block.getDescriptionId()));
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        CompoundTag tag = stack.getOrCreateTag();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (player.isShiftKeyDown()) {
            BlockState state = level.getBlockState(pos);
            Block block = state.getBlock();
            tag.putInt("block", BuiltInRegistries.BLOCK.getId(block));
            tag.putInt("meta", 0);
            tag.put("state", NbtUtils.writeBlockState(state));
            if (level.isClientSide) player.displayClientMessage(Component.literal("Set block " + block.getDescriptionId()), false);
        } else {
            if (tag.getInt("x") == 0 && tag.getInt("y") == 0 && tag.getInt("z") == 0) {
                tag.putInt("x", pos.getX());
                tag.putInt("y", pos.getY());
                tag.putInt("z", pos.getZ());
                if (level.isClientSide) player.displayClientMessage(Component.literal("Position set!"), false);
            } else {
                int ox = tag.getInt("x");
                int oy = tag.getInt("y");
                int oz = tag.getInt("z");
                tag.putInt("x", 0);
                tag.putInt("y", 0);
                tag.putInt("z", 0);
                if (!level.isClientSide) {
                    Block block = BuiltInRegistries.BLOCK.byId(tag.getInt("block"));
                    if (block == null) block = Blocks.AIR;
                    boolean replaceAir = block == WandsRegistration.WAND_AIR.get();
                    BlockState state = block.defaultBlockState();
                    if (tag.contains("state")) {
                        BlockState saved = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("state"));
                        if (saved.getBlock() == block) state = saved;
                    }
                    for (int i = Math.min(ox, pos.getX()); i <= Math.max(ox, pos.getX()); i++) {
                        for (int j = Math.min(oy, pos.getY()); j <= Math.max(oy, pos.getY()); j++) {
                            for (int k = Math.min(oz, pos.getZ()); k <= Math.max(oz, pos.getZ()); k++) {
                                BlockPos target = new BlockPos(i, j, k);
                                if (replaceAir && !level.getBlockState(target).isAir()) continue;
                                level.setBlock(target, state, 3);
                            }
                        }
                    }
                }
                if (level.isClientSide) player.displayClientMessage(Component.literal("Selection filled!"), false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getOrCreateTag();
        if (player.isShiftKeyDown()) {
            tag.putInt("block", 0);
            tag.putInt("meta", 0);
            tag.remove("state");
            if (level.isClientSide) {
                Block block = BuiltInRegistries.BLOCK.byId(tag.getInt("block"));
                player.displayClientMessage(Component.literal("Set block " + block.getDescriptionId()), false);
            }
        }
        return InteractionResultHolder.pass(stack);
    }
}
