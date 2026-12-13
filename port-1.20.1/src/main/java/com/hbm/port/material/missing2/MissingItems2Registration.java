package com.hbm.port.material.missing2;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Remaining plain items from the 1.7.10 {@code ModItems} registry: materials, machine components,
 * warhead/rocket parts and the plain container items. Every entry is a {@code new Item()} or
 * {@code new ItemCustomLore()} in the original with only name, texture, creative tab, stack size,
 * rarity and (for the container family) {@code setContainerItem}; no right-click, fuel, fluid or
 * update behaviour. {@code ItemCustomLore} only stores tooltip text, so the port uses a plain
 * {@link Item} for it; see NOTES.md for the tooltip deviation.
 *
 * <p>Ids follow the original unlocalised names; each model points at the original texture, which
 * differs from the id for the few items the 1.7.10 source remapped ({@code ingot_weaponsteel} ->
 * {@code ingot_gunsteel}, etc.). Stack size, rarity and the vanilla {@code craftRemainder} keep the
 * original values.</p>
 *
 * <p>HbmPort does not call this class directly. {@code MissingItemsRegistration.register} chains
 * {@code MissingItems2Registration.register(modBus)} immediately after its own setup; when the
 * slices are merged, that call can move next to the other {@code register(modBus)} calls in HbmPort
 * and the {@code registered} guard keeps a double call harmless.</p>
 */
public final class MissingItems2Registration {
    /** Every added id, in registration order (container providers first). */
    public static final String[] ITEM_NAMES = {
            "cell_empty", "particle_empty", "ams_catalyst_blank", "asbestos_cloth",
            "assembly_nuke", "ball_dynamite", "ball_resin", "ball_tatb",
            "ball_tnt", "ballistite", "billet_australium", "billet_australium_greater",
            "billet_australium_lesser", "billet_balefire_gold", "billet_flashlead", "billet_gh336",
            "billet_schrabidium", "biomass", "biomass_compressed", "bolt_spike",
            "bottle2_empty", "bottle_empty", "bottle_mercury", "can_empty",
            "can_key", "canister_napalm", "cap_fritz", "cap_korl",
            "cap_nuka", "cap_quantum", "cap_rad", "cap_sparkle",
            "catalyst_clay", "catalytic_converter", "cell_balefire", "cell_deuterium",
            "cell_puf6", "cell_sas3", "cell_tritium", "cell_uf6",
            "circuit_star", "coal_infernal", "coin_creeper", "coin_maskman",
            "coin_radiation", "coin_token", "coin_ufo", "coin_worm",
            "combine_scrap", "cordite", "crystal_schrabidium", "crystal_schraranium",
            "debris_concrete", "debris_exchanger", "debris_fuel", "debris_graphite",
            "debris_metal", "demon_core_closed", "deuterium_filter", "drill_titanium",
            "ducttape", "dysfunctional_reactor", "entanglement_kit", "fallout",
            "filter_coal", "fins_big_steel", "fins_flat", "fins_quad_titanium",
            "fins_small_steel", "fins_tri_steel", "gem_rad", "gem_sodalite",
            "gem_volcanic", "icf_pellet_depleted", "icf_pellet_empty", "ingot_actinium",
            "ingot_arsenic", "ingot_australium", "ingot_bakelite", "ingot_biorubber",
            "ingot_combine_steel", "ingot_desh", "ingot_dineutronium", "ingot_electronium",
            "ingot_fiberglass", "ingot_gh336", "ingot_lanthanium", "ingot_osmiridium",
            "ingot_pc", "ingot_polymer", "ingot_pvc", "ingot_rubber",
            "ingot_saturnite", "ingot_schrabidate", "ingot_schrabidium", "ingot_weaponsteel",
            "launch_code_piece", "lithium", "magnetron", "missile_assembly",
            "missile_lambda", "missile_soyuz_lander", "nitra", "nitra_small",
            "nugget_australium", "nugget_australium_greater", "nugget_australium_lesser", "nugget_desh",
            "nugget_dineutronium", "nugget_gh336", "nugget_osmiridium", "nugget_schrabidium",
            "part_beryllium", "part_carbon", "part_copper", "part_plutonium",
            "particle_amat", "particle_aschrab", "particle_copper", "particle_dark",
            "particle_higgs", "particle_hydrogen", "particle_lead", "particle_lutece",
            "particle_muon", "particle_sparkticle", "particle_strange", "particle_tachyon",
            "pedestal_steel", "pellet_buckshot", "pellet_charged", "pellet_cluster",
            "pellet_gas", "photo_panel", "plate_armor_ajr", "plate_armor_dnt",
            "plate_armor_fau", "plate_armor_hev", "plate_armor_lunar", "plate_armor_titanium",
            "plate_euphemium", "plate_saturnite", "plate_schrabidium", "plate_weaponsteel",
            "powder_actinium", "powder_astatine", "powder_australium", "powder_bakelite",
            "powder_boron", "powder_bromine", "powder_caesium", "powder_cerium",
            "powder_dineutronium", "powder_dura_steel", "powder_euphemium", "powder_fire",
            "powder_ice", "powder_iodine", "powder_lanthanium", "powder_neodymium",
            "powder_poison", "powder_polymer", "powder_power", "powder_schrabidate",
            "powder_schrabidium", "powder_strontium", "powder_tennessine", "powder_thermite",
            "rag_damp", "rag_piss", "reactor_core", "ring_pull",
            "ring_starmetal", "rocket_fuel", "rod_dual_empty", "rod_empty",
            "rod_quad_empty", "rtg_unit", "rune_blank", "rune_dagaz",
            "rune_hagalaz", "rune_isa", "rune_jera", "rune_thurisaz",
            "safety_fuse", "scrap", "scrap_nuclear", "scrap_oil",
            "seg_10", "seg_15", "seg_20", "shimmer_axe_head",
            "shimmer_handle", "shimmer_head", "solid_fuel", "solid_fuel_bf",
            "solid_fuel_presto", "solid_fuel_presto_bf", "solid_fuel_presto_triplet", "solid_fuel_presto_triplet_bf",
            "syringe_empty", "syringe_metal_empty", "thruster_medium", "thruster_nuclear",
            "thruster_small", "undefined", "warhead_buster_medium", "warhead_buster_small",
            "warhead_cluster_medium", "warhead_cluster_small", "warhead_generic_medium", "warhead_generic_small",
            "warhead_incendiary_medium", "warhead_incendiary_small", "warhead_mirv", "warhead_nuclear",
            "warhead_volcano",
    };
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, Def> DEFS = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    static {
        define();
        for (Def def : DEFS.values()) ITEM_MAP.put(def.id, ITEMS.register(def.id, () -> create(def)));
    }

