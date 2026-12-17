package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.rbmk.RbmkFuelRodItem.EnumBurnFunc;
import com.hbm.port.machine.rbmk.RbmkFuelRodItem.EnumDepleteFunc;
import com.hbm.port.machine.rbmk.IRbmkFluxReceiver.NType;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The RBMK fuel-rod item table from {@code ModItems}, with the original values copied one to
 * one. The pellet items are not ported because stage 1 has no RBMK crafting recipes; the rods
 * carry the original full names, yield, reactivity, burner/depletion function, heat, melting
 * point, diffusion, xenon and neutron types directly.
 */
public final class RbmkItems {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    public static final Map<String, RegistryObject<RbmkFuelRodItem>> RODS = new LinkedHashMap<>();

    private static final int TINT_URANIUM = 0x868D82;
    private static final int TINT_NEPTUNIUM = 0x757E73;
    private static final int TINT_PLUTONIUM = 0x656E6B;
    private static final int TINT_AMERICIUM = 0xA88A8F;
    private static final int TINT_THORIUM = 0x665448;
    private static final int TINT_ZIRCONIUM = 0xAAA36A;
    private static final int TINT_SCHRABIDIUM = 0x2D9A94;
    private static final int TINT_POLONIUM = 0x563A26;
    private static final int TINT_RADIUM = 0xB3B6AD;
    private static final int TINT_AUSTRALIUM = 0xFFEE00;
    private static final int TINT_FLASHGOLD = 0xDC9613;
    private static final int TINT_FLASHLEAD = 0x7B7B87;
    private static final int TINT_BALEFIRE = 0xB2FF1B;
    private static final int TINT_DRX = 0xD77276;

    /** {@code rbmk_lid} and {@code rbmk_lid_glass} ({@code ItemRBMKLid}): cover panels that stop a column leaking radiation. */
    public static final RegistryObject<Item> RBMK_LID = ITEMS.register("rbmk_lid",
            () -> new RbmkLidItem(RbmkColumnEntity.LID_STANDARD, new Item.Properties()));
    public static final RegistryObject<Item> RBMK_LID_GLASS = ITEMS.register("rbmk_lid_glass",
            () -> new RbmkLidItem(RbmkColumnEntity.LID_GLASS, new Item.Properties()));

