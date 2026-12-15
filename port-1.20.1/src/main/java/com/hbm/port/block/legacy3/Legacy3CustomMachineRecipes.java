package com.hbm.port.block.legacy3;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.sawmill.SawmillRegistration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of {@code CustomMachineRecipes}: the default {@code paperPress} recipe with the original
 * values (250 mB WATER + sawdust -> 3 paper, 60 ticks, 10 HE/t, SOOT 0.03). External recipe files
 * are not parsed in this slice; see {@code merge/legacy3/NOTES.md}.
 */
public final class Legacy3CustomMachineRecipes {
    public static final Map<String, List<CMRecipe>> recipes = new HashMap<>();
    private static boolean initialized;

    private Legacy3CustomMachineRecipes() { }

    public static synchronized void initialize() {
        if (initialized) return;
        initialized = true;
        registerDefaults();
    }

    public static synchronized void registerDefaults() {
        List<CMRecipe> list = new ArrayList<>();
        CMRecipe recipe = new CMRecipe();
        recipe.inputFluids = new FluidInput[]{new FluidInput(HbmFluids.WATER, 250, 0)};
        recipe.inputItems = new ItemInput[]{ItemInput.exact(SawmillRegistration.POWDER_SAWDUST.get(), 1)};
        recipe.outputFluids = new FluidInput[0];
        recipe.outputItems = new ItemOutput[]{new ItemOutput(new ItemStack(Items.PAPER, 3), 1F)};
        recipe.duration = 60;
        recipe.consumptionPerTick = 10;
        recipe.pollutionType = "SOOT";
        recipe.pollutionAmount = 0.03F;
        recipe.radiationAmount = 0F;
        recipe.flux = 0;
        recipe.heat = 0;
        list.add(recipe);
        recipes.put("paperPress", list);
    }

    public static List<CMRecipe> forKey(String key) {
        initialize();
        return recipes.getOrDefault(key, List.of());
    }

    public static class CMRecipe {
        public FluidInput[] inputFluids = new FluidInput[0];
        public ItemInput[] inputItems = new ItemInput[0];
        public FluidInput[] outputFluids = new FluidInput[0];
        public ItemOutput[] outputItems = new ItemOutput[0];
        public int duration;
        public int consumptionPerTick;
        public String pollutionType = "";
        public float pollutionAmount;
        public float radiationAmount;
        public int flux;
        public int heat;
    }

    public static class FluidInput {
        public HbmFluid type;
        public int fill;
        public int pressure;

        public FluidInput(HbmFluid type, int fill, int pressure) {
            this.type = type;
            this.fill = fill;
            this.pressure = pressure;
        }
    }

    public static class ItemInput {
        public final ItemStack prototype;
        public final int count;
        @Nullable public final TagKey<Item> tag;

        public ItemInput(ItemStack prototype, int count, @Nullable TagKey<Item> tag) {
            this.prototype = prototype;
            this.count = count;
            this.tag = tag;
        }

        public static ItemInput exact(Item item, int count) {
            return new ItemInput(new ItemStack(item), count, null);
        }

        public static ItemInput ofTag(TagKey<Item> tag, int count) {
            return new ItemInput(ItemStack.EMPTY, count, tag);
        }

        public boolean matches(ItemStack stack, boolean consume) {
            if (stack == null || stack.isEmpty()) return false;
            if (this.tag != null) return stack.is(this.tag) && stack.getCount() >= this.count;
            return stack.is(this.prototype.getItem()) && stack.getCount() >= this.count;
        }

        public ItemStack key() {
            ItemStack stack = this.prototype.copy();
            if (stack.isEmpty() && this.tag != null) stack = new ItemStack(Items.STONE);
            stack.setCount(Math.max(this.count, 1));
            return stack;
        }
    }

    public static class ItemOutput {
        public final ItemStack key;
        public final float value;

        public ItemOutput(ItemStack key, float value) {
            this.key = key;
            this.value = value;
        }
    }
}
