package com.hbm.port.item.bobmazon;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of {@code com.hbm.handler.BobmazonOfferFactory}.
 *
 * <p>The two original lists are kept in their original order. So that no offer changes its
 * meaning, every entry carries its original statement index in {@link #sourceIndex} and every
 * offer whose item is not registered in the port is listed in {@link #STANDARD_SKIPPED} or
 * {@link #SPECIAL_SKIPPED} with that same index. The retained offers are only the ones whose exact
 * original item exists in the port; prices, stack sizes, ratings and requirements are unchanged.</p>
 *
 * <p>Pages are the original fixed three offers per page: {@code pageCount = (size - 1) / 3} in
 * integer arithmetic, exactly like {@code GUIScreenBobmazon.getPageCount()}. Because removed
 * offers close the gaps in the list, a retained offer can move to an earlier page than it had in
 * the 1.7.10 catalog; the relative order is preserved and {@link Offer#sourceIndex()} records the
 * original position.</p>
 */
public final class BobmazonOffers {
    /** {@code GUIScreenBobmazon.Requirement}; the achievement behind each value is not ported. */
    public enum Requirement { NONE, STEEL, ASSEMBLY, CHEMICS, OIL, NUCLEAR, HIDDEN }

    /** The two original catalogs: {@code ModItems.bobmazon} and {@code ModItems.bobmazon_hidden}. */
    public enum CatalogKind { STANDARD, SPECIAL }

    /** One original offer: item id, stack size, requirement, price in caps and original rating. */
    public record Offer(String itemId, int count, Requirement requirement, int cost, int rating,
                        int sourceIndex) {
        public Item item() {
            ResourceLocation id = ResourceLocation.tryParse(this.itemId);
            return id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        }

        public ItemStack stack() {
            return new ItemStack(this.item(), this.count);
        }

        /** The original {@code rating * 4 - 1} bar width; 0 (the default rating) gives -1. */
        public int ratingBar() {
            return this.rating * 4 - 1;
        }

        /** Original default text of the three-argument {@code Offer} constructor. */
        public String comment() {
            return "No Ratings";
        }

        public String author() {
            return "";
        }
    }

    /** One original offer omitted from the port, with the number of source entries it stands for. */
    public record Skipped(int sourceIndex, String item, int offers, String reason) { }

    public static final int PAGE_SIZE = 3;

    /**
     * Retained standard offers in original source order: torch, MRE, nitra, gun oil, geiger
     * counter, matchstick, the two blueprint folders (exp1: subtype 0 is
     * {@code blueprint_folder}, subtype 1 the flattened {@code blueprint_folder_discover}),
     * the vending machine (source 8 only: the port has the single flattened
     * {@code vending_machine} block, so source 9 has no distinct item), the jungle sapling,
     * the five flower offers, the eight extended-concrete offers, the six snowglobes and the
     * four plushies. The loot2 slice adds back gun_kit_1 (source 3) and matchstick (source 5);
     * only source 9 remains skipped (34 original entries = 33 retained + 1 skipped).
     */
    public static final List<Offer> STANDARD = List.of(
            offer("minecraft:torch", 64, Requirement.NONE, 2, 0, 0),
            offer("hbm:definitelyfood", 16, Requirement.NONE, 4, 0, 1),
            offer("hbm:nitra", 4, Requirement.CHEMICS, 16, 0, 2),
            // loot2: gun_kit_1 (source 3), matchstick (source 5).
            offer("hbm:gun_kit_1", 1, Requirement.ASSEMBLY, 16, 0, 3),
            offer("hbm:geiger_counter", 1, Requirement.NONE, 16, 0, 4),
            offer("hbm:matchstick", 16, Requirement.STEEL, 2, 0, 5),
            offer("hbm:blueprint_folder", 1, Requirement.ASSEMBLY, 64, 0, 6),
            offer("hbm:blueprint_folder_discover", 1, Requirement.OIL, 256, 0, 7),
            offer("hbm:vending_machine", 1, Requirement.CHEMICS, 64, 0, 8),
            offer("minecraft:jungle_sapling", 1, Requirement.STEEL, 12, 9, 10),
            offer("hbm:plant_flower", 1, Requirement.STEEL, 16, 5, 11),
            offer("hbm:plant_flower_tobacco", 1, Requirement.STEEL, 16, 9, 12),
            offer("hbm:plant_flower_nightshade", 1, Requirement.STEEL, 16, 3, 13),
            offer("hbm:plant_flower_weed", 1, Requirement.STEEL, 4, 10, 14),
            offer("hbm:plant_flower_cd0", 1, Requirement.NUCLEAR, 64, 8, 15),
            offer("hbm:concrete_colored_ext", 16, Requirement.CHEMICS, 4, 0, 16),
            offer("hbm:concrete_colored_ext_machine_stripe", 16, Requirement.CHEMICS, 4, 0, 16),
            offer("hbm:concrete_colored_ext_indigo", 16, Requirement.CHEMICS, 4, 0, 16),
            offer("hbm:concrete_colored_ext_purple", 16, Requirement.CHEMICS, 4, 0, 16),
            offer("hbm:concrete_colored_ext_pink", 16, Requirement.CHEMICS, 4, 0, 16),
            offer("hbm:concrete_colored_ext_hazard", 16, Requirement.CHEMICS, 4, 0, 16),
            offer("hbm:concrete_colored_ext_sand", 16, Requirement.CHEMICS, 4, 0, 16),
            offer("hbm:concrete_colored_ext_bronze", 16, Requirement.CHEMICS, 4, 0, 16),
            offer("hbm:snowglobe", 1, Requirement.CHEMICS, 128, 0, 17),
            offer("hbm:snowglobe_rivetcity", 1, Requirement.CHEMICS, 128, 0, 17),
            offer("hbm:snowglobe_tenpennytower", 1, Requirement.CHEMICS, 128, 0, 17),
            offer("hbm:snowglobe_lucky38", 1, Requirement.CHEMICS, 128, 0, 17),
            offer("hbm:snowglobe_sierramadre", 1, Requirement.CHEMICS, 128, 0, 17),
            offer("hbm:snowglobe_prydwen", 1, Requirement.CHEMICS, 128, 0, 17),
            offer("hbm:plushie_yomi", 1, Requirement.OIL, 16, 10, 18),
            offer("hbm:plushie_numbernine", 1, Requirement.OIL, 16, 10, 18),
            offer("hbm:plushie_hundun", 1, Requirement.OIL, 16, 0, 18),
            offer("hbm:plushie_derg", 1, Requirement.OIL, 16, 0, 18));

    public static final List<Skipped> STANDARD_SKIPPED = List.of(
            new Skipped(9, "vending_machine:1", 1, "variant not flattened (the port has the single vending_machine block)"));

    /**
     * Retained special offers in original source order: the steel-tier ingots, ammo container,
     * gun oil, repair kit, launcher structures, loot crates, crates, spawn worm, the hidden
     * satellite items, yharonite billet, chainsteel, electronium and brittle spade. Kits,
     * jetpacks, other spawn items and the custom NBT kits remain skipped (55 original entries =
     * 34 retained + 21 skipped).
     */
    public static final List<Offer> SPECIAL = List.of(
            offer("minecraft:iron_ingot", 64, Requirement.STEEL, 1, 0, 0),
            offer("hbm:ingot_steel", 64, Requirement.STEEL, 1, 0, 1),
            offer("hbm:ingot_copper", 64, Requirement.STEEL, 1, 0, 2),
            offer("hbm:ingot_red_copper", 64, Requirement.STEEL, 1, 0, 3),
            offer("hbm:ingot_titanium", 64, Requirement.STEEL, 1, 0, 4),
            offer("hbm:ingot_tungsten", 64, Requirement.STEEL, 1, 0, 5),
            offer("hbm:ingot_cobalt", 64, Requirement.STEEL, 1, 0, 6),
            offer("hbm:ingot_desh", 64, Requirement.STEEL, 1, 0, 7),
            offer("hbm:ingot_tantalium", 64, Requirement.STEEL, 5, 0, 8),
            offer("hbm:ingot_bismuth", 16, Requirement.STEEL, 5, 0, 9),
            offer("hbm:ingot_schrabidium", 16, Requirement.STEEL, 5, 0, 10),
            // oreproc2: ingot_euphemium (source 11) is registered now.
            offer("hbm:ingot_euphemium", 8, Requirement.STEEL, 16, 0, 11),
            offer("hbm:ingot_dineutronium", 1, Requirement.STEEL, 16, 0, 12),
            // recipes2b: ingot_starmetal (source 13) is registered by the geology slice.
            offer("hbm:ingot_starmetal", 16, Requirement.STEEL, 8, 0, 13),
            offer("hbm:ingot_semtex", 16, Requirement.STEEL, 1, 0, 14),
            offer("hbm:ingot_u235", 16, Requirement.STEEL, 1, 0, 15),
            offer("hbm:ingot_pu239", 16, Requirement.STEEL, 1, 0, 16),
            // loot2: ammo_container (17), gun_kit_1 (26), gun_kit_2 (27), loot crates (32-34),
            // chainsteel (44) and mysteryshovel (48).
            offer("hbm:ammo_container", 16, Requirement.STEEL, 5, 0, 17),
            offer("hbm:gun_kit_1", 1, Requirement.STEEL, 1, 0, 26),
            offer("hbm:gun_kit_2", 1, Requirement.STEEL, 3, 0, 27),
            // recipes2b: the launcher structures and crates (sources 30, 31, 35, 36) are registered.
            offer("hbm:struct_launcher", 40, Requirement.STEEL, 7, 0, 30),
            offer("hbm:struct_scaffold", 11, Requirement.STEEL, 7, 0, 31),
            offer("hbm:loot_10", 1, Requirement.STEEL, 2, 0, 32),
            offer("hbm:loot_15", 1, Requirement.STEEL, 2, 0, 33),
            offer("hbm:loot_misc", 1, Requirement.STEEL, 2, 0, 34),
            offer("hbm:crate_can", 1, Requirement.STEEL, 1, 0, 35),
            offer("hbm:crate_ammo", 1, Requirement.STEEL, 2, 0, 36),
            // mobs1: spawn_worm (source index 39) retained now that the item is ported.
            offer("hbm:spawn_worm", 1, Requirement.STEEL, 10, 0, 39),
            offer("hbm:sat_laser", 1, Requirement.HIDDEN, 8, 0, 41),
            offer("hbm:sat_gerald", 1, Requirement.HIDDEN, 32, 0, 42),
            offer("hbm:billet_yharonite", 4, Requirement.HIDDEN, 16, 0, 43),
            offer("hbm:ingot_chainsteel", 1, Requirement.HIDDEN, 16, 0, 44),
            offer("hbm:ingot_electronium", 1, Requirement.HIDDEN, 16, 0, 45),
            offer("hbm:mysteryshovel", 1, Requirement.HIDDEN, 16, 0, 48));

    public static final List<Skipped> SPECIAL_SKIPPED = List.of(
            new Skipped(18, "nuke_starter_kit", 1, "ItemStarterKit kit item not ported"),
            new Skipped(19, "nuke_advanced_kit", 1, "ItemStarterKit kit item not ported"),
            new Skipped(20, "nuke_commercially_kit", 1, "ItemStarterKit kit item not ported"),
            new Skipped(21, "boy_kit", 1, "ItemStarterKit kit item not ported"),
            new Skipped(22, "prototype_kit", 1, "ItemStarterKit kit item not ported"),
            new Skipped(23, "missile_kit", 1, "ItemStarterKit kit item not ported"),
            new Skipped(24, "jetpack_vector", 1, "JetpackVectorized item and jetpack flight system not ported"),
            new Skipped(25, "jetpack_tank", 1, "jetpack refuel syringe depends on the unported jetpack armour"),
            new Skipped(28, "struct_launcher_core", 1, "block not ported"),
            new Skipped(29, "struct_launcher_core_large", 1, "block not ported"),
            new Skipped(37, "crucible:3", 1, "damaged crucible sword not ported (the foundry crucible is a different block)"),
            new Skipped(38, "spawn_chopper", 1, "ItemChopper spawn item not ported (EntityHunterChopper absent)"),
            new Skipped(40, "spawn_ufo", 1, "ItemChopper spawn item not ported (EntityUFO absent)"),
            new Skipped(46, "book_of_", 1, "ItemBook guide GUI (ContainerBook/GUIBook) not ported"),
            new Skipped(47, "mese_pickaxe", 1, "Mese tool material, rock-breaker and tool abilities not ported"),
            new Skipped(49, "ntm_dirt", 1, "block not ported"),
            new Skipped(50, "euphemium_kit", 1, "ItemStarterKit kit item not ported"),
            new Skipped(51, "Fusion Man kit", 1, "ItemKitCustom with unported fusion, battery and red-power items"),
            new Skipped(52, "Maid's Cleaning Utensils kit", 1, "ItemKitCustom with unported gun_m2 and ammo_standard"),
            new Skipped(53, "The Nut Bucket kit", 1, "ItemKitNBT with unported rod_of_discord, canned_conserve and pipe_lead"),
            new Skipped(54, "Frenchie's Reward kit", 1, "ItemKitNBT with unported RPA armour and gun_minigun_lacunae"));

    private BobmazonOffers() { }

    private static Offer offer(String itemId, int count, Requirement requirement, int cost, int rating,
                               int sourceIndex) {
        return new Offer(itemId, count, requirement, cost, rating, sourceIndex);
    }

    public static List<Offer> offers(CatalogKind kind) {
        return kind == CatalogKind.STANDARD ? STANDARD : SPECIAL;
    }

    public static List<Skipped> skipped(CatalogKind kind) {
        return kind == CatalogKind.STANDARD ? STANDARD_SKIPPED : SPECIAL_SKIPPED;
    }

    /** {@code GUIScreenBobmazon.getPageCount()}, including its integer division. */
    public static int pageCount(CatalogKind kind) {
        return (offers(kind).size() - 1) / PAGE_SIZE;
    }

    public static int pageOf(int index) {
        return index / PAGE_SIZE;
    }

    public static int firstOfferOnPage(int page) {
        return page * PAGE_SIZE;
    }

    /** Kept offers plus the source entries they replace; 34 standard and 55 special originally. */
    public static int originalCount(CatalogKind kind) {
        int count = offers(kind).size();
        for (Skipped skipped : skipped(kind)) count += skipped.offers();
        return count;
    }
}
