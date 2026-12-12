package com.hbm.port.material.tool.ability;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraftforge.common.ForgeHooks;

/**
 * Block breaking plumbing for the ability framework, ported from
 * {@code ItemToolAbility#breakExtraBlock} / {@code #standardDigPost} and
 * {@code IToolHarvestAbility#harvestBlock}.
 *
 * <p>The original broke blocks by hand instead of using the vanilla block-break routine (it had to,
 * because it returned {@code true} from {@code onBlockStartBreak} to suppress the vanilla path).
 * The port keeps that shape: drops are pulled with the held stack (so silk touch / fortune apply),
 * then they are moved to the reference block. The tool loses one durability per block, as the
 * original {@code standardDigPost} did.</p>
 */
public final class ToolAbilityBreaker {
    private ToolAbilityBreaker() { }

    public static void breakExtraBlock(Level level, BlockPos pos, Player player, IAbilityTool tool, BlockPos refPos) {
        if (level.isClientSide) return;
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty() || stack.getItem() != tool) return;
        if (level.isEmptyBlock(pos)) return;

        BlockState state = level.getBlockState(pos);
        // The original used canHarvestBlock (tool type + material) and refused unbreakable blocks.
        if (!stack.isCorrectToolForDrops(state)) return;
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness == -1.0F) return;

        BlockState refState = level.getBlockState(refPos);
        float refHardness = refState.getDestroySpeed(level, refPos);
        if (hardness <= 0.0F) hardness = 0.0001F;
        if (refHardness / hardness > 10.0F) return;

        if (player instanceof ServerPlayer serverPlayer) {
            if (serverPlayer.blockActionRestricted(level, pos, serverPlayer.gameMode.getGameModeForPlayer())) return;
            int exp = ForgeHooks.onBlockBreakEvent(level, serverPlayer.gameMode.getGameModeForPlayer(), serverPlayer, pos);
            if (exp == -1) return;
        }

        ToolPreset preset = tool.getConfiguration(stack).getActivePreset();
        preset.harvestAbility.onHarvestBlock(preset.harvestAbilityLevel, level, pos, player, state, refPos);
    }

    /**
     * Port of {@code IToolHarvestAbility.harvestBlock}. With {@code skipDefaultDrops} the block is
     * removed without drops (used by the auto-processing abilities the original had); otherwise the
     * drops are collected with the held tool and spawned at the reference position.
     */
    public static void harvestBlock(boolean skipDefaultDrops, Level level, BlockPos pos, Player player,
            ItemStack stack, BlockPos dropPos) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return;
        Block block = state.getBlock();
        BlockEntity blockEntity = level.getBlockEntity(pos);

        if (skipDefaultDrops) {
            level.removeBlock(pos, false);
            block.destroy(level, pos, state);
            damageTool(level, state, pos, player, stack);
            return;
        }

        List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, serverLevel, pos, blockEntity, player, stack));
        block.playerWillDestroy(level, pos, state, player);
        if (!level.removeBlock(pos, false)) return;
        block.destroy(level, pos, state);

        for (ItemStack drop : drops) {
            if (!drop.isEmpty()) Block.popResource(level, dropPos, drop);
        }

        player.awardStat(Stats.BLOCK_MINED.get(block));
        player.causeFoodExhaustion(0.005F);
        damageTool(level, state, pos, player, stack);
    }

    private static void damageTool(Level level, BlockState state, BlockPos pos, Player player, ItemStack stack) {
        if (player.getAbilities().instabuild) return;
        stack.mineBlock(level, state, pos, player);
    }

    // region enchantment handling

    /**
     * Silk touch and fortune are applied to the held stack for the duration of one harvest, exactly
     * like {@code EnchantmentUtil.addEnchantment}/{@code removeEnchantment} in the original. A
     * snapshot is taken first so enchantments that were already on the tool are never lost.
     */
    public static ListTag snapshotEnchantments(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ItemStack.TAG_ENCH, Tag.TAG_LIST)) return null;
        return tag.getList(ItemStack.TAG_ENCH, Tag.TAG_COMPOUND).copy();
    }

    public static void restoreEnchantments(ItemStack stack, ListTag snapshot) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return;
        if (snapshot == null) tag.remove(ItemStack.TAG_ENCH);
        else tag.put(ItemStack.TAG_ENCH, snapshot.copy());
    }

    /** Adds or overwrites one enchantment entry, in the vanilla 1.20.1 {@code Enchantments} format. */
    public static void setEnchantment(ItemStack stack, Enchantment enchantment, int level) {
        CompoundTag tag = stack.getOrCreateTag();
        ListTag list = tag.contains(ItemStack.TAG_ENCH, Tag.TAG_LIST)
                ? tag.getList(ItemStack.TAG_ENCH, Tag.TAG_COMPOUND) : new ListTag();
        String id = BuiltInRegistries.ENCHANTMENT.getKey(enchantment).toString();

        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (id.equals(entry.getString("id"))) {
                if (level <= 0) list.remove(i);
                else entry.putShort("lvl", (short) level);
                tag.put(ItemStack.TAG_ENCH, list);
                return;
            }
        }
        if (level <= 0) return;

        CompoundTag entry = new CompoundTag();
        entry.putString("id", id);
        entry.putShort("lvl", (short) level);
        list.add(entry);
        tag.put(ItemStack.TAG_ENCH, list);
    }

    public static void removeEnchantment(ItemStack stack, Enchantment enchantment) {
        setEnchantment(stack, enchantment, 0);
    }

    public static int enchantmentLevel(ItemStack stack, Enchantment enchantment) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(ItemStack.TAG_ENCH, Tag.TAG_LIST)) return 0;
        ListTag list = tag.getList(ItemStack.TAG_ENCH, Tag.TAG_COMPOUND);
        String id = BuiltInRegistries.ENCHANTMENT.getKey(enchantment).toString();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (id.equals(entry.getString("id"))) return entry.getShort("lvl");
        }
        return 0;
    }

    /** Convenience for the two enchantments the ported harvest abilities use. */
    public static void applyHarvestEnchantment(Player player, Enchantment enchantment, int level) {
        ItemStack stack = player.getMainHandItem();
        if (!stack.isEmpty()) setEnchantment(stack, enchantment, level);
    }

    public static void clearHarvestEnchantment(Player player, Enchantment enchantment) {
        ItemStack stack = player.getMainHandItem();
        if (!stack.isEmpty()) removeEnchantment(stack, enchantment);
    }

    public static final Enchantment SILK = Enchantments.SILK_TOUCH;
    public static final Enchantment FORTUNE = Enchantments.BLOCK_FORTUNE;

    // endregion enchantment handling
}
