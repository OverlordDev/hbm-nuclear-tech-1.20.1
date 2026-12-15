package com.hbm.port.machine.orbusprecass;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.config.HbmConfig;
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
import net.minecraft.world.item.Items;

/**
 * Port of {@code com.hbm.inventory.recipes.PrecAssRecipes}.
 *
 * <p>Only the recipes whose every ingredient and output exist in the port are registered. The
 * original table has seventeen {@code registerPair} recipes plus six plain ones; the eight
 * pre-existing pairs, the fluid pairs added by the asmfluid1 slice ({@code chip_bismoid},
 * {@code chip_quantum}, {@code controller}, {@code controller_advanced},
 * {@code controller_quantum} and the four second-tier upgrades, whose {@code SOLVENT} input was
 * the blocker), {@code atomic_clock} (unblocked by the exotic fine zirconium wire) and their
 * recycling recipes are ported. The exp1 slice ports the remaining ten: the two orbital pairs
 * ({@code crystalcircuit}, {@code singularity}: the {@code orbital_assembly} and
 * {@code singularity} items), the fortune upgrade pairs (the {@code upgrade_fortune_*} items),
 * the {@code blueprints}/{@code beigeprints} weighted folder recipes and the four RPA plain
 * recipes ({@code plate_cast_saturnite}, {@code saturnite_mechanism} and
 * {@code parts_legendary_tier2}). {@link #SKIPPED} is therefore empty.</p>
 *
 * <p>The 528 recipes behave like {@code GeneralConfig.enable528 = false} at the default: they
 * are built but hidden until either the legacy stand-in {@link #ENABLE_528} or the central
 * {@code HbmConfig.enable528()} (the {@code enable528Mode} option of {@code hbm.toml}) is set.
 * The expensive-mode chance/reclaim alternates of the pairs are baked into the ported tables
 * at their non-expensive values, so {@code enableExpensiveMode} does not change them (see the
 * config1 NOTES for the original per-pair values that would need storing).</p>
 */
public final class PrecAssRecipes {
    /** Legacy stand-in for {@code GeneralConfig.enable528}; the central toggle is {@code HbmConfig.enable528()}. */
    public static boolean ENABLE_528 = false;

    /** Original recipes that cannot be expressed with the ported items, in registration order. */
    public static final List<String> SKIPPED = List.of();

    private static final List<PrecAssRecipe> ALL = build();

    private PrecAssRecipes() { }

    public static List<PrecAssRecipe> all() { return ALL; }

