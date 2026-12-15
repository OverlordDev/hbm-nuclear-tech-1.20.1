package com.hbm.port.block.wands;

import com.hbm.port.HbmPort;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

final class WandUtil {
    private WandUtil() { }

    /** Original {@code Pair<Block, Integer>} used by the wand blacklists. */
    record BlockMeta(Block block, int meta) { }

    /** Original {@code ModBlocks.isStructureBlock}. */
    static boolean isStructureBlock(Block block, boolean includeAir) {
        if (block == null) return false;
        if (block == WandsRegistration.WAND_AIR.get()) return includeAir;
        return block == WandsRegistration.WAND_STRUCTURE.get() || block == WandsRegistration.WAND_JIGSAW.get()
                || block == WandsRegistration.WAND_LOGIC.get() || block == WandsRegistration.WAND_TANDEM.get()
                || block == WandsRegistration.WAND_LOOT.get();
    }

    /** Original {@code ModBlocks.getBlockFromStack}: only BlockItems yield a block. */
    @Nullable
    static Block blockFromStack(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BlockItem item)) return null;
        return item.getBlock();
    }

    /** Original {@code BlockPistonBase.determineOrientation}: the facing points at the placing player. */
    static Direction pistonOrientation(BlockPlaceContext context) {
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (player != null) {
            if (Math.abs(player.getX() - pos.getX()) < 2.0D && Math.abs(player.getZ() - pos.getZ()) < 2.0D) {
                double eye = player.getY() + 1.82D;
                if (eye - pos.getY() > 2.0D) return Direction.UP;
                if (pos.getY() - eye > 0.0D) return Direction.DOWN;
            }
            return Direction.fromYRot(player.getYRot()).getOpposite();
        }
        return Direction.NORTH;
    }

    /** Original yaw quadrant {@code floor(yaw * 4 / 360 + 0.5) & 3}. */
    static int yawQuadrant(float yaw) {
        return Mth.floor(yaw * 4.0F / 360.0F + 0.5D) & 3;
    }

    /** Original BlockWandLogic/BlockWandLoot placement permutation [3, 2, 0, 1]. */
    static int legacyRotationMeta(int quadrant) {
        return switch (quadrant) {
            case 0 -> 3;
            case 1 -> 2;
            case 2 -> 0;
            default -> 1;
        };
    }

    static String blockId(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }

    @Nullable
    static Block blockById(String id, @Nullable Block fallback) {
        if (id == null) return fallback;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return fallback;
        return BuiltInRegistries.BLOCK.getOptional(rl).orElse(fallback);
    }

    static Block hbmBlock(String path) {
        return BuiltInRegistries.BLOCK.getOptional(new ResourceLocation(HbmPort.MOD_ID, path)).orElse(Blocks.AIR);
    }

    static Block decoLoot() {
        return hbmBlock("deco_loot");
    }

    /** Original {@code IBlockSideRotation.topToBottom}. */
    static int topToBottom(int rotation) {
        return rotation == 1 ? 2 : rotation == 2 ? 1 : rotation;
    }
}
