package com.hbm.port.item.kits;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/**
 * Port of {@code com.hbm.items.tool.ItemSurveyScanner}: right-click scans the 11 x 11 column
 * grid around the player from y + 15 down and reports the original ore/stone blocks, with the
 * original colours. Blocks absent from the port simply never match. The original
 * {@code onItemUse} beryllium-block plus entanglement-kit Nether trip is kept as a guarded
 * server teleport (no portal coordinate scaling).
 */
public class SurveyScannerItem extends Item {
    public SurveyScannerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    private static Block block(String path) {
        return BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", path));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            int x = (int) Math.floor(player.getX());
            int y = (int) Math.floor(player.getY());
            int z = (int) Math.floor(player.getZ());
            Block oreOil = block("ore_oil");
            Block oreColtan = block("ore_coltan");
            Block stoneDepth = block("stone_depth");
            Block stoneDepthNether = block("stone_depth_nether");
            Block stoneGneiss = block("stone_gneiss");
            Block oreAustralium = block("ore_australium");
            boolean hasOil = false, hasColtan = false, hasDepth = false, hasSchist = false, hasAussie = false;
            int minY = level.getMinBuildHeight();
            int top = Math.min(y + 15, level.getMaxBuildHeight() - 1);
            for (int a = -5; a <= 5; a++) {
                for (int b = -5; b <= 5; b++) {
                    for (int i = top; i > Math.max(1, minY); i -= 2) {
                        Block found = level.getBlockState(new BlockPos(x + a * 5, i, z + b * 5)).getBlock();
                        if (found == oreOil) hasOil = true;
                        else if (found == oreColtan) hasColtan = true;
                        else if (found == stoneDepth || found == stoneDepthNether) hasDepth = true;
                        else if (found == stoneGneiss) hasSchist = true;
                        else if (found == oreAustralium) hasAussie = true;
                    }
                }
            }
            if (hasOil) message(player, "Found OIL!", ChatFormatting.BLACK);
            if (hasColtan) message(player, "Found COLTAN!", ChatFormatting.GOLD);
            if (hasDepth) message(player, "Found DEPTH ROCK!", ChatFormatting.GRAY);
            if (hasSchist) message(player, "Found SCHIST!", ChatFormatting.DARK_AQUA);
            if (hasAussie) message(player, "Found AUSTRALIUM!", ChatFormatting.YELLOW);
        }
        player.swing(hand, true);
        return InteractionResultHolder.pass(stack);
    }

    private static void message(Player player, String text, ChatFormatting color) {
        player.displayClientMessage(Component.literal(text).withStyle(color), false);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || level.isClientSide) return InteractionResult.PASS;
        BlockPos pos = context.getClickedPos();
        if (level.getBlockState(pos).is(block("block_beryllium"))) {
            Item kit = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "entanglement_kit"));
            if (kit != Blocks.AIR.asItem() && player.getInventory().contains(new ItemStack(kit))) {
                if (player instanceof ServerPlayer server && level.getServer() != null) {
                    var nether = level.getServer().getLevel(Level.NETHER);
                    if (nether != null) {
                        server.teleportTo(nether, server.getX(), server.getY(), server.getZ(),
                                server.getYRot(), server.getXRot());
                    }
                }
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }
}