    /** {@code ModuleMachineBase.update}: pooled recipes need the blueprint pool of slot 1. */
    public static List<PrecAssRecipe> available(@Nullable String pool) {
        String actual = pool == null ? "" : pool;
        List<PrecAssRecipe> result = new ArrayList<>();
        for (PrecAssRecipe recipe : ALL) {
            if (recipe.enable528() && !ENABLE_528 && !HbmConfig.enable528()) continue;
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

        // Orbital pairs (exp1), original lines 42-64, non-expensive branches.
        pair(list, "precass.crystalcircuit", 600, 20_000L, null, false, 50, 100,
                stack("orbital_assembly_crystal_circuit", 1),
                input(4, circuit(CircuitType.CHIP_QUANTUM)), input(4, "ingot_cft"),
                input(16, circuit(CircuitType.PCB)), input(32, "wire_fine_gold"));
        pair(list, "precass.singularity", 600, 20_000L, null, false, 50, 100,
                stack("orbital_assembly_singularity", 1),
                input(1, "singularity_proto"), input(32, "powder_schrabidium"),
                input(8, "plate_welded_tcalloy", "plate_welded_cdalloy"), input(16, "wire_dense_bscco"));

        // 528 block, in the original registration order.
        pair(list, "precass.chip", 100, 200L, "528.chip", true, 90, 90,
                stack("circuit_chip", 1),
                input(1, "circuit_silicon"), input(3, "plate_polymer"), input(4, "wire_fine_gold"));
        // Fluid pairs (asmfluid1): original FluidStack amounts, pressure 0.
        pair(list, "precass.chip_bismoid", 200, 1_000L, "528.chip_bismoid", true, 75, 75,
                fluid(HbmFluids.PERFLUOROMETHYL, 500), stack("circuit_chip_bismoid", 1),
                input(4, circuit(CircuitType.SILICON)), input(8, "plate_polymer"),
                input(2, "nugget_bismuth", "nugget_arsenic"), input(4, "wire_fine_gold"));
        pair(list, "precass.chip_quantum", 300, 20_000L, "528.chip_quantum", true, 90, 75,
                fluid(HbmFluids.HELIUM4, 250), stack("circuit_chip_quantum", 1),
                input(8, circuit(CircuitType.SILICON)), input(2, "wire_dense_bscco"),
                input(4, "ingot_pc", "ingot_pvc"), input(4, "pellet_charged"), input(8, "wire_fine_gold"));
        pair(list, "precass.atomic_clock", 200, 2_000L, "528.strontium", true, 50, 75,
                stack("circuit_atomic_clock", 1),
                input(8, circuit(CircuitType.CHIP)), input(4, "ingot_polymer", "ingot_bakelite"),
                input(8, "wire_fine_zirconium"), input(1, "powder_strontium"));
        pair(list, "precass.controller", 400, 15_000L, null, true, 75, 90,
                fluid(HbmFluids.PERFLUOROMETHYL, 1_000), stack("circuit_controller", 1),
                input(32, circuit(CircuitType.CHIP)), input(32, circuit(CircuitType.CAPACITOR)),
                input(16, circuit(CircuitType.CAPACITOR_TANTALIUM)),
                input(1, circuit(CircuitType.CONTROLLER_CHASSIS)),
                input(1, AssemblyRegistration.UPGRADE_SPEED_1.get()), input(16, "wire_fine_lead"));
        pair(list, "precass.controller_advanced", 600, 25_000L, null, true, 50, 75,
                fluid(HbmFluids.PERFLUOROMETHYL, 4_000), stack("circuit_controller_advanced", 1),
                input(16, circuit(CircuitType.CHIP_BISMOID)),
                input(48, circuit(CircuitType.CAPACITOR_TANTALIUM)),
                input(1, circuit(CircuitType.ATOMIC_CLOCK)),
                input(1, circuit(CircuitType.CONTROLLER_CHASSIS)),
                input(1, AssemblyRegistration.UPGRADE_SPEED_3.get()), input(24, "wire_fine_lead"));
        pair(list, "precass.controller_quantum", 600, 250_000L, null, true, 75, 75,
                fluid(HbmFluids.PERFLUOROMETHYL_COLD, 6_000), stack("circuit_controller_quantum", 1),
                input(16, circuit(CircuitType.CHIP_QUANTUM)),
                input(48, circuit(CircuitType.CHIP_BISMOID)),
                input(8, circuit(CircuitType.ATOMIC_CLOCK)),
                input(2, circuit(CircuitType.CONTROLLER_ADVANCED)),
                input(1, AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()), input(32, "wire_fine_lead"));
        upgradePair(list, "precass.upgrade_speed_ii", true,
                AssemblyRegistration.UPGRADE_SPEED_1.get(), AssemblyRegistration.UPGRADE_SPEED_2.get());
        secondUpgradePair(list, "precass.upgrade_speed_iii",
                AssemblyRegistration.UPGRADE_SPEED_2.get(), AssemblyRegistration.UPGRADE_SPEED_3.get());
        upgradePair(list, "precass.upgrade_effect_ii", true,
                AssemblyRegistration.UPGRADE_EFFECT_1.get(), AssemblyRegistration.UPGRADE_EFFECT_2.get());
        secondUpgradePair(list, "precass.upgrade_effect_iii",
                AssemblyRegistration.UPGRADE_EFFECT_2.get(), AssemblyRegistration.UPGRADE_EFFECT_3.get());
        upgradePair(list, "precass.upgrade_power_ii", true,
                AssemblyRegistration.UPGRADE_POWER_1.get(), AssemblyRegistration.UPGRADE_POWER_2.get());
        secondUpgradePair(list, "precass.upgrade_power_iii",
                AssemblyRegistration.UPGRADE_POWER_2.get(), AssemblyRegistration.UPGRADE_POWER_3.get());
        upgradePair(list, "precass.upgrade_fortune_ii", true,
                item("upgrade_fortune_1"), item("upgrade_fortune_2"));
        secondUpgradePair(list, "precass.upgrade_fortune_iii",
                item("upgrade_fortune_2"), item("upgrade_fortune_3"));
        pair(list, "precass.upgrade_ab_ii", 300, 10_000L, null, true, 50, 75, stack("upgrade_afterburn_2", 1),
                input(8, circuit(CircuitType.CHIP)),
                input(4, circuit(CircuitType.CAPACITOR_TANTALIUM)),
                input(1, "upgrade_afterburn_1"),
                input(4, "ingot_polymer", "ingot_bakelite"));
        pair(list, "precass.upgrade_ab_iii", 400, 25_000L, null, true, 25, 75,
                fluid(HbmFluids.SOLVENT, 500), stack("upgrade_afterburn_3", 1),
                input(16, circuit(CircuitType.CHIP)),
                input(16, circuit(CircuitType.CAPACITOR_TANTALIUM)),
                input(1, "upgrade_afterburn_2"),
                input(4, "ingot_rubber"));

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

        // Blueprint folder recipes (exp1): plain recipes with a weighted ChanceOutputMulti.
        weightedPlain(list, "precass.blueprints", 3_600, 20_000L,
                stack("blueprint_folder", 1),
                List.of(new PrecAssRecipe.Candidate(stack("blueprint_folder", 1), null, 10, 1F),
                        new PrecAssRecipe.Candidate(new ItemStack(Items.PAPER, 16), null, 90, 1F)),
                input(16, Items.PAPER), input(16, Items.BLUE_DYE), input(4, Items.PUFFERFISH));
        weightedPlain(list, "precass.beigeprints", 3_600, 50_000L,
                stack("blueprint_folder_discover", 1),
                List.of(new PrecAssRecipe.Candidate(stack("blueprint_folder_discover", 1), null, 5, 1F),
                        new PrecAssRecipe.Candidate(new ItemStack(Items.PAPER, 24), null, 95, 1F)),
                input(24, Items.PAPER), input(24, "cinnebar"), input(8, Items.PUFFERFISH));

        // RPA armour (exp1): plain recipes in the discover.rpa pool.
        plain(list, "precass.rpahelmet", 3_600, 25_000L, "discover.rpa", stack("rpa_helmet", 1),
                input(12, "plate_armor_ajr"), input(4, "plate_cast_saturnite"),
                input(4, circuit(CircuitType.ADVANCED)), input(8, "plate_kevlar"));
        plain(list, "precass.rpaplate", 3_600, 25_000L, "discover.rpa", stack("rpa_plate", 1),
                input(24, "plate_armor_ajr"), input(8, "plate_cast_saturnite"),
                input(8, "saturnite_mechanism"), input(8, "motor_desh"),
                input(16, "plate_kevlar"), input(1, "parts_legendary_tier2"));
        plain(list, "precass.rpalegs", 3_600, 25_000L, "discover.rpa", stack("rpa_legs", 1),
                input(24, "plate_armor_ajr"), input(8, "plate_cast_saturnite"),
                input(8, "motor_desh"), input(16, "plate_kevlar"));
        plain(list, "precass.rpaboots", 3_600, 25_000L, "discover.rpa", stack("rpa_boots", 1),
                input(12, "plate_armor_ajr"), input(4, "plate_cast_saturnite"),
                input(8, "plate_kevlar"));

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

    /** {@code addSecondUpgrade}: the shared 400 tick / 25,000 HE / 500 mB SOLVENT pattern. */
    private static void secondUpgradePair(List<PrecAssRecipe> list, String name, Item lower, Item higher) {
        pair(list, name, 400, 25_000L, null, true, 25, 75,
                fluid(HbmFluids.SOLVENT, 500), stack(higher),
                input(16, circuit(CircuitType.CHIP)),
                input(16, circuit(CircuitType.CAPACITOR_TANTALIUM)),
                new PrecAssRecipe.ItemInput(List.of(new ItemStack(lower)), 1, null),
                input(4, "ingot_rubber"));
    }

    private static PrecAssRecipe.FluidInput fluid(HbmFluid fluid, int amount) {
        return new PrecAssRecipe.FluidInput(fluid, amount, 0);
    }

    /**
     * {@code registerPair}: one weighted output slot (the real stack at {@code chance}% against
     * {@code BrokenItem.make(output)} for the rest) plus the matching recycling recipe.
     */
    private static void pair(List<PrecAssRecipe> list, String name, int duration, long power, @Nullable String pool,
                             boolean enable528, int chance, int reclaim, ItemStack output,
                             PrecAssRecipe.ItemInput... inputs) {
        pair(list, name, duration, power, pool, enable528, chance, reclaim, null, output, inputs);
    }

    private static void pair(List<PrecAssRecipe> list, String name, int duration, long power, @Nullable String pool,
                             boolean enable528, int chance, int reclaim,
                             @Nullable PrecAssRecipe.FluidInput fluidInput, ItemStack output,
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
                new PrecAssRecipe.OutputSlot[]{slot}, fluidInput, null, pool, enable528,
                output.copy(), output.getHoverName()));

        float reclaimChance = reclaim / 100F;
        PrecAssRecipe.OutputSlot[] recycle = new PrecAssRecipe.OutputSlot[resolved.size()];
        for (int i = 0; i < recycle.length; i++) {
            ItemStack representative = resolved.get(i).representative();
            recycle[i] = new PrecAssRecipe.OutputSlot(List.of(
                    new PrecAssRecipe.Candidate(representative, null, 0, reclaimChance)));
        }
        // Original registerPair: the recycling recipe returns the reclaimed share of the
        // fluid input as a fluid output (rounded, pressure 0).
        PrecAssRecipe.FluidOutput recycleFluid = fluidInput == null ? null
                : new PrecAssRecipe.FluidOutput(fluidInput.fluid(),
                        (int) Math.round(fluidInput.amount() * reclaimChance), 0);
        list.add(new PrecAssRecipe(name + ".recycle", duration, power,
                new PrecAssRecipe.ItemInput[]{new PrecAssRecipe.ItemInput(List.of(output.copy()), 1, output.copy())},
                recycle, null, recycleFluid, null, false, BrokenItem.make(output),
                Component.translatable("precass.recycle", output.getHoverName())));
    }

