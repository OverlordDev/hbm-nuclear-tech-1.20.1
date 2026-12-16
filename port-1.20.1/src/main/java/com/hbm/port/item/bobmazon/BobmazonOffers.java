package com.hbm.port.item.bobmazon;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.item.kits.KitCustomItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of {@code com.hbm.handler.BobmazonOfferFactory}.
 *
 * <p>The two original lists are kept in their original order. Every entry carries its original
 * statement index in {@link #sourceIndex} and every offer whose original item or NBT payload is
 * not expressible in the port is listed in {@link #STANDARD_SKIPPED} or
 * {@link #SPECIAL_SKIPPED} with that same index. The retained offers keep the exact original
 * prices, stack sizes, ratings and requirements. The {@code variant} field carries the original
 * item metadata/NBT that 1.20.1 has no metadata slot for: {@code vending_machine:1} becomes
 * {@code BlockStateTag {snacks:"true"}}, {@code crucible:3} becomes damage 3, and the two NBT
 * kits carry their original item lists/names/colors.</p>
 *
 * <p>Pages are the original fixed three offers per page: {@code pageCount = (size - 1) / 3} in
 * integer arithmetic, exactly like {@code GUIScreenBobmazon.getPageCount()}.</p>
 */
public final class BobmazonOffers {
    /** {@code GUIScreenBobmazon.Requirement}; the achievement behind each value is not ported. */
    public enum Requirement { NONE, STEEL, ASSEMBLY, CHEMICS, OIL, NUCLEAR, HIDDEN }

    /** The two original catalogs: {@code ModItems.bobmazon} and {@code ModItems.bobmazon_hidden}. */
    public enum CatalogKind { STANDARD, SPECIAL }

    /** One original offer: item id, stack size, requirement, price in caps and original rating. */
    public record Offer(String itemId, int count, Requirement requirement, int cost, int rating,
                        int sourceIndex, @Nullable String variant) {
        public Offer(String itemId, int count, Requirement requirement, int cost, int rating, int sourceIndex) {
            this(itemId, count, requirement, cost, rating, sourceIndex, null);
        }

        public Item item() {
            ResourceLocation id = ResourceLocation.tryParse(this.itemId);
            return id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        }

        public ItemStack stack() {
            ItemStack stack = new ItemStack(this.item(), this.count);
            if ("vending_snacks".equals(this.variant)) {
                stack.getOrCreateTagElement("BlockStateTag").putString("snacks", "true");
            } else if ("crucible_damaged".equals(this.variant)) {
                stack.setDamageValue(3);
            } else if ("fusion_man".equals(this.variant)) {
                return fusionManStack();
            } else if ("nut_bucket".equals(this.variant)) {
                return nutBucketStack();
            } else if ("maid_kit".equals(this.variant)) {
                return maidKitStack();
            } else if ("frenchie_kit".equals(this.variant)) {
                return frenchieKitStack();
            }
            return stack;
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
     * All 34 original standard offers: torch, MRE, nitra, gun kit, geiger counter, matchstick,
     * the two blueprint folders, the two vending machine variants (source 8 regular, source 9
     * snacks), the jungle sapling, five flowers, eight extended concretes, six snowglobes and
     * four plushies. No standard offer is skipped.
     */
    public static final List<Offer> STANDARD = List.of(
            offer("minecraft:torch", 64, Requirement.NONE, 2, 0, 0),
            offer("hbm:definitelyfood", 16, Requirement.NONE, 4, 0, 1),
            offer("hbm:nitra", 4, Requirement.CHEMICS, 16, 0, 2),
            offer("hbm:gun_kit_1", 1, Requirement.ASSEMBLY, 16, 0, 3),
            offer("hbm:geiger_counter", 1, Requirement.NONE, 16, 0, 4),
            offer("hbm:matchstick", 16, Requirement.STEEL, 2, 0, 5),
            offer("hbm:blueprint_folder", 1, Requirement.ASSEMBLY, 64, 0, 6),
            offer("hbm:blueprint_folder_discover", 1, Requirement.OIL, 256, 0, 7),
            offer("hbm:vending_machine", 1, Requirement.CHEMICS, 64, 0, 8),
            offer("hbm:vending_machine", 1, Requirement.CHEMICS, 64, 0, 9, "vending_snacks"),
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

    public static final List<Skipped> STANDARD_SKIPPED = List.of();

    /**
     * All 55 original special offers, including source 52 ("Maid's Cleaning Utensils") and 54
     * ("Frenchie's Reward") whose {@code ItemKitCustom}/{@code ItemKitNBT} contents are now fully
     * available after the weapons1 slice ({@code gun_m2}, {@code gun_autoshotgun},
     * {@code gun_minigun_lacunae}). No special offer is skipped.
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
            offer("hbm:ingot_euphemium", 8, Requirement.STEEL, 16, 0, 11),
            offer("hbm:ingot_dineutronium", 1, Requirement.STEEL, 16, 0, 12),
            offer("hbm:ingot_starmetal", 16, Requirement.STEEL, 8, 0, 13),
            offer("hbm:ingot_semtex", 16, Requirement.STEEL, 1, 0, 14),
            offer("hbm:ingot_u235", 16, Requirement.STEEL, 1, 0, 15),
            offer("hbm:ingot_pu239", 16, Requirement.STEEL, 1, 0, 16),
            offer("hbm:ammo_container", 16, Requirement.STEEL, 5, 0, 17),
            offer("hbm:nuke_starter_kit", 1, Requirement.STEEL, 5, 0, 18),
            offer("hbm:nuke_advanced_kit", 1, Requirement.STEEL, 5, 0, 19),
            offer("hbm:nuke_commercially_kit", 1, Requirement.STEEL, 5, 0, 20),
            offer("hbm:boy_kit", 1, Requirement.STEEL, 5, 0, 21),
            offer("hbm:prototype_kit", 1, Requirement.STEEL, 10, 0, 22),
            offer("hbm:missile_kit", 1, Requirement.STEEL, 5, 0, 23),
            offer("hbm:jetpack_vector", 1, Requirement.STEEL, 2, 0, 24),
            offer("hbm:jetpack_tank", 1, Requirement.STEEL, 2, 0, 25),
            offer("hbm:gun_kit_1", 1, Requirement.STEEL, 1, 0, 26),
            offer("hbm:gun_kit_2", 1, Requirement.STEEL, 3, 0, 27),
            offer("hbm:struct_launcher_core", 1, Requirement.STEEL, 3, 0, 28),
            offer("hbm:struct_launcher_core_large", 1, Requirement.STEEL, 3, 0, 29),
            offer("hbm:struct_launcher", 40, Requirement.STEEL, 7, 0, 30),
            offer("hbm:struct_scaffold", 11, Requirement.STEEL, 7, 0, 31),
            offer("hbm:loot_10", 1, Requirement.STEEL, 2, 0, 32),
            offer("hbm:loot_15", 1, Requirement.STEEL, 2, 0, 33),
            offer("hbm:loot_misc", 1, Requirement.STEEL, 2, 0, 34),
            offer("hbm:crate_can", 1, Requirement.STEEL, 1, 0, 35),
            offer("hbm:crate_ammo", 1, Requirement.STEEL, 2, 0, 36),
            offer("hbm:crucible", 1, Requirement.STEEL, 10, 0, 37, "crucible_damaged"),
            offer("hbm:spawn_chopper", 1, Requirement.STEEL, 10, 0, 38),
            offer("hbm:spawn_worm", 1, Requirement.STEEL, 10, 0, 39),
            offer("hbm:spawn_ufo", 1, Requirement.STEEL, 10, 0, 40),
            offer("hbm:sat_laser", 1, Requirement.HIDDEN, 8, 0, 41),
            offer("hbm:sat_gerald", 1, Requirement.HIDDEN, 32, 0, 42),
            offer("hbm:billet_yharonite", 4, Requirement.HIDDEN, 16, 0, 43),
            offer("hbm:ingot_chainsteel", 1, Requirement.HIDDEN, 16, 0, 44),
            offer("hbm:ingot_electronium", 1, Requirement.HIDDEN, 16, 0, 45),
            offer("hbm:book_of_", 1, Requirement.HIDDEN, 16, 0, 46),
            offer("hbm:mese_pickaxe", 1, Requirement.HIDDEN, 16, 0, 47),
            offer("hbm:mysteryshovel", 1, Requirement.HIDDEN, 16, 0, 48),
            offer("hbm:ntm_dirt", 1, Requirement.HIDDEN, 16, 0, 49),
            offer("hbm:euphemium_kit", 1, Requirement.HIDDEN, 64, 0, 50),
            offer("hbm:kit_custom", 1, Requirement.HIDDEN, 64, 0, 51, "fusion_man"),
            offer("hbm:kit_custom", 1, Requirement.HIDDEN, 64, 0, 52, "maid_kit"),
            offer("hbm:kit_custom", 1, Requirement.HIDDEN, 64, 0, 53, "nut_bucket"),
            offer("hbm:kit_custom", 1, Requirement.HIDDEN, 32, 0, 54, "frenchie_kit"));

    public static final List<Skipped> SPECIAL_SKIPPED = List.of();

    private BobmazonOffers() { }

    private static Offer offer(String itemId, int count, Requirement requirement, int cost, int rating,
                               int sourceIndex) {
        return new Offer(itemId, count, requirement, cost, rating, sourceIndex);
    }

    private static Offer offer(String itemId, int count, Requirement requirement, int cost, int rating,
                               int sourceIndex, String variant) {
        return new Offer(itemId, count, requirement, cost, rating, sourceIndex, variant);
    }

    private static Item stackItem(String path) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", path));
    }

    private static ItemStack stack(String path, int count) {
        return new ItemStack(stackItem(path), count);
    }

    private static ItemStack fluidBarrel(com.hbm.port.api.fluid.HbmFluid fluid, int count) {
        ItemStack stack = FluidContainerItem.create(ContainerRegistration.FLUID_BARREL_FULL, fluid);
        stack.setCount(count);
        return stack;
    }

    /** The original "Fusion Man" {@code ItemKitCustom.create(...)} payload. */
    public static ItemStack fusionManStack() {
        return KitCustomItem.createCustom("Fusion Man", "For the nuclear physicist on the go",
                0xFF00FF, 0x800080,
                stack("fusion_klystron", 1), stack("fusion_torus", 1), stack("fusion_mhdt", 1),
                stack("machine_intake", 3), stack("battery_spark", 1), stack("machine_chemical_factory", 4),
                stack("machine_fluidtank", 8), stack("red_wire_coated", 64), stack("red_cable", 64),
                fluidBarrel(HbmFluids.DEUTERIUM, 64), fluidBarrel(HbmFluids.TRITIUM, 64),
                fluidBarrel(HbmFluids.PERFLUOROMETHYL, 64), stack("red_pylon_large", 8),
                stack("substation", 4), stack("red_connector", 64), stack("wiring_red_copper", 1),
                stack("machine_chungus", 3), stack("template_folder", 1),
                new ItemStack(Items.PAPER, 64), new ItemStack(Items.INK_SAC, 64));
    }

    /** The original "Maid's Cleaning Utensils" {@code ItemKitCustom.create(...)} payload. */
    public static ItemStack maidKitStack() {
        return KitCustomItem.createCustom("Maid's Cleaning Utensils", "For the hard to reach spots",
                0x00FF00, 0x008000,
                stack("gun_m2", 1),
                stack("ammo_bmg50_du", 64), stack("ammo_bmg50_du", 64), stack("ammo_bmg50_du", 64),
                stack("ammo_bmg50_du", 64), stack("ammo_bmg50_du", 64),
                stack("gun_autoshotgun", 1),
                stack("ammo_g12_magnum", 64), stack("ammo_g12_magnum", 64), stack("ammo_g12_magnum", 64),
                stack("ammo_g12_explosive", 64), stack("ammo_g12_explosive", 64));
    }

    /** The original "Frenchie's Reward" {@code ItemKitNBT.create(...)} payload. */
    public static ItemStack frenchieKitStack() {
        return KitCustomItem.withDisplayName(KitCustomItem.createNbt(
                stack("rpa_helmet", 1), stack("rpa_plate", 1), stack("rpa_legs", 1), stack("rpa_boots", 1),
                stack("gun_minigun_lacunae", 1),
                stack("ammo_capacitor_overcharge", 64), stack("ammo_capacitor_overcharge", 64),
                stack("ammo_capacitor_overcharge", 64)), "Frenchie's Reward");
    }

    /** The original "The Nut Bucket" {@code ItemKitNBT.create(...)} payload. */
    public static ItemStack nutBucketStack() {
        ItemStack discord = stack("rod_of_discord", 1);
        discord.setHoverName(Component.literal("Cock Joke"));
        ItemStack slime = stack("canned_slime", 64);
        slime.setHoverName(Component.literal("Class A Horse Semen"));
        ItemStack pipe = stack("weapon_pipe_lead", 1);
        pipe.setHoverName(Component.literal("Get Nutted, Dumbass"));
        ItemStack gem = stack("gem_alexandrite", 1);
        return KitCustomItem.withDisplayName(KitCustomItem.createNbt(discord, slime, pipe, gem), "The Nut Bucket");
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
