package com.hbm.port.machine.ironfurnace;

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
 * Port of com.hbm.module.ModuleBurnTime restricted to the burn time half used by the iron furnace.
 * The heat multipliers are dropped because no ported machine consumes them yet; every fuel category
 * of the original is kept so the behaviour can be extended without changing fuel classification.
 */
public class ModuleBurnTime {
    static final int LOG = 0;
    static final int WOOD = 1;
    static final int COAL = 2;
    static final int LIGNITE = 3;
    static final int COKE = 4;
    static final int SOLID = 5;
    static final int ROCKET = 6;
    static final int BALEFIRE = 7;
    private static final String[] NAMES = {"Logs", "Wood", "Coal", "Lignite", "Coke", "Solid Fuel", "Rocket Fuel", "Balefire"};

    private final double[] timeMod = new double[8];

    public ModuleBurnTime() {
        Arrays.fill(this.timeMod, 1.0D);
    }

    /** Base burn time from the 1.20 fuel registry, scaled by the fuel category bonus of the original. */
    public int getBurnTime(ItemStack stack) {
        int fuel = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
        if (fuel <= 0) return 0;
        return (int) (fuel * getMod(stack));
    }

    public double getMod(ItemStack stack) {
        if (stack.isEmpty()) return 0;

        // Mod-specific fuels of the original. None of these items exist in the port yet, so the
        // branches stay inert until they are ported.
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (id.equals("hbm:solid_fuel") || id.equals("hbm:solid_fuel_presto") || id.equals("hbm:solid_fuel_presto_triplet")) return this.timeMod[SOLID];
        if (id.equals("hbm:solid_fuel_bf") || id.equals("hbm:solid_fuel_presto_bf") || id.equals("hbm:solid_fuel_presto_triplet_bf")) return this.timeMod[BALEFIRE];
        if (id.equals("hbm:rocket_fuel")) return this.timeMod[ROCKET];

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
        if (coke) return this.timeMod[COKE];
        if (coal) return this.timeMod[COAL];
        if (lignite) return this.timeMod[LIGNITE];
        if (log) return this.timeMod[LOG];
        if (wood) return this.timeMod[WOOD];
        return 1.0D;
    }

    /** Ignores the stack size like the original; only the configured multiplier is needed here. */
    public double getMod(int category) {
        return this.timeMod[category];
    }

    public List<Component> getTimeDesc() {
        List<Component> list = new java.util.ArrayList<>();
        for (int i = 0; i < this.timeMod.length; i++) {
            if (this.timeMod[i] == 1.0D) continue;
            if (list.isEmpty()) list.add(Component.literal("Burn time bonuses:").withStyle(ChatFormatting.GOLD));
            String percent = (int) ((this.timeMod[i] - 1D) * 100) + "%";
            ChatFormatting colour = this.timeMod[i] < 1D ? ChatFormatting.RED : ChatFormatting.GREEN;
            list.add(Component.literal("- " + NAMES[i] + ": ").withStyle(ChatFormatting.YELLOW)
                    .append(Component.literal((this.timeMod[i] < 1D ? "" : "+") + percent).withStyle(colour)));
        }
        return list;
    }

    public ModuleBurnTime setLigniteTimeMod(double mod) { this.timeMod[LIGNITE] = mod; return this; }
    public ModuleBurnTime setCoalTimeMod(double mod) { this.timeMod[COAL] = mod; return this; }
    public ModuleBurnTime setCokeTimeMod(double mod) { this.timeMod[COKE] = mod; return this; }
    public ModuleBurnTime setSolidTimeMod(double mod) { this.timeMod[SOLID] = mod; return this; }
    public ModuleBurnTime setRocketTimeMod(double mod) { this.timeMod[ROCKET] = mod; return this; }
    public ModuleBurnTime setBalefireTimeMod(double mod) { this.timeMod[BALEFIRE] = mod; return this; }
}
