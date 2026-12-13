package com.hbm.port.missile.assembly;

import com.hbm.port.missile.assembly.ItemCustomMissilePart.FuelType;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartType;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.Rarity;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.WarheadType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The complete original custom-missile part table from {@code ModItems} (122 items): 5 chips,
 * 16 warheads, 74 fuselages, 7 fin sets and 20 thrusters. Every id is the original unlocalized
 * name (1.7.10 had no metadata variants); every value is transcribed from the original
 * {@code makeChip/makeWarhead/makeFuselage/makeStability/makeThruster} call and its chained
 * setters. The only id that does not follow the variable name is the original
 * {@code mp_stability_20_flat}, registered as {@code mp_s_20}.
 */
public final class MissileParts {
    public static final List<PartSpec> SPECS = List.of(
            thruster("mp_thruster_10_kerosene", FuelType.KEROSENE, 1F, 1.5F, PartSize.SIZE_10, 10F, null, null, null, null),
            thruster("mp_thruster_10_solid", FuelType.SOLID, 1F, 1.5F, PartSize.SIZE_10, 15F, null, null, null, null),
            thruster("mp_thruster_10_xenon", FuelType.XENON, 1F, 1.5F, PartSize.SIZE_10, 5F, null, null, null, null),
            thruster("mp_thruster_15_kerosene", FuelType.KEROSENE, 1F, 7.5F, PartSize.SIZE_15, 15F, null, null, null, null),
            thruster("mp_thruster_15_kerosene_dual", FuelType.KEROSENE, 1F, 2.5F, PartSize.SIZE_15, 15F, null, null, null, null),
            thruster("mp_thruster_15_kerosene_triple", FuelType.KEROSENE, 1F, 5F, PartSize.SIZE_15, 15F, null, null, null, null),
            thruster("mp_thruster_15_solid", FuelType.SOLID, 1F, 5F, PartSize.SIZE_15, 20F, null, null, null, null),
            thruster("mp_thruster_15_solid_hexdecuple", FuelType.SOLID, 1F, 5F, PartSize.SIZE_15, 25F, Rarity.UNCOMMON, null, null, null),
            thruster("mp_thruster_15_hydrogen", FuelType.HYDROGEN, 1F, 7.5F, PartSize.SIZE_15, 20F, null, null, null, null),
            thruster("mp_thruster_15_hydrogen_dual", FuelType.HYDROGEN, 1F, 2.5F, PartSize.SIZE_15, 15F, null, null, null, null),
            thruster("mp_thruster_15_balefire_short", FuelType.BALEFIRE, 1F, 5F, PartSize.SIZE_15, 25F, null, null, null, null),
            thruster("mp_thruster_15_balefire", FuelType.BALEFIRE, 1F, 5F, PartSize.SIZE_15, 25F, null, null, null, null),
            thruster("mp_thruster_15_balefire_large", FuelType.BALEFIRE, 1F, 7.5F, PartSize.SIZE_15, 35F, null, null, null, null),
            thruster("mp_thruster_15_balefire_large_rad", FuelType.BALEFIRE, 1F, 7.5F, PartSize.SIZE_15, 35F, Rarity.UNCOMMON, null, "The Master", null),
            thruster("mp_thruster_20_kerosene", FuelType.KEROSENE, 1F, 100F, PartSize.SIZE_20, 30F, null, null, null, null),
            thruster("mp_thruster_20_kerosene_dual", FuelType.KEROSENE, 1F, 100F, PartSize.SIZE_20, 30F, null, null, null, null),
            thruster("mp_thruster_20_kerosene_triple", FuelType.KEROSENE, 1F, 100F, PartSize.SIZE_20, 30F, null, null, null, null),
            thruster("mp_thruster_20_solid", FuelType.SOLID, 1F, 100F, PartSize.SIZE_20, 35F, null, null, null, "It's basically just a big hole at the end of the fuel tank."),
            thruster("mp_thruster_20_solid_multi", FuelType.SOLID, 1F, 100F, PartSize.SIZE_20, 35F, null, null, null, null),
            thruster("mp_thruster_20_solid_multier", FuelType.SOLID, 1F, 100F, PartSize.SIZE_20, 35F, null, null, null, "Did I miscount? Hope not."),
            fins("mp_stability_10_flat", 0.5F, PartSize.SIZE_10, 10F, null, null, null, null),
            fins("mp_stability_10_cruise", 0.25F, PartSize.SIZE_10, 5F, null, null, null, null),
            fins("mp_stability_10_space", 0.35F, PartSize.SIZE_10, 5F, Rarity.COMMON, null, null, "Standing there alone, the ship is waiting / All systems are go, are you sure?"),
            fins("mp_stability_15_flat", 0.5F, PartSize.SIZE_15, 10F, null, null, null, null),
            fins("mp_stability_15_thin", 0.35F, PartSize.SIZE_15, 5F, null, null, null, null),
            fins("mp_stability_15_soyuz", 0.25F, PartSize.SIZE_15, 15F, Rarity.COMMON, null, null, "Союз!"),
            fins("mp_s_20", 0.5F, PartSize.SIZE_20, 0F, null, null, null, null),
            fuselage("mp_fuselage_10_kerosene", FuelType.KEROSENE, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 20F, null, null, "Hoboy", null),
            fuselage("mp_fuselage_10_kerosene_camo", FuelType.KEROSENE, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 20F, Rarity.COMMON, "Camo", null, null),
            fuselage("mp_fuselage_10_kerosene_desert", FuelType.KEROSENE, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 20F, Rarity.COMMON, "Desert Camo", null, null),
            fuselage("mp_fuselage_10_kerosene_sky", FuelType.KEROSENE, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 20F, Rarity.COMMON, "Sky Camo", null, null),
            fuselage("mp_fuselage_10_kerosene_flames", FuelType.KEROSENE, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 20F, Rarity.UNCOMMON, "Sick Flames", null, null),
            fuselage("mp_fuselage_10_kerosene_insulation", FuelType.KEROSENE, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 25F, Rarity.COMMON, "Orange Insulation", null, null),
            fuselage("mp_fuselage_10_kerosene_sleek", FuelType.KEROSENE, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 35F, Rarity.RARE, "IF-R&D", null, null),
            fuselage("mp_fuselage_10_kerosene_metal", FuelType.KEROSENE, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.UNCOMMON, "Bolted Metal", "Hoboy", null),
            fuselage("mp_fuselage_10_kerosene_taint", FuelType.KEROSENE, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 20F, Rarity.UNCOMMON, "Tainted", "Sam", null),
            fuselage("mp_fuselage_10_solid", FuelType.SOLID, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 25F, null, null, null, null),
            fuselage("mp_fuselage_10_solid_flames", FuelType.SOLID, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 25F, Rarity.UNCOMMON, "Sick Flames", null, null),
            fuselage("mp_fuselage_10_solid_insulation", FuelType.SOLID, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.COMMON, "Orange Insulation", null, null),
            fuselage("mp_fuselage_10_solid_sleek", FuelType.SOLID, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 35F, Rarity.RARE, "IF-R&D", null, null),
            fuselage("mp_fuselage_10_solid_soviet_glory", FuelType.SOLID, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 35F, Rarity.EPIC, "Soviet Glory", "Hoboy", null),
            fuselage("mp_fuselage_10_solid_cathedral", FuelType.SOLID, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 25F, Rarity.RARE, "Unholy Cathedral", "Satan", "Quakeesque!"),
            fuselage("mp_fuselage_10_solid_moonlit", FuelType.SOLID, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 25F, Rarity.UNCOMMON, "Moonlit", "The Master & Hoboy", null),
            fuselage("mp_fuselage_10_solid_battery", FuelType.SOLID, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.UNCOMMON, "Ecstatic", "wolfmonster222", "I got caught eating batteries again :("),
            fuselage("mp_fuselage_10_solid_duracell", FuelType.SOLID, 2500F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.RARE, "Duracell", "Hoboy", "The crunchiest battery on the market!"),
            fuselage("mp_fuselage_10_xenon", FuelType.XENON, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 20F, null, null, null, null),
            fuselage("mp_fuselage_10_xenon_bhole", FuelType.XENON, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 20F, Rarity.RARE, "Morceus-1457", "Sten89", null),
            fuselage("mp_fuselage_10_long_kerosene", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, null, null, "Hoboy", null),
            fuselage("mp_fuselage_10_long_kerosene_camo", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.COMMON, "Camo", null, null),
            fuselage("mp_fuselage_10_long_kerosene_desert", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.COMMON, "Desert Camo", null, null),
            fuselage("mp_fuselage_10_long_kerosene_sky", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.COMMON, "Sky Camo", null, null),
            fuselage("mp_fuselage_10_long_kerosene_flames", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.UNCOMMON, "Sick Flames", null, null),
            fuselage("mp_fuselage_10_long_kerosene_insulation", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 35F, Rarity.COMMON, "Orange Insulation", null, null),
            fuselage("mp_fuselage_10_long_kerosene_sleek", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 40F, Rarity.RARE, "IF-R&D", null, null),
            fuselage("mp_fuselage_10_long_kerosene_metal", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 35F, Rarity.UNCOMMON, null, "Hoboy", null),
            fuselage("mp_fuselage_10_long_kerosene_dash", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.EPIC, "Dash", "Sam", "I wash my hands of it."),
            fuselage("mp_fuselage_10_long_kerosene_taint", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.UNCOMMON, "Tainted", "Sam", null),
            fuselage("mp_fuselage_10_long_kerosene_vap", FuelType.KEROSENE, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 30F, Rarity.EPIC, "Minty Contrail", "VT-6/24", "Upper rivet!"),
            fuselage("mp_fuselage_10_long_solid", FuelType.SOLID, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 35F, null, null, null, null),
            fuselage("mp_fuselage_10_long_solid_flames", FuelType.SOLID, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 35F, Rarity.UNCOMMON, "Sick Flames", null, null),
            fuselage("mp_fuselage_10_long_solid_insulation", FuelType.SOLID, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 40F, Rarity.COMMON, "Orange Insulation", null, null),
            fuselage("mp_fuselage_10_long_solid_sleek", FuelType.SOLID, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 45F, Rarity.RARE, "IF-R&D", null, null),
            fuselage("mp_fuselage_10_long_solid_soviet_glory", FuelType.SOLID, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 45F, Rarity.EPIC, "Soviet Glory", "Hoboy", "Fully Automated Luxury Gay Space Communism!"),
            fuselage("mp_fuselage_10_long_solid_bullet", FuelType.SOLID, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 35F, Rarity.COMMON, "Bullet Bill", "Sam", null),
            fuselage("mp_fuselage_10_long_solid_silvermoonlight", FuelType.SOLID, 5000F, PartSize.SIZE_10, PartSize.SIZE_10, 35F, Rarity.UNCOMMON, "Silver Moonlight", "The Master", null),
            fuselage("mp_fuselage_10_15_kerosene", FuelType.KEROSENE, 10000F, PartSize.SIZE_10, PartSize.SIZE_15, 40F, null, null, null, null),
            fuselage("mp_fuselage_10_15_solid", FuelType.SOLID, 10000F, PartSize.SIZE_10, PartSize.SIZE_15, 40F, null, null, null, null),
            fuselage("mp_fuselage_10_15_hydrogen", FuelType.HYDROGEN, 10000F, PartSize.SIZE_10, PartSize.SIZE_15, 40F, null, null, null, null),
            fuselage("mp_fuselage_10_15_balefire", FuelType.BALEFIRE, 10000F, PartSize.SIZE_10, PartSize.SIZE_15, 40F, null, null, null, null),
            fuselage("mp_fuselage_15_kerosene", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, null, null, "Hoboy", null),
            fuselage("mp_fuselage_15_kerosene_camo", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, Rarity.COMMON, "Camo", null, null),
            fuselage("mp_fuselage_15_kerosene_desert", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, Rarity.COMMON, "Desert Camo", null, null),
            fuselage("mp_fuselage_15_kerosene_sky", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, Rarity.COMMON, "Sky Camo", null, null),
            fuselage("mp_fuselage_15_kerosene_insulation", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 55F, Rarity.COMMON, "Orange Insulation", null, "Rest in spaghetti Columbia :("),
            fuselage("mp_fuselage_15_kerosene_metal", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, Rarity.UNCOMMON, "Bolted Metal", "Hoboy", "Metal frame with metal plating reinforced with bolted metal sheets and metal."),
            fuselage("mp_fuselage_15_kerosene_decorated", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, Rarity.UNCOMMON, "Decorated", "Hoboy", null),
            fuselage("mp_fuselage_15_kerosene_steampunk", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, Rarity.RARE, "Steampunk", "Hoboy", null),
            fuselage("mp_fuselage_15_kerosene_polite", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, Rarity.LEGENDARY, "Polite", "Hoboy", null),
            fuselage("mp_fuselage_15_kerosene_blackjack", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 100F, Rarity.LEGENDARY, "Queen Whiskey", null, null),
            fuselage("mp_fuselage_15_kerosene_lambda", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 75F, Rarity.RARE, "Lambda Complex", "VT-6/24", "MAGNIFICENT MICROWAVE CASSEROLE"),
            fuselage("mp_fuselage_15_kerosene_minuteman", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, Rarity.UNCOMMON, "MX 1702", "Spexta", null),
            fuselage("mp_fuselage_15_kerosene_pip", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, Rarity.EPIC, "LittlePip", "The Doctor", "31!"),
            fuselage("mp_fuselage_15_kerosene_taint", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, Rarity.UNCOMMON, "Tainted", "Sam", "DUN-DUN!"),
            fuselage("mp_fuselage_15_kerosene_yuck", FuelType.KEROSENE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, Rarity.EPIC, "Flesh", "Hoboy", "Note: Never clean DNA vials with your own spit."),
            fuselage("mp_fuselage_15_solid", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, null, null, null, null),
            fuselage("mp_fuselage_15_solid_insulation", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 65F, Rarity.COMMON, "Orange Insulation", null, null),
            fuselage("mp_fuselage_15_solid_desh", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 80F, Rarity.RARE, "Desh Plating", "Hoboy", null),
            fuselage("mp_fuselage_15_solid_soviet_glory", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 70F, Rarity.RARE, "Soviet Glory", "Hoboy", null),
            fuselage("mp_fuselage_15_solid_soviet_stank", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 15F, Rarity.EPIC, "Soviet Stank", "Hoboy", "Aged like a fine wine! Well, almost."),
            fuselage("mp_fuselage_15_solid_faust", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 250F, Rarity.LEGENDARY, "Mighty Lauren", "Dr.Nostalgia", "Welcome to Subway, may I take your order?"),
            fuselage("mp_fuselage_15_solid_silvermoonlight", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, Rarity.UNCOMMON, "Silver Moonlight", "The Master", null),
            fuselage("mp_fuselage_15_solid_snowy", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, Rarity.UNCOMMON, "Chilly Day", "Dr.Nostalgia", null),
            fuselage("mp_fuselage_15_solid_panorama", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, Rarity.RARE, "Panorama", "Hoboy", null),
            fuselage("mp_fuselage_15_solid_roses", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, Rarity.UNCOMMON, "Bed of roses", "Hoboy", null),
            fuselage("mp_fuselage_15_solid_mimi", FuelType.SOLID, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 60F, Rarity.RARE, "Mimi-chan", null, null),
            fuselage("mp_fuselage_15_hydrogen", FuelType.HYDROGEN, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, null, null, null, null),
            fuselage("mp_fuselage_15_hydrogen_cathedral", FuelType.HYDROGEN, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 50F, Rarity.UNCOMMON, "Unholy Cathedral", "Satan", null),
            fuselage("mp_fuselage_15_balefire", FuelType.BALEFIRE, 15000F, PartSize.SIZE_15, PartSize.SIZE_15, 75F, null, null, null, null),
            fuselage("mp_fuselage_15_20_kerosene", FuelType.KEROSENE, 20000, PartSize.SIZE_15, PartSize.SIZE_20, 70F, null, null, "Hoboy", null),
            fuselage("mp_fuselage_15_20_kerosene_magnusson", FuelType.KEROSENE, 20000, PartSize.SIZE_15, PartSize.SIZE_20, 70F, Rarity.RARE, "White Forest Rocket", "VT-6/24", "And get your cranio-conjugal parasite away from my nose cone!"),
            fuselage("mp_fuselage_15_20_solid", FuelType.SOLID, 20000, PartSize.SIZE_15, PartSize.SIZE_20, 70F, null, null, null, null),
            warhead("mp_warhead_10_he", WarheadType.HE, 15F, 1.5F, PartSize.SIZE_10, 5F, null, null, null, null),
            warhead("mp_warhead_10_incendiary", WarheadType.INC, 15F, 1.5F, PartSize.SIZE_10, 5F, null, null, null, null),
            warhead("mp_warhead_10_buster", WarheadType.BUSTER, 5F, 1.5F, PartSize.SIZE_10, 5F, null, null, null, null),
            warhead("mp_warhead_10_nuclear", WarheadType.NUCLEAR, 35F, 1.5F, PartSize.SIZE_10, 10F, null, "Tater Tot", null, null),
            warhead("mp_warhead_10_nuclear_large", WarheadType.NUCLEAR, 75F, 2.5F, PartSize.SIZE_10, 15F, null, "Chernobyl Boris", null, null),
            warhead("mp_warhead_10_taint", WarheadType.TAINT, 15F, 1.5F, PartSize.SIZE_10, 20F, Rarity.UNCOMMON, null, null, "Eat my taint! Bureaucracy is dead and we killed it!"),
            warhead("mp_warhead_10_cloud", WarheadType.CLOUD, 15F, 1.5F, PartSize.SIZE_10, 20F, Rarity.RARE, null, null, null),
            warhead("mp_warhead_15_he", WarheadType.HE, 50F, 2.5F, PartSize.SIZE_15, 10F, null, null, null, null),
            warhead("mp_warhead_15_incendiary", WarheadType.INC, 35F, 2.5F, PartSize.SIZE_15, 10F, null, null, null, null),
            warhead("mp_warhead_15_nuclear", WarheadType.NUCLEAR, 125F, 5F, PartSize.SIZE_15, 15F, null, "Auntie Bertha", null, null),
            warhead("mp_warhead_15_nuclear_shark", WarheadType.NUCLEAR, 125F, 5F, PartSize.SIZE_15, 15F, Rarity.UNCOMMON, "Discount Bullet Bill", null, "Nose art on a cannon bullet? Who does that?"),
            warhead("mp_warhead_15_nuclear_mimi", WarheadType.NUCLEAR, 125F, 5F, PartSize.SIZE_15, 15F, Rarity.RARE, "FASHIONABLE MISSILE", null, null),
            warhead("mp_warhead_15_boxcar", WarheadType.TX, 250F, 7.5F, PartSize.SIZE_15, 35F, Rarity.LEGENDARY, null, null, "?!?!"),
            warhead("mp_warhead_15_n2", WarheadType.N2, 100F, 5F, PartSize.SIZE_15, 20F, Rarity.RARE, null, null, "[screams geometrically]"),
            warhead("mp_warhead_15_balefire", WarheadType.BALEFIRE, 100F, 7.5F, PartSize.SIZE_15, 15F, Rarity.LEGENDARY, null, "VT-6/24", "Hightower, never forgetti."),
            warhead("mp_warhead_15_turbine", WarheadType.TURBINE, 200F, 5F, PartSize.SIZE_15, 250F, Rarity.SEWS_CLOTHES_AND_SUCKS_HORSE_COCK, null, null, null),
            chip("mp_c_1", 0.1F, 0F, null, null, null, null),
            chip("mp_c_2", 0.05F, 0F, null, null, null, null),
            chip("mp_c_3", 0.01F, 0F, null, null, null, null),
            chip("mp_c_4", 0.005F, 0F, null, null, null, null),
            chip("mp_c_5", 0.0F, 0F, null, null, null, null)
    );

