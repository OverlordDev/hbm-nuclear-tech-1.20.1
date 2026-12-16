package com.hbm.port.world.loot;

import com.hbm.port.weapon.grenade.GrenadeExtra;
import com.hbm.port.weapon.grenade.GrenadeFilling;
import com.hbm.port.weapon.grenade.GrenadeFuze;
import com.hbm.port.weapon.grenade.GrenadeShell;
import com.hbm.port.weapon.grenade.ItemGrenadeUniversal;
import java.util.List;
import java.util.Map;

/**
 * Port of {@code com.hbm.itempool.ItemPoolsPile}: the fourteen pile pools the original
 * {@code LootGenerator} draws from, in the original order with the original weights and
 * count ranges.
 *
 * <p>Metadata entries map the way the rest of the port maps them: {@code ammo_standard}
 * ordinals become the per-calibre port items ({@code ammo_g12}, {@code ammo_m357_sp},
 * {@code ammo_nuke_*}), germ-warfare universal grenades become
 * {@code ItemGrenadeUniversal.make(...)} stacks, {@code wire_fine} material ids become
 * {@code wire_fine_<material>}, {@code canned_conserve} metadata follows
 * {@code EnumFoodType} order (0 beef, 2 mystery), and {@code powder_ash} metadata 0 (WOOD)
 * becomes the port's flattened {@code ash_wood}. The garbage pool's material-encoded
 * metas decode through {@code Mats} ids: pipe 2600 is iron ({@code pipes_iron}) and bolt
 * 8200 is lead ({@code bolt_lead}). The loot2 slice registered every missing entry item
 * ({@code bottle_nuka}/{@code bottle_quantum}, {@code siox}, {@code wrench},
 * {@code canteen_vodka}, the taurun armour set, {@code ammo_container}, the {@code casing_*}
 * set and the appended {@code G40_HE} calibre); {@code defuser} resolves to the deton slice
 * item, so every pile pool entry now resolves at roll time.</p>
 */
public final class LootPoolsPile {
    public static final String POOL_PILE_HIVE = "POOL_PILE_HIVE";
    public static final String POOL_PILE_BONES = "POOL_PILE_BONES";
    public static final String POOL_PILE_CAPS = "POOL_PILE_CAPS";
    public static final String POOL_PILE_MED_SYRINGE = "POOL_PILE_MED_SYRINGE";
    public static final String POOL_PILE_MED_PILLS = "POOL_PILE_MED_PILLS";
    public static final String POOL_PILE_MAKESHIFT_GUN = "POOL_PILE_MAKESHIFT_GUN";
    public static final String POOL_PILE_MAKESHIFT_WRENCH = "POOL_PILE_MAKESHIFT_WRENCH";
    public static final String POOL_PILE_MAKESHIFT_PLATES = "POOL_PILE_MAKESHIFT_PLATES";
    public static final String POOL_PILE_MAKESHIFT_WIRE = "POOL_PILE_MAKESHIFT_WIRE";
    public static final String POOL_PILE_NUKE_STORAGE = "POOL_PILE_NUKE_STORAGE";
    public static final String POOL_PILE_OF_GARBAGE = "POOL_PILE_OF_GARBAGE";
    public static final String POOL_PILE_MECHANICAL = "POOL_PILE_MECHANICAL";
    public static final String POOL_PILE_GEAR = "POOL_PILE_GEAR";
    public static final String POOL_PILE_SUPPLIES = "POOL_PILE_SUPPLIES";

    private LootPoolsPile() { }

