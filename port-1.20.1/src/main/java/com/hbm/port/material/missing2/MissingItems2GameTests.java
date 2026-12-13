package com.hbm.port.material.missing2;

import com.hbm.port.HbmPort;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraftforge.common.util.MutableHashedLinkedMap;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the {@link MissingItems2Registration} slice: registration with the original
 * texture and stack size, the creative tab, the vanilla craft remainders, the smelting links whose
 * source and result exist in the port, and the per-family count table taken from ModItems.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MissingItems2GameTests {
    /** Family name and count, read from the 1.7.10 ModItems declarations. */
    private static final Object[][] FAMILY_COUNTS = {
            {"ams", 1}, {"asbestos", 1}, {"assembly", 1},
            {"ball", 4}, {"ballistite", 1}, {"billet", 7},
            {"biomass", 2}, {"bolt", 1}, {"bottle", 2},
            {"bottle2", 1}, {"can", 2}, {"canister", 1},
            {"cap", 6}, {"catalyst", 1}, {"catalytic", 1},
            {"cell", 7}, {"circuit", 1}, {"coal", 1},
            {"coin", 6}, {"combine", 1}, {"cordite", 1},
            {"crystal", 2}, {"debris", 5}, {"demon", 1},
            {"deuterium", 1}, {"drill", 1}, {"ducttape", 1},
            {"dysfunctional", 1}, {"entanglement", 1}, {"fallout", 1},
            {"filter", 1}, {"fins", 5}, {"gem", 3},
            {"icf_pellet", 2}, {"ingot", 21}, {"launch", 1},
            {"lithium", 1}, {"magnetron", 1}, {"missile", 3},
            {"nitra", 2}, {"nugget", 8}, {"part", 4},
            {"particle", 13}, {"pedestal", 1}, {"pellet", 4},
            {"photo", 1}, {"plate", 10}, {"powder", 24},
            {"rag", 2}, {"reactor", 1}, {"ring", 2},
            {"rocket", 1}, {"rod", 3}, {"rtg", 1},
            {"rune", 6}, {"safety", 1}, {"scrap", 3},
            {"seg", 3}, {"shimmer", 3}, {"solid_fuel", 6},
            {"syringe", 2}, {"thruster", 3}, {"undefined", 1},
            {"warhead", 11},
    };
    /** Items whose original setMaxStackSize(1). */
    private static final Set<String> SINGLE = Set.of(
            "ams_catalyst_blank", "catalytic_converter", "icf_pellet_depleted", "launch_code_piece",
            "missile_assembly", "missile_soyuz_lander", "missile_lambda", "rune_blank",
            "rune_isa", "rune_dagaz", "rune_hagalaz", "rune_jera",
            "rune_thurisaz"
    );
    /** Original setContainerItem targets: id -> item id (hbm: implied for our own items). */
    private static final String[][] CONTAINERS = {
            {"bottle_mercury", "minecraft:glass_bottle"}, {"cell_uf6", "cell_empty"}, {"cell_puf6", "cell_empty"},
            {"cell_deuterium", "cell_empty"}, {"cell_tritium", "cell_empty"}, {"cell_sas3", "cell_empty"},
            {"cell_balefire", "cell_empty"}, {"particle_hydrogen", "particle_empty"}, {"particle_copper", "particle_empty"},
            {"particle_lead", "particle_empty"}, {"particle_amat", "particle_empty"}, {"particle_aschrab", "particle_empty"},
            {"particle_higgs", "particle_empty"}, {"particle_muon", "particle_empty"}, {"particle_tachyon", "particle_empty"},
            {"particle_strange", "particle_empty"}, {"particle_dark", "particle_empty"}, {"particle_sparkticle", "particle_empty"},
            {"particle_lutece", "particle_empty"}, {"canister_napalm", "canister_empty"},
    };
    /** Original SmeltingRecipes entries whose source and result both exist in the port. */
    private static final Object[][] SMELTING = {
            {"powder_australium", "ingot_australium", 1, 5.0F},
            {"powder_schrabidium", "ingot_schrabidium", 1, 5.0F},
            {"powder_schrabidate", "ingot_schrabidate", 1, 5.0F},
            {"powder_combine_steel", "ingot_combine_steel", 1, 1.0F},
            {"powder_lithium", "lithium", 1, 1.0F},
            {"powder_dura_steel", "ingot_dura_steel", 1, 1.0F},
            {"powder_polymer", "ingot_polymer", 1, 1.0F},
            {"powder_bakelite", "ingot_bakelite", 1, 1.0F},
            {"powder_lanthanium", "ingot_lanthanium", 1, 1.0F},
            {"powder_actinium", "ingot_actinium", 1, 1.0F},
            {"powder_boron", "ingot_boron", 1, 1.0F},
            {"powder_desh", "ingot_desh", 1, 1.0F},
            {"powder_dineutronium", "ingot_dineutronium", 1, 5.0F},
            {"ball_resin", "ingot_biorubber", 1, 0.1F},
            {"combine_scrap", "ingot_combine_steel", 1, 1.0F},
            {"crystal_schraranium", "nugget_schrabidium", 2, 2.0F},
            {"crystal_schrabidium", "ingot_schrabidium", 2, 2.0F},
            {"crystal_osmiridium", "ingot_osmiridium", 1, 2.0F},
            {"crystal_lithium", "lithium", 2, 2.0F},
            {"crystal_phosphorus", "powder_fire", 6, 2.0F},
    };

    @GameTest(template = "empty")
    public static void itemsUseOriginalTextureAndStackSize(GameTestHelper helper) {
        for (String name : MissingItems2Registration.ITEM_NAMES) {
            Item item = MissingItems2Registration.item(name);
            if (item == null || item == net.minecraft.world.item.Items.AIR
                    || BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name)) != item) {
                helper.fail("Missing item registration for " + name);
                return;
            }
            if (item.getClass() != Item.class) {
                helper.fail(name + " is not a plain Item");
                return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + name)) {
                helper.fail(name + " uses the key " + item.getDescriptionId());
                return;
            }
            int expectedStack = SINGLE.contains(name) ? 1 : 64;
            if (new ItemStack(item).getMaxStackSize() != expectedStack || new ItemStack(item).getMaxDamage() != 0) {
                helper.fail(name + " has the wrong stack size or durability");
                return;
            }
            String texture = MissingItems2Registration.texture(name);
            if (!resource("assets/hbm/textures/item/" + texture + ".png")) {
                helper.fail(name + " has no original texture " + texture);
                return;
            }
            if (!modelReferences(name, texture)) {
                helper.fail(name + " has no item/generated model for hbm:item/" + texture);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeTabContainsEveryItem(GameTestHelper helper) {
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(CreativeModeTabs.INGREDIENTS);
        if (tab == null) {
            helper.fail("The ingredients creative tab is missing");
            return;
        }
        MutableHashedLinkedMap<ItemStack, CreativeModeTab.TabVisibility> entries = new MutableHashedLinkedMap<>();
        BuildCreativeModeTabContentsEvent event = new BuildCreativeModeTabContentsEvent(tab,
                CreativeModeTabs.INGREDIENTS, new CreativeModeTab.ItemDisplayParameters(FeatureFlags.DEFAULT_FLAGS,
                        false, helper.getLevel().registryAccess()), entries);
        MissingItems2Registration.addCreativeItems(event);
        Set<Item> accepted = new HashSet<>();
        for (Map.Entry<ItemStack, CreativeModeTab.TabVisibility> entry : event.getEntries()) {
            accepted.add(entry.getKey().getItem());
        }
        for (String name : MissingItems2Registration.ITEM_NAMES) {
            if (!accepted.contains(MissingItems2Registration.item(name))) {
                helper.fail("Creative tab is missing " + name);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void craftRemaindersMatchOriginal(GameTestHelper helper) {
        for (String[] pair : CONTAINERS) {
            Item item = MissingItems2Registration.item(pair[0]);
            ItemStack remainder = new ItemStack(item).getCraftingRemainingItem();
            ResourceLocation expected = pair[1].indexOf(':') >= 0
                    ? new ResourceLocation(pair[1]) : new ResourceLocation(HbmPort.MOD_ID, pair[1]);
            Item target = BuiltInRegistries.ITEM.get(expected);
            if (target == net.minecraft.world.item.Items.AIR || !remainder.is(target)) {
                helper.fail(pair[0] + " has no craft remainder " + expected);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void originalSmeltingRecipes(GameTestHelper helper) {
        for (Object[] row : SMELTING) {
            String source = (String) row[0];
            String result = (String) row[1];
            int count = (Integer) row[2];
            float experience = (Float) row[3];
            Recipe<?> recipe = helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(HbmPort.MOD_ID, result + "_from_" + source)).orElse(null);
            if (!(recipe instanceof SmeltingRecipe smelting)) {
                helper.fail("Missing smelting recipe for " + source);
                return;
            }
            ItemStack output = recipe.getResultItem(helper.getLevel().registryAccess());
            Item expected = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, result));
            Item ingredient = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, source));
            if (expected == net.minecraft.world.item.Items.AIR || ingredient == net.minecraft.world.item.Items.AIR) {
                helper.fail("Smelting pair " + source + " -> " + result + " is not registered");
                return;
            }
            if (!output.is(expected) || output.getCount() != count) {
                helper.fail("Wrong smelting result for " + source);
                return;
            }
            if (smelting.getIngredients().size() != 1
                    || !smelting.getIngredients().get(0).test(new ItemStack(ingredient))) {
                helper.fail("Wrong smelting ingredient for " + source);
                return;
            }
            if (smelting.getCookingTime() != 200 || Math.abs(smelting.getExperience() - experience) > 1.0E-4F) {
                helper.fail("Wrong smelting time or experience for " + source);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void familyCountTableMatchesOriginal(GameTestHelper helper) {
        Map<String, Integer> expected = new HashMap<>();
        for (Object[] row : FAMILY_COUNTS) expected.put((String) row[0], (Integer) row[1]);
        Map<String, Integer> actual = new HashMap<>();
        for (String name : MissingItems2Registration.ITEM_NAMES) {
            actual.merge(familyOf(name), 1, Integer::sum);
        }
        if (!actual.equals(expected)) {
            helper.fail("Family table mismatch, actual " + actual);
            return;
        }
        int total = 0;
        for (int count : expected.values()) total += count;
        if (total != MissingItems2Registration.ITEM_NAMES.length) {
            helper.fail("Family table covers " + total + " of " + MissingItems2Registration.ITEM_NAMES.length + " items");
            return;
        }
        helper.succeed();
    }

    private static String familyOf(String name) {
        if (name.startsWith("rod_zirnox_")) return "rod_zirnox";
        if (name.startsWith("icf_pellet_")) return "icf_pellet";
        if (name.startsWith("solid_fuel")) return "solid_fuel";
        return name.split("_")[0];
    }

    private static boolean modelReferences(String name, String texture) {
        try (InputStream stream = MissingItems2GameTests.class
                .getResourceAsStream("/assets/hbm/models/item/" + name + ".json")) {
            if (stream == null) return false;
            String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            return json.contains("\"hbm:item/" + texture + "\"") && json.contains("minecraft:item/generated");
        } catch (java.io.IOException exception) {
            return false;
        }
    }

    private static boolean resource(String path) {
        try (InputStream stream = MissingItems2GameTests.class.getResourceAsStream("/" + path)) {
            return stream != null && stream.readAllBytes().length > 0;
        } catch (java.io.IOException exception) {
            return false;
        }
    }
}
