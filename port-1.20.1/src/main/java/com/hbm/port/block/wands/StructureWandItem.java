package com.hbm.port.block.wands;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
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

/** Port of {@code com.hbm.items.tool.ItemWandS} (registry item {@code wand_s}). */
public class StructureWandItem extends Item {
    public StructureWandItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Creative-only item"));
        tooltip.add(Component.literal("\"Replication breeds decadence\""));
        tooltip.add(Component.literal("(Saves an area defined by two right-clicks,"));
        tooltip.add(Component.literal("adds a block to the blacklist by crouch right-clicking!)"));
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            int px = tag.getInt("x");
            int py = tag.getInt("y");
            int pz = tag.getInt("z");
            if (px != 0 || py != 0 || pz != 0) {
                tooltip.add(Component.literal(ChatFormatting.AQUA + "From: " + px + ", " + py + ", " + pz));
            } else {
                tooltip.add(Component.literal(ChatFormatting.AQUA + "No start position set"));
            }
            Set<WandUtil.BlockMeta> blocks = getBlocks(stack);
            if (!blocks.isEmpty()) {
                tooltip.add(Component.literal("Blacklist:"));
                for (WandUtil.BlockMeta block : blocks) {
                    tooltip.add(Component.literal(ChatFormatting.RED + "- " + block.block().getDescriptionId()));
                }
            }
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
            WandUtil.BlockMeta target = new WandUtil.BlockMeta(level.getBlockState(pos).getBlock(), 0);
            Set<WandUtil.BlockMeta> blocks = getBlocks(stack);
            if (blocks.contains(target)) {
                blocks.remove(target);
                if (level.isClientSide) player.displayClientMessage(Component.literal("Removed from blacklist " + target.block().getDescriptionId()), false);
            } else {
                blocks.add(target);
                if (level.isClientSide) player.displayClientMessage(Component.literal("Added to blacklist " + target.block().getDescriptionId()), false);
            }
            setBlocks(stack, blocks);
        } else {
            int px = tag.getInt("x");
            int py = tag.getInt("y");
            int pz = tag.getInt("z");
            if (px == 0 && py == 0 && pz == 0) {
                setPosition(stack, pos.getX(), pos.getY(), pos.getZ());
                if (level.isClientSide) player.displayClientMessage(Component.literal("First position set!"), false);
            } else {
                setPosition(stack, 0, 0, 0);
                int minX = Math.min(pos.getX(), px);
                int minY = Math.min(pos.getY(), py) - 1;
                int minZ = Math.min(pos.getZ(), pz);
                int sizeX = Math.abs(pos.getX() - px) + 1;
                int sizeY = Math.abs(pos.getY() - py) + 1;
                int sizeZ = Math.abs(pos.getZ() - pz) + 1;
                if (!level.isClientSide) {
                    BlockPos min = new BlockPos(minX, minY, minZ);
                    level.setBlock(min, WandsRegistration.WAND_STRUCTURE.get().defaultBlockState(), 3);
                    if (level.getBlockEntity(min) instanceof WandStructureEntity structure) {
                        structure.sizeX = sizeX;
                        structure.sizeY = sizeY;
                        structure.sizeZ = sizeZ;
                        structure.blacklist.clear();
                        structure.blacklist.addAll(getBlocks(stack));
                        structure.setChanged();
                        level.sendBlockUpdated(min, level.getBlockState(min), level.getBlockState(min), 3);
                    }
                }
                if (level.isClientSide) player.displayClientMessage(Component.literal(
                        "Structure block configured and added at: " + minX + ", " + minY + ", " + minZ), false);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void setPosition(ItemStack stack, int x, int y, int z) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt("x", x);
        tag.putInt("y", y);
        tag.putInt("z", z);
    }

    /** Original keys {@code blocks} (int[] ids) and {@code metas} (int[]); ids are stored as registry-name strings. */
    public static Set<WandUtil.BlockMeta> getBlocks(ItemStack stack) {
        Set<WandUtil.BlockMeta> blocks = new LinkedHashSet<>();
        if (!stack.hasTag()) return blocks;
        CompoundTag tag = stack.getTag();
        ListTag ids = tag.getList("blocks", 8);
        int[] metas = tag.getIntArray("metas");
        for (int i = 0; i < ids.size(); i++) {
            Block block = WandUtil.blockById(ids.getString(i), Blocks.AIR);
            if (block != null) blocks.add(new WandUtil.BlockMeta(block, i < metas.length ? metas[i] : 0));
        }
        return blocks;
    }

    private static void setBlocks(ItemStack stack, Set<WandUtil.BlockMeta> blocks) {
        CompoundTag tag = stack.getOrCreateTag();
        ListTag ids = new ListTag();
        int[] metas = new int[blocks.size()];
        int i = 0;
        for (WandUtil.BlockMeta bm : blocks) {
            ids.add(StringTag.valueOf(WandUtil.blockId(bm.block())));
            metas[i++] = bm.meta();
        }
        tag.put("blocks", ids);
        tag.putIntArray("metas", metas);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getOrCreateTag();
        if (player.isShiftKeyDown()) {
            tag.put("blocks", new ListTag());
            tag.putIntArray("metas", new int[0]);
            if (level.isClientSide) player.displayClientMessage(Component.literal("Cleared blacklist"), false);
        }
        return InteractionResultHolder.pass(stack);
    }
}