    private static final Map<String, RegistryObject<Item>> BY_ID = new LinkedHashMap<>();
    private static final List<RegistryObject<Item>> ALL = new ArrayList<>();

    private MissileParts() { }

    static void register(DeferredRegister<Item> items) {
        if (!ALL.isEmpty()) return;
        for (PartSpec spec : SPECS) {
            RegistryObject<Item> object = items.register(spec.id(), spec::create);
            BY_ID.put(spec.id(), object);
            ALL.add(object);
        }
    }

    public static Item item(String id) {
        return BY_ID.get(id).get();
    }

    public static RegistryObject<Item> object(String id) {
        return BY_ID.get(id);
    }

    public static List<RegistryObject<Item>> all() {
        return List.copyOf(ALL);
    }

    public static PartSpec spec(String id) {
        for (PartSpec spec : SPECS) if (spec.id().equals(id)) return spec;
        return null;
    }

    private static PartSpec chip(String id, float inaccuracy, float health, Rarity rarity, String title, String author, String witty) {
        return new PartSpec(id, PartType.CHIP, PartSize.ANY, PartSize.ANY, new Object[] {inaccuracy}, health, rarity, title, author, witty);
    }

    private static PartSpec warhead(String id, WarheadType type, float punch, float weight, PartSize size,
            float health, Rarity rarity, String title, String author, String witty) {
        return new PartSpec(id, PartType.WARHEAD, PartSize.NONE, size, new Object[] {type, punch, weight}, health, rarity, title, author, witty);
    }