    /** A plain (non-pair) recipe with one deterministic output and no recycling recipe. */
    private static void plain(List<PrecAssRecipe> list, String name, int duration, long power, @Nullable String pool,
                              ItemStack output, PrecAssRecipe.ItemInput... inputs) {
        weightedPlain(list, name, duration, power, output,
                List.of(new PrecAssRecipe.Candidate(output.copy(), null, 100, 1F)), pool, inputs);
    }

    /** A plain recipe whose single output slot is a weighted choice (ChanceOutputMulti). */
    private static void weightedPlain(List<PrecAssRecipe> list, String name, int duration, long power,
                                      ItemStack icon, List<PrecAssRecipe.Candidate> candidates,
                                      PrecAssRecipe.ItemInput... inputs) {
        weightedPlain(list, name, duration, power, icon, candidates, null, inputs);
    }

    private static void weightedPlain(List<PrecAssRecipe> list, String name, int duration, long power,
                                      ItemStack icon, List<PrecAssRecipe.Candidate> candidates, @Nullable String pool,
                                      PrecAssRecipe.ItemInput... inputs) {
        if (icon.isEmpty()) return;
        for (PrecAssRecipe.ItemInput input : inputs) if (input == null) return;
        list.add(new PrecAssRecipe(name, duration, power, inputs,
                new PrecAssRecipe.OutputSlot[]{new PrecAssRecipe.OutputSlot(candidates)}, null, null, pool, false,
                icon.copy(), icon.getHoverName()));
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