    private MissingItems2Registration() { }

    private static void define() {
        def("cell_empty");
        def("particle_empty");
        def("ams_catalyst_blank").stack(1);
        def("asbestos_cloth");
        def("assembly_nuke");
        def("ball_dynamite");
        def("ball_resin");
        def("ball_tatb");
        def("ball_tnt");
        def("ballistite");
        def("billet_australium").rarity(Rarity.UNCOMMON);
        def("billet_australium_greater").rarity(Rarity.UNCOMMON);
        def("billet_australium_lesser").rarity(Rarity.UNCOMMON);
        def("billet_balefire_gold").rarity(Rarity.UNCOMMON);
        def("billet_flashlead").rarity(Rarity.UNCOMMON);
        def("billet_gh336").rarity(Rarity.EPIC);
        def("billet_schrabidium").rarity(Rarity.RARE);
        def("biomass");
        def("biomass_compressed");
        def("bolt_spike");
        def("bottle2_empty");
        def("bottle_empty");
        def("bottle_mercury").craft("minecraft:glass_bottle");
        def("can_empty");
        def("can_key");
        def("canister_napalm").craft("canister_empty");
        def("cap_fritz");
        def("cap_korl");
        def("cap_nuka");
        def("cap_quantum");
        def("cap_rad");
        def("cap_sparkle");
        def("catalyst_clay");
        def("catalytic_converter").stack(1);
        def("cell_balefire").craft("cell_empty");
        def("cell_deuterium").craft("cell_empty");
        def("cell_puf6").craft("cell_empty");
        def("cell_sas3").rarity(Rarity.RARE).craft("cell_empty");
        def("cell_tritium").craft("cell_empty");
        def("cell_uf6").craft("cell_empty");
        def("circuit_star").rarity(Rarity.UNCOMMON);
        def("coal_infernal");
        def("coin_creeper").rarity(Rarity.UNCOMMON);
        def("coin_maskman").rarity(Rarity.UNCOMMON);
        def("coin_radiation").rarity(Rarity.UNCOMMON);
        def("coin_token");
        def("coin_ufo").rarity(Rarity.UNCOMMON);
        def("coin_worm").rarity(Rarity.UNCOMMON);
        def("combine_scrap");
        def("cordite");
        def("crystal_schrabidium").rarity(Rarity.RARE);
        def("crystal_schraranium").rarity(Rarity.RARE);
        def("debris_concrete");
        def("debris_exchanger");
        def("debris_fuel");
        def("debris_graphite");
        def("debris_metal");
        def("demon_core_closed");
        def("deuterium_filter");
        def("drill_titanium");
        def("ducttape");
        def("dysfunctional_reactor");
        def("entanglement_kit");
        def("fallout");
        def("filter_coal");
        def("fins_big_steel");
        def("fins_flat");
        def("fins_quad_titanium");
        def("fins_small_steel");
        def("fins_tri_steel");
        def("gem_rad").rarity(Rarity.UNCOMMON);
        def("gem_sodalite");
        def("gem_volcanic").rarity(Rarity.UNCOMMON);
        def("icf_pellet_depleted").stack(1);
        def("icf_pellet_empty");
        def("ingot_actinium");
        def("ingot_arsenic");
        def("ingot_australium").rarity(Rarity.UNCOMMON);
        def("ingot_bakelite");
        def("ingot_biorubber");
        def("ingot_combine_steel");
        def("ingot_desh");
        def("ingot_dineutronium");
        def("ingot_electronium");
        def("ingot_fiberglass");
        def("ingot_gh336").rarity(Rarity.EPIC);
        def("ingot_lanthanium");
        def("ingot_osmiridium").rarity(Rarity.RARE);
        def("ingot_pc");
        def("ingot_polymer");
        def("ingot_pvc");
        def("ingot_rubber");
        def("ingot_saturnite").rarity(Rarity.RARE);
        def("ingot_schrabidate").rarity(Rarity.RARE);
        def("ingot_schrabidium").rarity(Rarity.RARE);
        def("ingot_weaponsteel").tex("ingot_gunsteel");
        def("launch_code_piece").stack(1);
        def("lithium");
        def("magnetron").tex("magnetron_alt");
        def("missile_assembly").stack(1);
        def("missile_lambda").tex("lambda_rocket").stack(1);
        def("missile_soyuz_lander").tex("soyuz_lander").stack(1);
        def("nitra");
        def("nitra_small");
        def("nugget_australium").rarity(Rarity.UNCOMMON);
        def("nugget_australium_greater").rarity(Rarity.UNCOMMON);
        def("nugget_australium_lesser").rarity(Rarity.UNCOMMON);
        def("nugget_desh");
        def("nugget_dineutronium");
        def("nugget_gh336").rarity(Rarity.EPIC);
        def("nugget_osmiridium").rarity(Rarity.RARE);
        def("nugget_schrabidium").rarity(Rarity.RARE);
        def("part_beryllium");
        def("part_carbon");
        def("part_copper");
        def("part_plutonium");
        def("particle_amat").craft("particle_empty");
        def("particle_aschrab").craft("particle_empty");
        def("particle_copper").craft("particle_empty");
        def("particle_dark").craft("particle_empty");
        def("particle_higgs").craft("particle_empty");
        def("particle_hydrogen").craft("particle_empty");
        def("particle_lead").craft("particle_empty");
        def("particle_lutece").craft("particle_empty");
        def("particle_muon").craft("particle_empty");
        def("particle_sparkticle").craft("particle_empty");
        def("particle_strange").craft("particle_empty");
        def("particle_tachyon").craft("particle_empty");
        def("pedestal_steel");
        def("pellet_buckshot").tex("pellets_lead");
        def("pellet_charged").tex("pellets_charged");
        def("pellet_cluster");
        def("pellet_gas");
        def("photo_panel");
        def("plate_armor_ajr");
        def("plate_armor_dnt");
        def("plate_armor_fau");
        def("plate_armor_hev");
        def("plate_armor_lunar");
        def("plate_armor_titanium");
        def("plate_euphemium").rarity(Rarity.EPIC);
        def("plate_saturnite").rarity(Rarity.RARE);
        def("plate_schrabidium").rarity(Rarity.RARE);
        def("plate_weaponsteel").tex("plate_gunsteel");
        def("powder_actinium").rarity(Rarity.EPIC);
        def("powder_astatine").rarity(Rarity.EPIC);
        def("powder_australium").rarity(Rarity.UNCOMMON);
        def("powder_bakelite");
        def("powder_boron").rarity(Rarity.EPIC);
        def("powder_bromine").rarity(Rarity.EPIC);
        def("powder_caesium").rarity(Rarity.EPIC);
        def("powder_cerium").rarity(Rarity.EPIC);
        def("powder_dineutronium");
        def("powder_dura_steel");
        def("powder_euphemium").rarity(Rarity.EPIC);
        def("powder_fire").tex("powder_red_phosphorus");
        def("powder_ice");
        def("powder_iodine").rarity(Rarity.EPIC);
        def("powder_lanthanium").rarity(Rarity.EPIC);
        def("powder_neodymium").rarity(Rarity.EPIC);
        def("powder_poison");
        def("powder_polymer");
        def("powder_power").tex("powder_energy_alt").rarity(Rarity.UNCOMMON);
        def("powder_schrabidate").rarity(Rarity.RARE);
        def("powder_schrabidium").rarity(Rarity.RARE);
        def("powder_strontium").rarity(Rarity.EPIC);
        def("powder_tennessine").rarity(Rarity.EPIC);
        def("powder_thermite");
        def("rag_damp");
        def("rag_piss");
        def("reactor_core");
        def("ring_pull");
        def("ring_starmetal");
        def("rocket_fuel");
        def("rod_dual_empty");
        def("rod_empty");
        def("rod_quad_empty");
        def("rtg_unit");
        def("rune_blank").stack(1);
        def("rune_dagaz").stack(1);
        def("rune_hagalaz").stack(1);
        def("rune_isa").stack(1);
        def("rune_jera").stack(1);
        def("rune_thurisaz").stack(1);
        def("safety_fuse");
        def("scrap");
        def("scrap_nuclear");
        def("scrap_oil");
        def("seg_10");
        def("seg_15");
        def("seg_20");
        def("shimmer_axe_head");
        def("shimmer_handle");
        def("shimmer_head").tex("shimmer_head_original");
        def("solid_fuel");
        def("solid_fuel_bf");
        def("solid_fuel_presto");
        def("solid_fuel_presto_bf");
        def("solid_fuel_presto_triplet");
        def("solid_fuel_presto_triplet_bf");
        def("syringe_empty");
        def("syringe_metal_empty");
        def("thruster_medium");
        def("thruster_nuclear");
        def("thruster_small");
        def("undefined");
        def("warhead_buster_medium");
        def("warhead_buster_small");
        def("warhead_cluster_medium");
        def("warhead_cluster_small");
        def("warhead_generic_medium");
        def("warhead_generic_small");
        def("warhead_incendiary_medium");
        def("warhead_incendiary_small");
        def("warhead_mirv");
        def("warhead_nuclear");
        def("warhead_volcano");
    }

