package com.hbm.port.machine.orbusprecass;

import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.material.circuit.CircuitRegistration;
import com.hbm.port.material.circuit.CircuitType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.recipes.PrecAssRecipes}.
 *
 * <p>Only the recipes whose every ingredient and output exist in the port are registered. The
 * original table has seventeen {@code registerPair} recipes plus six plain ones; eight pairs (and
 * their eight recycling recipes) are ported. The recipes that stay unported are listed in
 * {@link #SKIPPED} with the exact missing content, and the reasoning is in
 * {@code merge/orbusprecass/NOTES.md}.</p>
 *
 * <p>The 528 recipes behave like {@code GeneralConfig.enable528 = false}: they are built but hidden
 * until {@link #ENABLE_528} is set, which is the port's stand-in for the original config toggle.
 * The expensive-mode alternates of the two orbital recipes are irrelevant because those recipes are
 * not ported at all.</p>
 */
public final class PrecAssRecipes {
    /** Port stand-in for {@code GeneralConfig.enable528}; the original default is {@code false}. */
    public static boolean ENABLE_528 = false;

    /** Original recipes that cannot be expressed with the ported items, in registration order. */
    public static final List<String> SKIPPED = List.of(
            "precass.crystalcircuit", "precass.singularity",
            "precass.chip_bismoid", "precass.chip_quantum", "precass.atomic_clock",
            "precass.controller", "precass.controller_advanced", "precass.controller_quantum",
            "precass.upgrade_fortune_ii",
            "precass.upgrade_speed_iii", "precass.upgrade_effect_iii",
            "precass.upgrade_power_iii", "precass.upgrade_fortune_iii", "precass.upgrade_ab_iii",
            "precass.blueprints", "precass.beigeprints",
            "precass.rpahelmet", "precass.rpaplate", "precass.rpalegs", "precass.rpaboots");

    private static final List<PrecAssRecipe> ALL = build();

    private PrecAssRecipes() { }

    public static List<PrecAssRecipe> all() { return ALL; }

    /** {@code ModuleMachineBase.update}: pooled recipes need the blueprint pool of slot 1. */
    public static List<PrecAssRecipe> available(@Nullable String pool) {
        String actual = pool == null ? "" : pool;
        List<PrecAssRecipe> result = new ArrayList<>();
        for (PrecAssRecipe recipe : ALL) {
            if (recipe.enable528() && !ENABLE_528) continue;
            if (recipe.pool() != null && !recipe.pool().equals(actual)) continue;
            result.add(recipe);
        }
        return Collections.unmodifiableList(result);
    }

    @Nullable
    public static PrecAssRecipe byName(@Nullable String name) {
        if (name == null || name.isEmpty() || "null".equals(name)) return null;
        for (PrecAssRecipe recipe : ALL) if (recipe.name().equals(name)) return recipe;
        return null;
    }

    private static List<PrecAssRecipe> build() {
        List<PrecAssRecipe> list = new ArrayList<>();

        // 528 block, in the original registration order (fortune recipes are skipped).
        pair(list, "precass.chip", 100, 200L, "528.chip", true, 90, 90,
                stack("circuit_chip", 1),
                input(1, "circuit_silicon"), input(3, "plate_polymer"), input(4, "wire_fine_gold"));
        upgradePair(list, "precass.upgrade_speed_ii", true,
                AssemblyRegistration.UPGRADE_SPEED_1.get(), AssemblyRegistration.UPGRADE_SPEED_2.get());
        upgradePair(list, "precass.upgrade_effect_ii", true,
                AssemblyRegistration.UPGRADE_EFFECT_1.get(), AssemblyRegistration.UPGRADE_EFFECT_2.get());
        upgradePair(list, "precass.upgrade_power_ii", true,
                AssemblyRegistration.UPGRADE_POWER_1.get(), AssemblyRegistration.UPGRADE_POWER_2.get());
        pair(list, "precass.upgrade_ab_ii", 300, 10_000L, null, true, 50, 75, stack("upgrade_afterburn_2", 1),
                input(8, circuit(CircuitType.CHIP)),
                input(4, circuit(CircuitType.CAPACITOR_TANTALIUM)),
                input(1, "upgrade_afterburn_1"),
                input(4, "ingot_polymer", "ingot_bakelite"));

        // Unconditional recipes.
        pair(list, "precass.upgrade_overdive_i", 200, 1_000L, null, false, 50, 75,
                stack(AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()),
                input(1, AssemblyRegistration.UPGRADE_SPEED_3.get()),
                input(1, AssemblyRegistration.UPGRADE_EFFECT_3.get()),
                input(16, "ingot_saturnite"),
                input(16, "ingot_pc", "ingot_pvc"),
                input(16, circuit(CircuitType.ADVANCED)));
        pair(list, "precass.upgrade_overdive_ii", 600, 5_000L, null, false, 50, 75,
                stack(AssemblyRegistration.UPGRADE_OVERDRIVE_2.get()),
                input(1, AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()),
                input(1, AssemblyRegistration.UPGRADE_SPEED_3.get()),
                input(1, AssemblyRegistration.UPGRADE_EFFECT_3.get()),
                input(16, "ingot_saturnite"),
                input(8, "ingot_cft"),
                input(16, circuit(CircuitType.CAPACITOR_BOARD)));
        pair(list, "precass.upgrade_overdive_iii", 1_200, 100_000L, null, false, 25, 75,
                stack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()),
                input(1, AssemblyRegistration.UPGRADE_OVERDRIVE_2.get()),
                input(1, AssemblyRegistration.UPGRADE_SPEED_3.get()),
                input(1, AssemblyRegistration.UPGRADE_EFFECT_3.get()),
                input(16, "ingot_bismuth_bronze", "ingot_arsenic_bronze"),
                input(16, "ingot_cft"),
                input(16, circuit(CircuitType.BISMOID)));

        return Collections.unmodifiableList(list);
    }

    /** {@code addFirstUpgrade}: the shared 300 tick / 10,000 HE pattern of the 528 upgrade pairs. */
    private static void upgradePair(List<PrecAssRecipe> list, String name, boolean enable528, Item lower, Item higher) {
        ItemStack lowerStack = new ItemStack(lower);
        pair(list, name, 300, 10_000L, null, enable528, 50, 75, stack(higher),
                input(8, circuit(CircuitType.CHIP)),
                input(4, circuit(CircuitType.CAPACITOR_TANTALIUM)),
                new PrecAssRecipe.ItemInput(List.of(lowerStack), 1, null),
                input(4, "ingot_polymer", "ingot_bakelite"));
    }

    /**
     * {@code registerPair}: one weighted output slot (the real stack at {@code chance}% against
     * {@code BrokenItem.make(output)} for the rest) plus the matching recycling recipe.
     */
    private static void pair(List<PrecAssRecipe> list, String name, int duration, long power, @Nullable String pool,
                             boolean enable528, int chance, int reclaim, ItemStack output,
                             PrecAssRecipe.ItemInput... inputs) {
        if (output.isEmpty()) return;
        List<PrecAssRecipe.ItemInput> resolved = new ArrayList<>();
        for (PrecAssRecipe.ItemInput input : inputs) {
            if (input == null) return;
            resolved.add(input);
        }

        List<PrecAssRecipe.Candidate> pool0 = List.of(
                new PrecAssRecipe.Candidate(output.copy(), null, chance, 1F),
                new PrecAssRecipe.Candidate(ItemStack.EMPTY, output.copy(), 100 - chance, 1F));
        PrecAssRecipe.OutputSlot slot = new PrecAssRecipe.OutputSlot(pool0);
        list.add(new PrecAssRecipe(name, duration, power, resolved.toArray(new PrecAssRecipe.ItemInput[0]),
                new PrecAssRecipe.OutputSlot[]{slot}, null, null, pool, enable528,
                output.copy(), output.getHoverName()));

        float reclaimChance = reclaim / 100F;
        PrecAssRecipe.OutputSlot[] recycle = new PrecAssRecipe.OutputSlot[resolved.size()];
        for (int i = 0; i < recycle.length; i++) {
            ItemStack representative = resolved.get(i).representative();
            recycle[i] = new PrecAssRecipe.OutputSlot(List.of(
                    new PrecAssRecipe.Candidate(representative, null, 0, reclaimChance)));
        }
        list.add(new PrecAssRecipe(name + ".recycle", duration, power,
                new PrecAssRecipe.ItemInput[]{new PrecAssRecipe.ItemInput(List.of(output.copy()), 1, output.copy())},
                recycle, null, null, null, false, BrokenItem.make(output),
                Component.translatable("precass.recycle", output.getHoverName())));
    }

    /// Item resolution ///
    @Nullable
    private static PrecAssRecipe.ItemInput input(int count, String... ids) {
        List<ItemStack> accepted = new ArrayList<>();
        for (String id : ids) {
            Item item = item(id);
            if (item != null) accepted.add(new ItemStack(item));
        }
        if (accepted.isEmpty()) return null;
        return new PrecAssRecipe.ItemInput(accepted, count, null);
    }

    @Nullable
    private static PrecAssRecipe.ItemInput input(int count, Item item) {
        if (item == null) return null;
        return new PrecAssRecipe.ItemInput(List.of(new ItemStack(item)), count, null);
    }

    private static ItemStack stack(String id, int count) {
        Item item = item(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    private static ItemStack stack(Item item) { return item == null ? ItemStack.EMPTY : new ItemStack(item); }

    @Nullable
    private static Item item(String id) {
        ResourceLocation key = new ResourceLocation("hbm", id);
        if (!BuiltInRegistries.ITEM.containsKey(key)) return null;
        Item item = BuiltInRegistries.ITEM.get(key);
        return item == null || item == net.minecraft.world.item.Items.AIR ? null : item;
    }

    private static Item circuit(CircuitType type) { return CircuitRegistration.item(type); }
}
