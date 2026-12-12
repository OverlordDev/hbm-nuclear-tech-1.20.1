package com.hbm.port.module;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.common.ForgeHooks;

/**
 * Port of com.hbm.module.ModuleBurnTime. Fuel categories, the multiplier tables and the
 * ore-dictionary based classification are taken from the original; item ids that do not exist
 * in the port yet keep their branches inert.
 */
public class ModuleBurnTime {
    public static final int LOG = 0;
    public static final int WOOD = 1;
    public static final int COAL = 2;
    public static final int LIGNITE = 3;
    public static final int COKE = 4;
    public static final int SOLID = 5;
    public static final int ROCKET = 6;
    public static final int BALEFIRE = 7;
    private static final String[] NAMES = {"Logs", "Wood", "Coal", "Lignite", "Coke", "Solid Fuel", "Rocket Fuel", "Balefire"};

    private final double[] timeMod = new double[8];
    private final double[] heatMod = new double[8];

    public ModuleBurnTime() {
        Arrays.fill(this.timeMod, 1.0D);
        Arrays.fill(this.heatMod, 1.0D);
    }

    /** Base burn time from the 1.20 fuel registry, scaled by the fuel category bonus of the original. */
    public int getBurnTime(ItemStack stack) {
        return getBurnTime(stack, 1D);
    }

    public int getBurnTime(ItemStack stack, double def) {
        int fuel = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
        if (fuel <= 0) return 0;
        return (int) (fuel * getMod(stack, this.timeMod, def));
    }

    public int getBurnHeat(int base, ItemStack stack) {
        return getBurnHeat(base, stack, 1D);
    }

    public int getBurnHeat(int base, ItemStack stack, double def) {
        if (base <= 0) return 0;
        return (int) (base * getMod(stack, this.heatMod, def));
    }

    public double getMod(ItemStack stack) {
        return getMod(stack, this.timeMod, 1D);
    }

    /** {@code getMod(stack, modHeat)}: the heat-bonus table entry for the fuel category. */
    public double getHeatMod(ItemStack stack) {
        return getMod(stack, this.heatMod, 1D);
    }

    /** {@code getMod(stack, modTime)}: the burn-time table entry for the fuel category. */
    public double getTimeMod(ItemStack stack) {
        return getMod(stack, this.timeMod, 1D);
    }

    public double getMod(ItemStack stack, double[] mod) {
        return getMod(stack, mod, 1D);
    }

    public double getMod(ItemStack stack, double[] mod, double def) {
        if (stack.isEmpty()) return 0;

        // Mod-specific fuels of the original. None of these items exist in the port yet, so the
        // branches stay inert until they are ported.
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (id.equals("hbm:solid_fuel") || id.equals("hbm:solid_fuel_presto") || id.equals("hbm:solid_fuel_presto_triplet")) return mod[SOLID];
        if (id.equals("hbm:solid_fuel_bf") || id.equals("hbm:solid_fuel_presto_bf") || id.equals("hbm:solid_fuel_presto_triplet_bf")) return mod[BALEFIRE];
        if (id.equals("hbm:rocket_fuel")) return mod[ROCKET];

        // Ore dictionary matching of the original translated to 1.20 tags. Only the forge
        // namespace is scanned so that e.g. minecraft:coals cannot leak "coal" onto charcoal.
        boolean coke = false, coal = false, lignite = false, log = stack.is(ItemTags.LOGS), wood = stack.is(ItemTags.PLANKS);
        for (TagKey<Item> tag : stack.getTags().toList()) {
            if (!tag.location().getNamespace().equals("forge")) continue;
            String path = tag.location().getPath();
            if (path.endsWith("coke")) coke = true;
            else if (path.endsWith("coal")) coal = true;
            else if (path.endsWith("lignite")) lignite = true;
            else if (path.startsWith("log")) log = true;
            else if (path.contains("wood") || path.contains("planks")) wood = true;
        }
        if (coke) return mod[COKE];
        if (coal) return mod[COAL];
        if (lignite) return mod[LIGNITE];
        if (log) return mod[LOG];
        if (wood) return mod[WOOD];
        return def;
    }

    /** Category multiplier; used by tests and by machines that want the raw table entry. */
    public double getMod(int category) {
        return this.timeMod[category];
    }

    public double getHeatMod(int category) {
        return this.heatMod[category];
    }

    public List<Component> getTimeDesc() {
        return describe("Burn time bonuses:", this.timeMod);
    }

    public List<Component> getHeatDesc() {
        return describe("Burn heat bonuses:", this.heatMod);
    }

    private static List<Component> describe(String title, double[] mods) {
        List<Component> list = new ArrayList<>();
        for (int i = 0; i < mods.length; i++) {
            if (mods[i] == 1.0D) continue;
            if (list.isEmpty()) list.add(Component.literal(title).withStyle(ChatFormatting.GOLD));
            String percent = (int) ((mods[i] - 1D) * 100) + "%";
            ChatFormatting colour = mods[i] < 1D ? ChatFormatting.RED : ChatFormatting.GREEN;
            list.add(Component.literal("- " + NAMES[i] + ": ").withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal((mods[i] < 1D ? "" : "+") + percent).withStyle(colour)));
        }
        return list;
    }

    public ModuleBurnTime setLogTimeMod(double mod) { this.timeMod[LOG] = mod; return this; }
    public ModuleBurnTime setWoodTimeMod(double mod) { this.timeMod[WOOD] = mod; return this; }
    public ModuleBurnTime setCoalTimeMod(double mod) { this.timeMod[COAL] = mod; return this; }
    public ModuleBurnTime setLigniteTimeMod(double mod) { this.timeMod[LIGNITE] = mod; return this; }
    public ModuleBurnTime setCokeTimeMod(double mod) { this.timeMod[COKE] = mod; return this; }
    public ModuleBurnTime setSolidTimeMod(double mod) { this.timeMod[SOLID] = mod; return this; }
    public ModuleBurnTime setRocketTimeMod(double mod) { this.timeMod[ROCKET] = mod; return this; }
    public ModuleBurnTime setBalefireTimeMod(double mod) { this.timeMod[BALEFIRE] = mod; return this; }

    public ModuleBurnTime setLogHeatMod(double mod) { this.heatMod[LOG] = mod; return this; }
    public ModuleBurnTime setWoodHeatMod(double mod) { this.heatMod[WOOD] = mod; return this; }
    public ModuleBurnTime setCoalHeatMod(double mod) { this.heatMod[COAL] = mod; return this; }
    public ModuleBurnTime setLigniteHeatMod(double mod) { this.heatMod[LIGNITE] = mod; return this; }
    public ModuleBurnTime setCokeHeatMod(double mod) { this.heatMod[COKE] = mod; return this; }
    public ModuleBurnTime setSolidHeatMod(double mod) { this.heatMod[SOLID] = mod; return this; }
    public ModuleBurnTime setRocketHeatMod(double mod) { this.heatMod[ROCKET] = mod; return this; }
    public ModuleBurnTime setBalefireHeatMod(double mod) { this.heatMod[BALEFIRE] = mod; return this; }
}