    public static final RegistryObject<Item> RBMK_FUEL_EMPTY =
            ITEMS.register("rbmk_fuel_empty", () -> new Item(new Item.Properties()));

    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_UEU = fuel("rbmk_fuel_ueu", "Unenriched Uranium",
            100_000_000D, 15D, 0D, EnumBurnFunc.LOG_TEN, EnumDepleteFunc.RAISING_SLOPE, 0.65D, 2865D, TINT_URANIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_MEU = fuel("rbmk_fuel_meu", "Medium Enriched Uranium-235",
            100_000_000D, 20D, 0D, EnumBurnFunc.LOG_TEN, EnumDepleteFunc.RAISING_SLOPE, 0.65D, 2865D, TINT_URANIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_HEU233 = fuel("rbmk_fuel_heu233", "Highly Enriched Uranium-233",
            100_000_000D, 27.5D, 0D, EnumBurnFunc.LINEAR, EnumDepleteFunc.GENTLE_SLOPE, 1.25D, 2865D, TINT_URANIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_HEU235 = fuel("rbmk_fuel_heu235", "Highly Enriched Uranium-235",
            100_000_000D, 50D, 0D, EnumBurnFunc.SQUARE_ROOT, EnumDepleteFunc.GENTLE_SLOPE, 1D, 2865D, TINT_URANIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_UZH = rod("rbmk_fuel_uzh", () -> fuelItem("Uranium Zirconium Hydride",
            50_000_000D, 30D, 0D, EnumBurnFunc.LOG_TEN, EnumDepleteFunc.GENTLE_SLOPE, 0.75D, 1845D, 0x7077AF)
            .setHeatCoeff(1_000D, 500D).setDiffusion(0.1D));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_THMEU = fuel("rbmk_fuel_thmeu", "Thorium with MEU Driver Fuel",
            100_000_000D, 20D, 0D, EnumBurnFunc.PLATEU, EnumDepleteFunc.BOOSTED_SLOPE, 0.65D, 3350D, TINT_THORIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_LEP = fuel("rbmk_fuel_lep", "Low Enriched Plutonium-239",
            100_000_000D, 35D, 0D, EnumBurnFunc.LOG_TEN, EnumDepleteFunc.RAISING_SLOPE, 0.75D, 2744D, TINT_PLUTONIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_MEP = fuel("rbmk_fuel_mep", "Medium Enriched Plutonium-239",
            100_000_000D, 35D, 0D, EnumBurnFunc.SQUARE_ROOT, EnumDepleteFunc.GENTLE_SLOPE, 1D, 2744D, TINT_PLUTONIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_HEP = fuel("rbmk_fuel_hep", "Highly Enriched Plutonium-239",
            100_000_000D, 30D, 0D, EnumBurnFunc.LINEAR, EnumDepleteFunc.GENTLE_SLOPE, 1.25D, 2744D, TINT_PLUTONIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_HEP241 = fuel("rbmk_fuel_hep241", "Highly Enriched Plutonium-241",
            100_000_000D, 40D, 0D, EnumBurnFunc.LINEAR, EnumDepleteFunc.GENTLE_SLOPE, 1.75D, 2744D, TINT_PLUTONIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_LEA = fuel("rbmk_fuel_lea", "Low Enriched Americium-242",
            100_000_000D, 60D, 10D, EnumBurnFunc.SQUARE_ROOT, EnumDepleteFunc.RAISING_SLOPE, 1.5D, 2386D, TINT_AMERICIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_MEA = fuel("rbmk_fuel_mea", "Medium Enriched Americium-242",
            100_000_000D, 35D, 20D, EnumBurnFunc.ARCH, EnumDepleteFunc.GENTLE_SLOPE, 1.75D, 2386D, TINT_AMERICIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_HEA241 = rod("rbmk_fuel_hea241", () -> fuelItem("Highly Enriched Americium-241",
            100_000_000D, 65D, 15D, EnumBurnFunc.SQUARE_ROOT, EnumDepleteFunc.GENTLE_SLOPE, 1.85D, 2386D, TINT_AMERICIUM)
            .setNeutronTypes(NType.FAST, NType.FAST));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_HEA242 = fuel("rbmk_fuel_hea242", "Highly Enriched Americium-242",
            100_000_000D, 45D, 0D, EnumBurnFunc.LINEAR, EnumDepleteFunc.GENTLE_SLOPE, 2D, 2386D, TINT_AMERICIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_MEN = rod("rbmk_fuel_men", () -> fuelItem("Medium Enriched Neptunium-237",
            100_000_000D, 30D, 0D, EnumBurnFunc.SQUARE_ROOT, EnumDepleteFunc.RAISING_SLOPE, 0.75D, 2800D, TINT_NEPTUNIUM)
            .setNeutronTypes(NType.ANY, NType.FAST));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_HEN = rod("rbmk_fuel_hen", () -> fuelItem("Highly Enriched Neptunium-237",
            100_000_000D, 40D, 0D, EnumBurnFunc.SQUARE_ROOT, EnumDepleteFunc.GENTLE_SLOPE, 1D, 2800D, TINT_NEPTUNIUM)
            .setNeutronTypes(NType.FAST, NType.FAST));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_MOX = fuel("rbmk_fuel_mox", "Mixed MEU & LEP Oxide",
            100_000_000D, 40D, 0D, EnumBurnFunc.LOG_TEN, EnumDepleteFunc.RAISING_SLOPE, 1D, 2815D, TINT_URANIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_LES = rod("rbmk_fuel_les", () -> fuelItem("Low Enriched Schrabidium-326",
            100_000_000D, 50D, 0D, EnumBurnFunc.SQUARE_ROOT, EnumDepleteFunc.GENTLE_SLOPE, 1.25D, 2500D, TINT_SCHRABIDIUM)
            .setNeutronTypes(NType.SLOW, NType.SLOW));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_MES = fuel("rbmk_fuel_mes", "Medium Enriched Schrabidium-326",
            100_000_000D, 75D, 0D, EnumBurnFunc.ARCH, EnumDepleteFunc.GENTLE_SLOPE, 1.5D, 2750D, TINT_SCHRABIDIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_HES = fuel("rbmk_fuel_hes", "Highly Enriched Schrabidium-326",
            100_000_000D, 90D, 0D, EnumBurnFunc.LINEAR, EnumDepleteFunc.LINEAR, 1.75D, 3000D, TINT_SCHRABIDIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_LEAUS = rod("rbmk_fuel_leaus", () -> fuelItem("Low Enriched Australium (Tasmanite)",
            100_000_000D, 30D, 0D, EnumBurnFunc.SIGMOID, EnumDepleteFunc.LINEAR, 1.5D, 7029D, TINT_AUSTRALIUM)
            .setXenon(0.05D, 50D));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_HEAUS = rod("rbmk_fuel_heaus", () -> fuelItem("Highly Enriched Australium (Ayerite)",
            100_000_000D, 35D, 0D, EnumBurnFunc.LINEAR, EnumDepleteFunc.GENTLE_SLOPE, 1.5D, 5211D, TINT_AUSTRALIUM)
            .setXenon(0.05D, 50D));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_PO210BE = rod("rbmk_fuel_po210be", () -> fuelItem("Polonium-210 & Beryllium Neutron Source",
            25_000_000D, 0D, 50D, EnumBurnFunc.PASSIVE, EnumDepleteFunc.LINEAR, 0.1D, 1287D, TINT_POLONIUM)
            .setXenon(0D, 50D).setDiffusion(0.05D).setNeutronTypes(NType.SLOW, NType.SLOW));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_RA226BE = rod("rbmk_fuel_ra226be", () -> fuelItem("Radium-226 & Beryllium Neutron Source",
            100_000_000D, 0D, 20D, EnumBurnFunc.PASSIVE, EnumDepleteFunc.LINEAR, 0.035D, 700D, TINT_RADIUM)
            .setXenon(0D, 50D).setDiffusion(0.5D).setNeutronTypes(NType.SLOW, NType.SLOW));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_PU238BE = rod("rbmk_fuel_pu238be", () -> fuelItem("Plutonium-238 & Beryllium Neutron Source",
            50_000_000D, 40D, 40D, EnumBurnFunc.SQUARE_ROOT, EnumDepleteFunc.GENTLE_SLOPE, 0.1D, 1287D, TINT_PLUTONIUM)
            .setDiffusion(0.05D).setNeutronTypes(NType.SLOW, NType.SLOW));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_BALEFIRE_GOLD = rod("rbmk_fuel_balefire_gold", () -> fuelItem("Antihydrogen in a Magnetized Gold-198 Lattice",
            100_000_000D, 50D, 10D, EnumBurnFunc.ARCH, EnumDepleteFunc.LINEAR, 1D, 2000D, TINT_FLASHGOLD)
            .setXenon(0D, 50D));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_FLASHLEAD = rod("rbmk_fuel_flashlead", () -> fuelItem("Antihydrogen confined by a Magnetized Gold-198 and Lead-209 Lattice",
            250_000_000D, 40D, 50D, EnumBurnFunc.ARCH, EnumDepleteFunc.LINEAR, 1D, 2050D, TINT_FLASHLEAD)
            .setXenon(0D, 50D));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_BALEFIRE = rod("rbmk_fuel_balefire", () -> fuelItem("Draconic Flames",
            100_000_000D, 100D, 35D, EnumBurnFunc.LINEAR, EnumDepleteFunc.GENTLE_SLOPE, 3D, 3652D, TINT_BALEFIRE)
            .setXenon(0D, 50D));
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_ZFB_BISMUTH = fuel("rbmk_fuel_zfb_bismuth", "Zirconium Fast Breeder - LEU/HEP-241#Bi",
            50_000_000D, 20D, 0D, EnumBurnFunc.SQUARE_ROOT, EnumDepleteFunc.GENTLE_SLOPE, 1.75D, 2744D, TINT_ZIRCONIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_ZFB_PU241 = fuel("rbmk_fuel_zfb_pu241", "Zirconium Fast Breeder - HEU-235/HEP-240#Pu-241",
            50_000_000D, 20D, 0D, EnumBurnFunc.SQUARE_ROOT, EnumDepleteFunc.GENTLE_SLOPE, 1D, 2865D, TINT_ZIRCONIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_ZFB_AM_MIX = fuel("rbmk_fuel_zfb_am_mix", "Zirconium Fast Breeder - HEP-241#MEA",
            50_000_000D, 20D, 0D, EnumBurnFunc.LINEAR, EnumDepleteFunc.GENTLE_SLOPE, 1.75D, 2744D, TINT_ZIRCONIUM);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_DRX = fuel("rbmk_fuel_drx", "\u00a7kcan't you hear, can't you hear the thunder?",
            10_000_000D, 1000D, 10D, EnumBurnFunc.QUADRATIC, EnumDepleteFunc.GENTLE_SLOPE, 0.1D, 100_000D, TINT_DRX);
    public static final RegistryObject<RbmkFuelRodItem> RBMK_FUEL_TEST = fuel("rbmk_fuel_test", "THE VOICES",
            1_000_000D, 100D, 0D, EnumBurnFunc.EXPERIMENTAL, EnumDepleteFunc.GENTLE_SLOPE, 1D, 100_000D, 0x304825);

    private RbmkItems() { }

    private static RegistryObject<RbmkFuelRodItem> fuel(String id, String name, double yield, double reactivity, double selfRate,
            EnumBurnFunc function, EnumDepleteFunc depletion, double heat, double meltingPoint, int tint) {
        return rod(id, () -> fuelItem(name, yield, reactivity, selfRate, function, depletion, heat, meltingPoint, tint));
    }

    private static RbmkFuelRodItem fuelItem(String name, double yield, double reactivity, double selfRate,
            EnumBurnFunc function, EnumDepleteFunc depletion, double heat, double meltingPoint, int tint) {
        return new RbmkFuelRodItem(new Item.Properties().stacksTo(1), name)
                .setYield(yield).setStats(reactivity, selfRate).setFunction(function)
                .setDepletionFunction(depletion).setHeat(heat).setMeltingPoint(meltingPoint).setTint(tint);
    }

    private static RegistryObject<RbmkFuelRodItem> rod(String id, java.util.function.Supplier<RbmkFuelRodItem> item) {
        RegistryObject<RbmkFuelRodItem> object = ITEMS.register(id, item);
        RODS.put(id, object);
        return object;
    }

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(RbmkItems::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.INGREDIENTS) return;
        event.accept(RBMK_LID);
        event.accept(RBMK_LID_GLASS);
        event.accept(RBMK_FUEL_EMPTY);
        for (RegistryObject<RbmkFuelRodItem> rod : RODS.values()) event.accept(rod);
    }
}
