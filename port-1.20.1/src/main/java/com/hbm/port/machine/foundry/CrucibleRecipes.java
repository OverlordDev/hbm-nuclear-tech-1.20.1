package com.hbm.port.machine.foundry;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.hbm.port.HbmPort;
import net.minecraft.world.item.ItemStack;

/**
 * All crucible alloying recipes from {@code com.hbm.inventory.recipes.CrucibleRecipes}. All
 * thirteen non-GT6 recipes are registered with their original frequency, icon, inputs and
 * outputs; the items and molten materials they need ({@code stone_resource_hematite/malachite},
 * cadmium, arsenic, calcium, strontium, magnetized tungsten, combine steel, BSCCO and Watz mud)
 * all exist in the port.
 *
 * <p>The three GT6-only steel variants are not ported because the port does not depend on GT6;
 * they are listed in {@link #GT6_ONLY}.</p>
 */
public final class CrucibleRecipes {
    public static final List<CrucibleRecipe> ALL = new ArrayList<>();
    public static final Map<String, CrucibleRecipe> BY_NAME = new LinkedHashMap<>();

    /** Empty: every non-GT6 original crucible recipe is ported. */
    public static final String[] SKIPPED = {};
    public static final String[] GT6_ONLY = {
            "crucible.steelWrought", "crucible.steelPig", "crucible.steelMeteoric"
    };

    public static final CrucibleRecipe STEEL;
    public static final CrucibleRecipe REDCOPPER;
    public static final CrucibleRecipe HSS;
    public static final CrucibleRecipe FERRO;
    public static final CrucibleRecipe TCALLOY;
    public static final CrucibleRecipe BBRONZE;
    public static final CrucibleRecipe HEMATITE;
    public static final CrucibleRecipe MALACHITE;
    public static final CrucibleRecipe CDALLOY;
    public static final CrucibleRecipe ABRONZE;
    public static final CrucibleRecipe CMB;
    public static final CrucibleRecipe MAGTUNG;
    public static final CrucibleRecipe BSCCO;

