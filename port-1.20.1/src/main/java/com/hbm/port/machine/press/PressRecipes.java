package com.hbm.port.machine.press;

import com.hbm.port.item.ItemStamp;
import com.hbm.port.item.ItemStamp.StampType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of PressRecipes.getOutput, with the original recipe table translated to the port's items.
 *
 * <p>Ported (36 of the 48 original registrations): the seven FLAT recipes (quartz, lapis, diamond,
 * emerald, biomass, any coke to graphite via {@code forge:gems/coke}, and jungle log to resin),
 * the full thirteen-material PLATE loop (copper, steel, lead, aluminium, titanium, iron, gold,
 * DuraSteel, combine steel, gunmetal, weapon steel, saturnite and schrabidium), the four C9/C50
 * casing recipes whose casing outputs were registered by the loot2 slice (gunmetal/weaponsteel
 * plates to casing_small/large(_steel)), all eleven WIRE recipes whose fine wires exist, and the
 * silicon CIRCUIT recipe. Carbon wire takes the graphite ingot directly because the port has no
 * {@code forge:ingots/carbon} tag.</p>
 *
 * <p>Skipped (12): the FLAT meteorite-sword recipe ({@code meteorite_sword_reforged} absent) and
 * the three FLAT briquette rows ({@code briquette} item absent); the eight PRINTING rows
 * ({@code page_of_} items absent). The C357/C44/C9/C50 ammo stamps are registered by the loot2
 * slice; the printing stamps remain unported.</p>
 */
public final class PressRecipes {
    private record PressRecipe(StampType type, TagKey<Item> inputTag, ResourceLocation inputItem,
                               ResourceLocation output, int count) {
        boolean matches(ItemStack stack) {
            if (inputTag != null) return stack.is(inputTag);
            Item item = ForgeRegistries.ITEMS.getValue(inputItem);
            return item != null && stack.is(item);
        }
    }

    private static final List<PressRecipe> RECIPES = buildRecipes();

    private PressRecipes() { }

    private static List<PressRecipe> buildRecipes() {
        List<PressRecipe> recipes = new ArrayList<>();
        // Original registerDefaults order: FLAT, PLATE, C9/C50, WIRE, CIRCUIT, PRINTING (unported).
        recipes.add(flat("powder_quartz", new ResourceLocation("minecraft", "quartz")));
        recipes.add(flat("powder_lapis", new ResourceLocation("minecraft", "lapis_lazuli")));
        recipes.add(flat("powder_diamond", new ResourceLocation("minecraft", "diamond")));
        recipes.add(flat("powder_emerald", new ResourceLocation("minecraft", "emerald")));
        recipes.add(flat("biomass", id("biomass_compressed")));
        recipes.add(flatTag(forgeTag("gems/coke"), id("ingot_graphite")));
        recipes.add(flatItem(new ResourceLocation("minecraft", "jungle_log"), id("ball_resin")));
        recipes.add(plate("ingots/copper", "plate_copper"));
        recipes.add(plate("ingots/steel", "plate_steel"));
        recipes.add(plate("ingots/lead", "plate_lead"));
        recipes.add(plate("ingots/aluminum", "plate_aluminium"));
        recipes.add(plate("ingots/titanium", "plate_titanium"));
        recipes.add(plate("ingots/iron", "plate_iron"));
        recipes.add(plate("ingots/gold", "plate_gold"));
        recipes.add(plate("ingots/durasteel", "plate_dura_steel"));
        recipes.add(plateItem("ingot_combine_steel", "plate_combine_steel"));
        recipes.add(plateItem("ingot_gunmetal", "plate_gunmetal"));
        recipes.add(plateItem("ingot_weaponsteel", "plate_weaponsteel"));
        recipes.add(plate("ingots/saturnite", "plate_saturnite"));
        recipes.add(plateItem("ingot_schrabidium", "plate_schrabidium"));
        // C9/C50 casings: gunmetal / weapon steel plates feed the small/large casing stamps.
        recipes.add(new PressRecipe(StampType.C9, null, id("plate_gunmetal"), id("casing_small"), 4));
        recipes.add(new PressRecipe(StampType.C50, null, id("plate_gunmetal"), id("casing_large"), 2));
        recipes.add(new PressRecipe(StampType.C9, null, id("plate_weaponsteel"), id("casing_small_steel"), 4));
        recipes.add(new PressRecipe(StampType.C50, null, id("plate_weaponsteel"), id("casing_large_steel"), 2));
        recipes.add(wire("ingots/copper", "wire_fine_copper"));
        recipes.add(wire("ingots/mingrade", "wire_fine_red_copper"));
        recipes.add(wire("ingots/steel", "wire_fine_steel"));
        recipes.add(wire("ingots/lead", "wire_fine_lead"));
        recipes.add(wire("ingots/aluminum", "wire_fine_aluminium"));
        recipes.add(wire("ingots/tungsten", "wire_fine_tungsten"));
        recipes.add(wire("ingots/gold", "wire_fine_gold"));
        recipes.add(wireItem("ingot_graphite", "wire_fine_carbon"));
        recipes.add(wireItem("ingot_schrabidium", "wire_fine_schrabidium"));
        recipes.add(wire("ingots/zirconium", "wire_fine_zirconium"));
        recipes.add(wireItem("ingot_magnetized_tungsten", "wire_fine_magnetized_tungsten"));
        recipes.add(new PressRecipe(StampType.CIRCUIT, null, id("billet_silicon"), id("circuit_silicon"), 1));
        // Miscitems1: meteorite sword FLAT step and the three briquette FLAT rows.
        recipes.add(flatItem(id("meteorite_sword_reforged"), id("meteorite_sword_hardened")));
        recipes.add(flatTag(forgeTag("dusts/coal"), id("briquette_coal")));
        recipes.add(flatTag(forgeTag("dusts/lignite"), id("briquette_lignite")));
        recipes.add(flatItem(id("powder_sawdust"), id("briquette_wood")));
        return List.copyOf(recipes);
    }