    static void init(Map<String, List<LootPool.Entry>> pools) {
        pools.put(POOL_PILE_HIVE, List.of(
                e("minecraft:iron_ingot", 1, 3, 10),
                e("hbm:ingot_steel", 1, 2, 10),
                e("hbm:ingot_aluminium", 1, 2, 10),
                e("hbm:scrap", 3, 6, 10),
                e("hbm:gas_mask_m65", 1, 1, 10),
                e("hbm:steel_plate", 1, 1, 5),
                e("hbm:steel_legs", 1, 1, 5),
                e("hbm:steel_pickaxe", 1, 1, 5),
                e("hbm:steel_shovel", 1, 1, 5),
                e("hbm:gun_maresleg", 1, 1, 5),
                e("hbm:gun_light_revolver", 1, 1, 1),
                grenade(GrenadeShell.FRAG, GrenadeFilling.HE, GrenadeFuze.S3, GrenadeExtra.FRAG_SLEEVE, 1, 2, 5),
                grenade(GrenadeShell.STICK, GrenadeFilling.DEMO, GrenadeFuze.IMPACT, null, 1, 2, 3),
                e("hbm:ammo_g12", 4, 4, 10),
                e("hbm:ammo_m357_sp", 6, 12, 10),
                e("hbm:ammo_g40_he", 1, 1, 2),
                e("hbm:bottle_nuka", 1, 2, 20),
                e("hbm:bottle_quantum", 1, 2, 1),
                e("hbm:definitelyfood", 5, 12, 20),
                e("hbm:egg_glyphid", 1, 3, 30),
                e("hbm:syringe_metal_stimpak", 1, 1, 5),
                e("hbm:iv_blood", 1, 1, 10),
                e("minecraft:experience_bottle", 1, 3, 5)));

        pools.put(POOL_PILE_BONES, List.of(
                e("minecraft:bone", 1, 1, 10),
                e("minecraft:rotten_flesh", 1, 1, 5),
                e("hbm:biomass", 1, 1, 2)));

        pools.put(POOL_PILE_CAPS, List.of(
                e("hbm:cap_nuka", 4, 4, 20),
                e("hbm:cap_quantum", 4, 4, 3),
                e("hbm:cap_sparkle", 4, 4, 1)));

        pools.put(POOL_PILE_MED_SYRINGE, List.of(
                e("hbm:syringe_metal_stimpak", 1, 1, 10),
                e("hbm:syringe_metal_medx", 1, 1, 5),
                e("hbm:syringe_metal_psycho", 1, 1, 5)));

        pools.put(POOL_PILE_MED_PILLS, List.of(
                e("hbm:radaway", 1, 1, 10),
                e("hbm:radx", 1, 1, 10),
                e("hbm:iv_blood", 1, 1, 15),
                e("hbm:siox", 1, 1, 5)));

        pools.put(POOL_PILE_MAKESHIFT_GUN, List.of(e("hbm:gun_maresleg", 1, 1, 10)));
        pools.put(POOL_PILE_MAKESHIFT_WRENCH, List.of(e("hbm:wrench", 1, 1, 10)));
        pools.put(POOL_PILE_MAKESHIFT_PLATES, List.of(e("hbm:plate_steel", 1, 1, 10)));
        pools.put(POOL_PILE_MAKESHIFT_WIRE, List.of(e("hbm:wire_fine_aluminium", 1, 1, 10)));

        pools.put(POOL_PILE_NUKE_STORAGE, List.of(
                e("hbm:ammo_nuke_standard", 1, 1, 50),
                e("hbm:ammo_nuke_high", 1, 1, 10),
                e("hbm:ammo_nuke_tots", 1, 1, 10)));

        pools.put(POOL_PILE_OF_GARBAGE, List.of(
                e("hbm:pipes_iron", 0, 2, 20),
                e("hbm:scrap", 1, 5, 20),
                e("hbm:dust", 1, 3, 40),
                e("hbm:dust_tiny", 1, 7, 40),
                e("hbm:powder_cement", 1, 6, 40),
                e("hbm:nugget_lead", 0, 3, 20),
                e("hbm:wire_fine_lead", 1, 2, 20),
                e("hbm:ash_wood", 0, 1, 15),
                e("hbm:plate_lead", 0, 1, 15),
                e("minecraft:string", 0, 1, 15),
                e("hbm:bolt_lead", 0, 2, 15),
                e("hbm:pin", 0, 2, 15),
                e("hbm:cap_nuka", 0, 8, 15),
                e("hbm:plate_iron", 0, 2, 15),
                e("hbm:fallout", 0, 2, 15),
                e("hbm:coil_tungsten", 0, 2, 15),
                e("hbm:can_empty", 0, 1, 15),
                e("hbm:ingot_asbestos", 0, 1, 15),
                e("hbm:syringe_metal_empty", 0, 1, 15),
                e("hbm:syringe_empty", 0, 1, 15),
                e("hbm:pipes_lead", 0, 1, 5),
                e("hbm:motor", 0, 1, 5),
                e("hbm:canned_mystery", 0, 1, 5)));

        pools.put(POOL_PILE_MECHANICAL, List.of(
                e("hbm:defuser", 1, 1, 30),
                e("hbm:screwdriver", 1, 1, 30),
                e("hbm:wire_fine_copper", 8, 12, 120),
                e("hbm:plate_steel", 3, 8, 40),
                e("hbm:plate_copper", 2, 5, 40),
                e("hbm:coil_copper", 2, 5, 40),
                e("hbm:coil_tungsten", 2, 5, 40)));

        pools.put(POOL_PILE_GEAR, List.of(
                e("hbm:defuser", 1, 1, 40),
                e("hbm:screwdriver", 1, 1, 30),
                e("hbm:canteen_vodka", 1, 1, 40),
                e("hbm:casing_small_steel", 1, 4, 30),
                e("hbm:casing_small", 3, 8, 40),
                e("hbm:casing_buckshot", 3, 8, 40),
                e("hbm:canned_beef", 2, 5, 40),
                e("hbm:taurun_helmet", 1, 1, 20),
                e("hbm:taurun_plate", 1, 1, 20),
                e("hbm:taurun_legs", 1, 1, 20),
                e("hbm:taurun_boots", 1, 1, 20)));

        pools.put(POOL_PILE_SUPPLIES, List.of(
                grenade(GrenadeShell.FRAG, GrenadeFilling.HE, GrenadeFuze.S3, GrenadeExtra.FRAG_SLEEVE, 3, 5, 10),
                grenade(GrenadeShell.FRAG, GrenadeFilling.HE, GrenadeFuze.S3, GrenadeExtra.FRAG_SLEEVE, 3, 5, 10),
                grenade(GrenadeShell.FRAG, GrenadeFilling.HE, GrenadeFuze.S3, GrenadeExtra.FRAG_SLEEVE, 3, 5, 10),
                e("hbm:syringe_metal_stimpak", 3, 5, 30),
                e("hbm:syringe_metal_psycho", 3, 5, 30),
                e("hbm:syringe_antidote", 1, 2, 30),
                e("hbm:ammo_container", 2, 3, 40)));
    }

    private static LootPool.Entry e(String itemId, int min, int max, int weight) {
        return new LootPool.Entry(itemId, min, max, weight);
    }

    private static LootPool.Entry grenade(GrenadeShell shell, GrenadeFilling filling, GrenadeFuze fuze,
                                          GrenadeExtra extra, int min, int max, int weight) {
        return new LootPool.Entry(() -> ItemGrenadeUniversal.make(shell, filling, fuze, extra), min, max, weight);
    }
}