    private static Item create(Def def) {
        Item.Properties properties = new Item.Properties().stacksTo(def.stack);
        if (def.rarity != null) properties.rarity(def.rarity);
        if (def.container != null) properties.craftRemainder(resolveContainer(def.container));
        return new Item(properties);
    }

    private static Item resolveContainer(String id) {
        if (id.indexOf(':') >= 0) return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        Item own = item(id);
        return own != null ? own : ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    private static Def def(String id) {
        Def def = new Def(id);
        DEFS.put(id, def);
        return def;
    }

    /** Registers the slice on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(MissingItems2Registration::addCreativeItems);
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    public static String texture(String name) {
        Def def = DEFS.get(name);
        return def == null ? null : def.texture;
    }

    public static String container(String name) {
        Def def = DEFS.get(name);
        return def == null ? null : def.container;
    }

    /** Everything this slice contributes to the creative screen. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    public static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);
    }

    private static final class Def {
        private final String id;
        private String texture;
        private int stack = 64;
        private Rarity rarity;
        private String container;

        private Def(String id) {
            this.id = id;
            this.texture = id;
        }

        private Def tex(String value) {
            texture = value;
            return this;
        }

        private Def stack(int value) {
            stack = value;
            return this;
        }

        private Def rarity(Rarity value) {
            rarity = value;
            return this;
        }

        private Def craft(String value) {
            container = value;
            return this;
        }
    }
}