    private static PressRecipe flat(String input, ResourceLocation output) {
        return new PressRecipe(StampType.FLAT, null, id(input), output, 1);
    }

    private static PressRecipe flatItem(ResourceLocation input, ResourceLocation output) {
        return new PressRecipe(StampType.FLAT, null, input, output, 1);
    }

    private static PressRecipe flatTag(TagKey<Item> input, ResourceLocation output) {
        return new PressRecipe(StampType.FLAT, input, null, output, 1);
    }

    private static PressRecipe plate(String tag, String output) {
        return new PressRecipe(StampType.PLATE, forgeTag(tag), null, id(output), 1);
    }

    /** Direct-item variant for plate ingots that have no port Forge ingot tag. */
    private static PressRecipe plateItem(String inputItem, String output) {
        return new PressRecipe(StampType.PLATE, null, id(inputItem), id(output), 1);
    }

    /** The original WIRE loop always produced eight fine wires per ingot. */
    private static PressRecipe wire(String tag, String output) {
        return new PressRecipe(StampType.WIRE, forgeTag(tag), null, id(output), 8);
    }

    /** Direct-item variant for ingots that have no port Forge ingot tag. */
    private static PressRecipe wireItem(String inputItem, String output) {
        return new PressRecipe(StampType.WIRE, null, id(inputItem), id(output), 8);
    }

    private static TagKey<Item> forgeTag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }

    private static ResourceLocation id(String path) { return new ResourceLocation("hbm", path); }

    /** Mirrors the original key lookup: stamp type first, then the input stack. Returns EMPTY for no match. */
    /** Read-only view of the table for recipe viewers. */
    public record Display(StampType type, net.minecraft.world.item.crafting.Ingredient input, ItemStack output) { }

    public static List<Display> displayRecipes() {
        List<Display> out = new ArrayList<>();
        for (PressRecipe recipe : RECIPES) {
            Item output = ForgeRegistries.ITEMS.getValue(recipe.output());
            if (output == null || output == net.minecraft.world.item.Items.AIR) continue;
            net.minecraft.world.item.crafting.Ingredient input;
            if (recipe.inputTag() != null) {
                input = net.minecraft.world.item.crafting.Ingredient.of(recipe.inputTag());
            } else {
                Item item = ForgeRegistries.ITEMS.getValue(recipe.inputItem());
                if (item == null || item == net.minecraft.world.item.Items.AIR) continue;
                input = net.minecraft.world.item.crafting.Ingredient.of(item);
            }
            out.add(new Display(recipe.type(), input, new ItemStack(output, recipe.count())));
        }
        return out;
    }

    public static ItemStack getOutput(ItemStack ingredient, ItemStack stamp) {
        if (ingredient.isEmpty() || stamp.isEmpty() || !(stamp.getItem() instanceof ItemStamp itemStamp)) return ItemStack.EMPTY;
        for (PressRecipe recipe : RECIPES) {
            if (recipe.type() != itemStamp.stampType() || !recipe.matches(ingredient)) continue;
            Item output = ForgeRegistries.ITEMS.getValue(recipe.output());
            return output == null ? ItemStack.EMPTY : new ItemStack(output, recipe.count());
        }
        return ItemStack.EMPTY;
    }

    public static boolean hasRecipe(ItemStack ingredient, ItemStack stamp) {
        return !getOutput(ingredient, stamp).isEmpty();
    }

    public static int recipeCount() { return RECIPES.size(); }

    /** Recipe count per stamp type, for the count-table game test. */
    public static int recipeCount(StampType type) {
        int count = 0;
        for (PressRecipe recipe : RECIPES) if (recipe.type() == type) count++;
        return count;
    }
}
