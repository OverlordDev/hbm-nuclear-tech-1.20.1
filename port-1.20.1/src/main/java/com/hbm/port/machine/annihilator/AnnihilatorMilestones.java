package com.hbm.port.machine.annihilator;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;

/**
 * Port of the milestone table {@code com.hbm.inventory.recipes.AnnihilatorRecipes}.
 *
 * <p>The original table is populated only when {@code GeneralConfig.enable528} is on, and every
 * entry pays out an {@code ItemBlueprints.make(...)} reward. The port has neither the 528 config
 * branch nor {@code ItemBlueprints}, so the table stays empty; the selection algorithm below is the
 * original one instruction for instruction, which means an empty table returns {@code null} for
 * every key exactly like a normal (non-528) 1.7.10 game. If a later slice ports the blueprint
 * items, it only has to register its milestones here.</p>
 */
public final class AnnihilatorMilestones {
    /** {@code AnnihilatorRecipes.recipes}: the key is an Item, a stack key, a fluid or a tag id. */
    private static final Map<Object, List<Milestone>> RECIPES = new HashMap<>();

    private AnnihilatorMilestones() { }

    public record Milestone(BigInteger amount, ItemStack payout) { }

    public static void register(Object key, Milestone... milestones) {
        RECIPES.put(key, List.of(milestones));
    }

    public static boolean isEmpty() {
        return RECIPES.isEmpty();
    }

    /** {@code getHighestPayoutFromKey}/{@code getHighestPayoutFromRecipe}. */
    public static ItemStack highestPayout(Object key, BigInteger previousAmount, BigInteger currentAmount) {
        List<Milestone> milestones = RECIPES.get(key);
        if (milestones == null) return ItemStack.EMPTY;

        BigInteger highestYet = BigInteger.ZERO;
        ItemStack highestPayout = ItemStack.EMPTY;
        for (Milestone milestone : milestones) {
            if (previousAmount != null && previousAmount.compareTo(milestone.amount()) != -1) continue;
            if (currentAmount.compareTo(highestYet) != 1) continue;
            if (currentAmount.compareTo(milestone.amount()) != -1) {
                highestYet = milestone.amount();
                highestPayout = milestone.payout();
            }
        }
        return highestPayout.isEmpty() ? ItemStack.EMPTY : highestPayout.copy();
    }

    /** Defensive copy for diagnostics. */
    public static List<String> registeredKeys() {
        List<String> keys = new ArrayList<>();
        for (Object key : RECIPES.keySet()) keys.add(String.valueOf(key));
        return keys;
    }
}
