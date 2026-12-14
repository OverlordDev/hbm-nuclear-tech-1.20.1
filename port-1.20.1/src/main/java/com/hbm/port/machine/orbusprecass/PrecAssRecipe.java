package com.hbm.port.machine.orbusprecass;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/**
 * Port of one {@code GenericRecipe} of {@code com.hbm.inventory.recipes.PrecAssRecipes}.
 *
 * <p>The original recipe object carries up to nine positional item inputs with counts, nine output
 * {@code IOutput}s, one input and one output {@link com.hbm.port.api.fluid.HbmFluid} stack, a
 * duration in ticks and a per-tick power draw. Its {@code registerPair} helper wraps the real
 * output and {@code BrokenItem.make(output)} into a {@code ChanceOutputMulti} weighted by the
 * original chance/reclaim numbers, and registers a recycling recipe whose only input is the broken
 * item. All three of those shapes are represented here.</p>
 *
 * <p>1.7.10 ore dictionary groups are expanded to the concrete items the port registers; the order
 * inside a group is the original registration order so the recycling representative matches.</p>
 */
public final class PrecAssRecipe {
    /** One positional input: any of {@code accepted}, at least {@code count} items. */
    public record ItemInput(List<ItemStack> accepted, int count, ItemStack brokenTarget) {
        public boolean test(ItemStack stack, boolean ignoreCount) {
            if (stack.isEmpty()) return false;
            if (!ignoreCount && stack.getCount() < this.count) return false;
            if (this.brokenTarget != null) return BrokenItem.isBrokenOf(stack, this.brokenTarget);
            for (ItemStack candidate : this.accepted) {
                if (candidate.getItem() == stack.getItem()) return true;
            }
            return false;
        }

        /** {@code extractForNEI().get(0)}: the first accepted stack with the recipe's count. */
        public ItemStack representative() {
            ItemStack first = this.accepted.get(0).copy();
            first.setCount(this.count);
            return first;
        }
    }

    /** One weighted output candidate; {@code brokenOf} swaps the stack for {@code BrokenItem.make}. */
    public record Candidate(ItemStack stack, ItemStack brokenOf, int weight, float chance) {
        public ItemStack display() {
            return this.brokenOf == null ? this.stack.copy() : BrokenItem.make(this.brokenOf);
        }
    }

    /** One output slot: several candidates are a weighted choice and need an empty slot. */
    public record OutputSlot(List<Candidate> candidates) {
        public boolean multi() {
            return this.candidates.size() > 1;
        }

        public ItemStack single() {
            return this.candidates.get(0).display();
        }

        public ItemStack collapse(RandomSource random) {
            Candidate chosen;
            if (this.candidates.size() == 1) {
                chosen = this.candidates.get(0);
            } else {
                int total = 0;
                for (Candidate candidate : this.candidates) total += candidate.weight();
                int roll = random.nextInt(Math.max(1, total));
                int cursor = 0;
                chosen = this.candidates.get(this.candidates.size() - 1);
                for (Candidate candidate : this.candidates) {
                    cursor += candidate.weight();
                    if (roll < cursor) {
                        chosen = candidate;
                        break;
                    }
                }
            }
            ItemStack base = chosen.display();
            if (base.isEmpty()) return ItemStack.EMPTY;
            if (chosen.chance() >= 1F) return base;
            int kept = 0;
            for (int i = 0; i < base.getCount(); i++) if (random.nextFloat() <= chosen.chance()) kept++;
            if (kept <= 0) return ItemStack.EMPTY;
            base.setCount(kept);
            return base;
        }
    }

    /** One fluid input with the original 0..5 pressure bucket. */
    public record FluidInput(HbmFluid fluid, int amount, int pressure) { }

    /** One fluid output with the original 0..5 pressure bucket. */
    public record FluidOutput(HbmFluid fluid, int amount, int pressure) { }

    private final String name;
    private final int duration;
    private final long power;
    private final ItemInput[] itemInputs;
    private final OutputSlot[] outputSlots;
    private final FluidInput fluidInput;
    private final FluidOutput fluidOutput;
    private final String pool;
    private final boolean enable528;
    private final ItemStack displayIcon;
    private final Component displayName;

    public PrecAssRecipe(String name, int duration, long power, ItemInput[] itemInputs, OutputSlot[] outputSlots,
                         FluidInput fluidInput, FluidOutput fluidOutput, String pool, boolean enable528,
                         ItemStack displayIcon, Component displayName) {
        this.name = name;
        this.duration = duration;
        this.power = power;
        this.itemInputs = itemInputs.clone();
        this.outputSlots = outputSlots.clone();
        this.fluidInput = fluidInput;
        this.fluidOutput = fluidOutput;
        this.pool = pool;
        this.enable528 = enable528;
        this.displayIcon = displayIcon;
        this.displayName = displayName;
    }

    public String name() { return this.name; }
    public int duration() { return this.duration; }
    public long power() { return this.power; }
    public int itemInputCount() { return this.itemInputs.length; }
    public ItemInput itemInput(int index) { return this.itemInputs[index]; }
    public int outputCount() { return this.outputSlots.length; }
    public OutputSlot output(int index) { return this.outputSlots[index]; }
    public FluidInput fluidInput() { return this.fluidInput; }
    public FluidOutput fluidOutput() { return this.fluidOutput; }
    public String pool() { return this.pool; }
    public boolean enable528() { return this.enable528; }
    public ItemStack icon() { return this.displayIcon.copy(); }
    public Component displayName() { return this.displayName; }

    @Override public String toString() { return this.name; }
}
