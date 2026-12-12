package com.hbm.port.material.missing;

import com.hbm.port.HbmPort;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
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
 * Game tests for the {@link MissingItemsRegistration} slice: registration, original texture and
 * model resources, stack size, the creative tab, the one existing family tag, the six original
 * dust-to-ingot smelting recipes and the per-family count table taken from the 1.7.10 sources.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MissingItemsGameTests {
    /** Family prefix and item count, both read from ModItems. */
    private static final Object[][] FAMILY_COUNTS = {
            {"billet", 18},
            {"blade", 2},
            {"coil", 1},
            {"crystal", 26},
            {"dust", 1},
            {"fragment", 8},
            {"flywheel", 1},
            {"ingot", 22},
            {"mold", 1},
            {"motor", 2},
            {"neutron_reflector", 1},
            {"nugget", 12},
            {"pipes", 1},
            {"piston", 1},
            {"plate", 8},
            {"powder", 50},
            {"sphere", 1},
            {"tank", 3},
            {"thermo", 1},
            {"turbine", 1},
    };
    /** Original SmeltingRecipes entries whose source and result both exist in the port. */
    private static final String[][] SMELTING = {
            {"powder_cadmium", "ingot_cadmium"},
            {"powder_calcium", "ingot_calcium"},
            {"powder_magnetized_tungsten", "ingot_magnetized_tungsten"},
            {"powder_tcalloy", "ingot_tcalloy"},
            {"powder_sr90", "ingot_sr90"},
            {"powder_au198", "ingot_au198"},
    };

    @GameTest(template = "empty")
    public static void itemsUseOriginalTextureAndStackSize(GameTestHelper helper) {
        for (String name : MissingItemsRegistration.ITEM_NAMES) {
            Item item = MissingItemsRegistration.item(name);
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
            if (new ItemStack(item).getMaxStackSize() != 64 || new ItemStack(item).getMaxDamage() != 0) {
                helper.fail(name + " does not stack to 64 or has durability");
                return;
            }
            if (!resource("assets/hbm/textures/item/" + name + ".png")) {
                helper.fail(name + " has no original texture");
                return;
            }
            if (!modelReferences(name)) {
                helper.fail(name + " has no item/generated model for hbm:item/" + name);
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
                CreativeModeTabs.INGREDIENTS,
                new CreativeModeTab.ItemDisplayParameters(FeatureFlags.DEFAULT_FLAGS, false,
                        helper.getLevel().registryAccess()), entries);
        MissingItemsRegistration.addCreativeItems(event);
        Set<Item> accepted = new HashSet<>();
        for (Map.Entry<ItemStack, CreativeModeTab.TabVisibility> entry : event.getEntries()) {
            accepted.add(entry.getKey().getItem());
        }
        for (String name : MissingItemsRegistration.ITEM_NAMES) {
            if (!accepted.contains(MissingItemsRegistration.item(name))) {
                helper.fail("Creative tab is missing " + name);
                return;
            }
        }
        helper.succeed();
    }

    /**
     * No tag file is added for this slice: no added material has an equivalent tag in the port and
     * the brief forbids inventing tags. The nearest existing family tag is the mercury nugget tag,
     * already present and already served by the earlier MiscMaterials slice; it must still resolve,
     * and none of the added ids may be pulled into it.
     */
    @GameTest(template = "empty")
    public static void representativeTagMembership(GameTestHelper helper) {
        TagKey<Item> mercuryNuggets = TagKey.create(Registries.ITEM, new ResourceLocation("forge", "nuggets/mercury"));
        if (!new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "nugget_mercury"))).is(mercuryNuggets)) {
            helper.fail("Existing forge:nuggets/mercury tag does not contain nugget_mercury");
            return;
        }
        for (String name : MissingItemsRegistration.ITEM_NAMES) {
            if (new ItemStack(MissingItemsRegistration.item(name)).is(mercuryNuggets)) {
                helper.fail("Invented tag membership for " + name);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void originalDustToIngotSmelting(GameTestHelper helper) {
        for (String[] pair : SMELTING) {
            Recipe<?> recipe = helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(HbmPort.MOD_ID, pair[1] + "_from_" + pair[0])).orElse(null);
            if (!(recipe instanceof SmeltingRecipe smelting)) {
                helper.fail("Missing smelting recipe for " + pair[0]);
                return;
            }
            ItemStack result = recipe.getResultItem(helper.getLevel().registryAccess());
            Item expected = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, pair[1]));
            Item source = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, pair[0]));
            if (expected == net.minecraft.world.item.Items.AIR || source == net.minecraft.world.item.Items.AIR) {
                helper.fail("Smelting pair " + pair[0] + " -> " + pair[1] + " is not registered");
                return;
            }
            if (!result.is(expected) || result.getCount() != 1) {
                helper.fail("Wrong smelting result for " + pair[0]);
                return;
            }
            if (smelting.getIngredients().size() != 1
                    || !smelting.getIngredients().get(0).test(new ItemStack(source))) {
                helper.fail("Wrong smelting ingredient for " + pair[0]);
                return;
            }
            if (smelting.getCookingTime() != 200 || smelting.getExperience() != 1.0F) {
                helper.fail("Wrong smelting time or experience for " + pair[0]);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void familyCountTableMatchesOriginal(GameTestHelper helper) {
        int total = 0;
        for (Object[] row : FAMILY_COUNTS) {
            String prefix = (String) row[0];
            int expected = (Integer) row[1];
            int actual = 0;
            for (String name : MissingItemsRegistration.ITEM_NAMES) if (prefixMatches(name, prefix)) actual++;
            if (actual != expected) {
                helper.fail("Family " + prefix + " has " + actual + " items instead of " + expected);
                return;
            }
            total += expected;
        }
        if (total != MissingItemsRegistration.ITEM_NAMES.length) {
            helper.fail("Family table covers " + total + " of " + MissingItemsRegistration.ITEM_NAMES.length + " items");
            return;
        }
        helper.succeed();
    }

    private static boolean prefixMatches(String name, String prefix) {
        if (prefix.equals("tank")) return name.startsWith("fuel_tank_");
        if (prefix.equals("neutron_reflector") || prefix.equals("flywheel") || prefix.equals("mold")
                || prefix.equals("piston") || prefix.equals("sphere") || prefix.equals("thermo")
                || prefix.equals("turbine") || prefix.equals("coil") || prefix.equals("dust")) {
            return name.startsWith(prefix + "_") || name.equals(prefix);
        }
        return name.startsWith(prefix + "_");
    }

    private static boolean modelReferences(String name) {
        try (InputStream stream = MissingItemsGameTests.class.getResourceAsStream("/assets/hbm/models/item/" + name + ".json")) {
            if (stream == null) return false;
            String json = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            return json.contains("\"hbm:item/" + name + "\"") && json.contains("minecraft:item/generated");
        } catch (java.io.IOException exception) {
            return false;
        }
    }

    private static boolean resource(String path) {
        try (InputStream stream = MissingItemsGameTests.class.getResourceAsStream("/" + path)) {
            return stream != null && stream.readAllBytes().length > 0;
        } catch (java.io.IOException exception) {
            return false;
        }
    }
}