    private static PartSpec fuselage(String id, FuelType type, float fuel, PartSize top, PartSize bottom,
            float health, Rarity rarity, String title, String author, String witty) {
        return new PartSpec(id, PartType.FUSELAGE, top, bottom, new Object[] {type, fuel}, health, rarity, title, author, witty);
    }

    private static PartSpec fins(String id, float inaccuracy, PartSize size,
            float health, Rarity rarity, String title, String author, String witty) {
        return new PartSpec(id, PartType.FINS, size, size, new Object[] {inaccuracy}, health, rarity, title, author, witty);
    }

    private static PartSpec thruster(String id, FuelType type, float consumption, float lift, PartSize size,
            float health, Rarity rarity, String title, String author, String witty) {
        return new PartSpec(id, PartType.THRUSTER, size, PartSize.NONE, new Object[] {type, consumption, lift}, health, rarity, title, author, witty);
    }

    /** One row of the original table. {@code attributes} is the original untyped stat array. */
    public record PartSpec(String id, PartType type, PartSize top, PartSize bottom, Object[] attributes,
            float health, Rarity rarity, String title, String author, String witty) {
        public ItemCustomMissilePart create() {
            ItemCustomMissilePart part = switch (this.type) {
                case CHIP -> new ItemCustomMissilePart().makeChip((Float) this.attributes[0]);
                case WARHEAD -> new ItemCustomMissilePart().makeWarhead((WarheadType) this.attributes[0],
                        (Float) this.attributes[1], (Float) this.attributes[2], this.bottom);
                case FUSELAGE -> new ItemCustomMissilePart().makeFuselage((FuelType) this.attributes[0],
                        (Float) this.attributes[1], this.top, this.bottom);
                case FINS -> new ItemCustomMissilePart().makeStability((Float) this.attributes[0], this.top);
                case THRUSTER -> new ItemCustomMissilePart().makeThruster((FuelType) this.attributes[0],
                        (Float) this.attributes[1], (Float) this.attributes[2], this.top);
            };
            part.setHealth(this.health);
            if (this.rarity != null) part.setRarity(this.rarity);
            if (this.title != null) part.setTitle(this.title);
            if (this.author != null) part.setAuthor(this.author);
            if (this.witty != null) part.setWittyText(this.witty);
            return part;
        }
    }
}