    static {
        int n = MoltenShapes.NUGGET.q(1);
        int i = MoltenShapes.INGOT.q(1);

        STEEL = register("crucible.steel", 20, () -> new ItemStack(HbmPort.INGOT_STEEL.get()),
                input(MoltenMaterials.IRON, n * 2, MoltenMaterials.CARBON, n * 3, MoltenMaterials.FLUX, n),
                output(MoltenMaterials.STEEL, n * 2));

        REDCOPPER = register("crucible.redcopper", 2, () -> new ItemStack(HbmPort.INGOT_RED_COPPER.get()),
                input(MoltenMaterials.COPPER, n, MoltenMaterials.REDSTONE, n),
                output(MoltenMaterials.MINGRADE, n * 2));

        HSS = register("crucible.hss", 9, () -> new ItemStack(FoundryRegistration.INGOT_DURA_STEEL),
                input(MoltenMaterials.STEEL, n * 5, MoltenMaterials.TUNGSTEN, n * 3, MoltenMaterials.COBALT, n),
                output(MoltenMaterials.DURA, n * 9));

        FERRO = register("crucible.ferro", 3, () -> new ItemStack(FoundryRegistration.INGOT_FERROURANIUM),
                input(MoltenMaterials.STEEL, n * 2, MoltenMaterials.U238, n),
                output(MoltenMaterials.FERRO, n * 3));

        TCALLOY = register("crucible.tcalloy", 9, () -> new ItemStack(FoundryRegistration.INGOT_TCALLOY),
                input(MoltenMaterials.STEEL, n * 8, MoltenMaterials.TECHNETIUM, n),
                output(MoltenMaterials.TCALLOY, i));

        BBRONZE = register("crucible.bbronze", 9, () -> new ItemStack(FoundryRegistration.INGOT_BISMUTH_BRONZE),
                input(MoltenMaterials.COPPER, n * 8, MoltenMaterials.BISMUTH, n, MoltenMaterials.FLUX, n * 3),
                output(MoltenMaterials.BBRONZE, i, MoltenMaterials.SLAG, n * 3));

        // Remaining original recipes, appended in original order after the six previously ported rows.
        HEMATITE = register("crucible.hematite", 6, () -> icon("stone_resource_hematite"),
                input(MoltenMaterials.HEMATITE, i * 2, MoltenMaterials.FLUX, n * 2),
                output(MoltenMaterials.IRON, i, MoltenMaterials.SLAG, n * 3));

        MALACHITE = register("crucible.malachite", 6, () -> icon("stone_resource_malachite"),
                input(MoltenMaterials.MALACHITE, i * 2, MoltenMaterials.FLUX, n * 2),
                output(MoltenMaterials.COPPER, i, MoltenMaterials.SLAG, n * 3));

        CDALLOY = register("crucible.cdalloy", 9, () -> icon("ingot_cdalloy"),
                input(MoltenMaterials.STEEL, n * 8, MoltenMaterials.CADMIUM, n),
                output(MoltenMaterials.CDALLOY, i));

        ABRONZE = register("crucible.abronze", 9, () -> icon("ingot_arsenic_bronze"),
                input(MoltenMaterials.COPPER, n * 8, MoltenMaterials.ARSENIC, n, MoltenMaterials.FLUX, n * 3),
                output(MoltenMaterials.ABRONZE, i, MoltenMaterials.SLAG, n * 3));

        CMB = register("crucible.cmb", 3, () -> icon("ingot_combine_steel"),
                input(MoltenMaterials.MAGTUNG, n * 6, MoltenMaterials.MUD, n * 3),
                output(MoltenMaterials.CMB, i));

        MAGTUNG = register("crucible.magtung", 3, () -> icon("ingot_magnetized_tungsten"),
                input(MoltenMaterials.TUNGSTEN, i, MoltenMaterials.SCHRABIDIUM, n),
                output(MoltenMaterials.MAGTUNG, i));

        BSCCO = register("crucible.bscco", 3, () -> icon("ingot_bscco"),
                input(MoltenMaterials.BISMUTH, n * 2, MoltenMaterials.STRONTIUM, n * 2,
                        MoltenMaterials.CALCIUM, n * 2, MoltenMaterials.COPPER, n * 3),
                output(MoltenMaterials.BSCCO, i));
    }

    private CrucibleRecipes() { }

    private static ItemStack icon(String id) {
        net.minecraft.world.item.Item item = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new net.minecraft.resources.ResourceLocation("hbm", id));
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static CrucibleRecipe register(String name, int frequency, java.util.function.Supplier<ItemStack> icon,
            MoltenStack[] input, MoltenStack[] output) {
        CrucibleRecipe recipe = new CrucibleRecipe(name, frequency, icon.get(), input, output);
        ALL.add(recipe);
        BY_NAME.put(name, recipe);
        return recipe;
    }

    private static MoltenStack[] input(Object... pairs) { return stacks(pairs); }
    private static MoltenStack[] output(Object... pairs) { return stacks(pairs); }

    private static MoltenStack[] stacks(Object... pairs) {
        MoltenStack[] stacks = new MoltenStack[pairs.length / 2];
        for (int i = 0; i < stacks.length; i++) {
            stacks[i] = new MoltenStack((MoltenMaterial) pairs[i * 2], (Integer) pairs[i * 2 + 1]);
        }
        return stacks;
    }

    public static CrucibleRecipe byName(String name) {
        if (name == null || name.isEmpty() || name.equals("null")) return null;
        return BY_NAME.get(name);
    }

    /** Index in {@link #ALL}, or -1 for the "no recipe" state. Used by the menu data. */
    public static int indexOf(CrucibleRecipe recipe) {
        return recipe == null ? -1 : ALL.indexOf(recipe);
    }

    public static CrucibleRecipe byIndex(int index) {
        return index < 0 || index >= ALL.size() ? null : ALL.get(index);
    }
}
