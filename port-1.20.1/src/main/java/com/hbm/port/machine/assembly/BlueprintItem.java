package com.hbm.port.machine.assembly;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemBlueprints}: the template item for the assembly
 * machine's schematic slot. The pool is stored in the original "pool" NBT string and the item is
 * never consumed by the machine.
 */
public class BlueprintItem extends Item {
    public static final String POOL_TAG = "pool";

    public BlueprintItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static String pool(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return null;
        String pool = stack.getTag().getString(POOL_TAG);
        return pool.isEmpty() ? null : pool;
    }

    public static ItemStack make(String pool) {
        ItemStack stack = new ItemStack(AssemblyRegistration.BLUEPRINTS.get());
        stack.getOrCreateTag().putString(POOL_TAG, pool);
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        String pool = pool(stack);
        if (pool == null || pool.startsWith("secret.")) return InteractionResultHolder.pass(stack);
        if (!player.getAbilities().instabuild && !consumePaper(player)) return InteractionResultHolder.pass(stack);

        player.swing(hand, true);
        ItemStack copy = stack.copy();
        copy.setCount(1);
        if (player.getAbilities().instabuild) {
            player.drop(copy, false);
        } else if (stack.getCount() < stack.getMaxStackSize()) {
            stack.grow(1);
        } else if (!player.getInventory().add(copy)) {
            player.drop(copy, false);
        }
        return InteractionResultHolder.success(stack);
    }

    private static boolean consumePaper(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.PAPER)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String pool = pool(stack);
        if (pool == null) return;
        if (pool.startsWith("secret.")) {
            tooltip.add(Component.literal("Cannot be copied!").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.literal("Right-click to copy (requires paper)").withStyle(ChatFormatting.YELLOW));
        }
        if (level == null) return;
        for (AssemblyRecipe recipe : AssemblyRecipes.available(level, pool)) {
            tooltip.add(Component.literal(recipe.output().getHoverName().getString()));
        }
    }
}
