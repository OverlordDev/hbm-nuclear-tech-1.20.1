package com.hbm.port.material.missing;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Material and component items from 1.7.10 {@code ModItems} that were still missing from the port.
 *
 * <p>Every entry is a plain {@code new Item()} with {@code MainRegistry.partsTab} (or
 * {@code controlTab} for the blank foundry mold, the selenium piston and the thermoelectric element)
 * in the original, stacks to 64, and has no metadata, fuel value, container or right-click
 * behaviour. The registry id is also the original texture name, so each item uses
 * {@code hbm:item/<id>} from {@code assets/hbm/textures/item/<id>.png} and the English name from
 * {@code item.<id>.name} in the original {@code en_US.lang}.</p>
 *
 * <p>Items sit in the ingredients tab, the port's closest equivalent of the original parts tab;
 * the three control-tab components use it as well because the port has no control tab. No item
 * tags or recipes are added here: none of these materials has an equivalent tag in the port, and
 * the only original smelting links that fit the port's furnace recipes are added as JSON under
 * {@code data/hbm/recipes}.</p>
 *
 * <p>HbmPort does not call this class. The nested {@code AutoRegistration} subscribes to
 * {@code FMLConstructModEvent}, so the slice registers itself exactly like a constructor call
 * would. When HbmPort is merged, add
 * {@code com.hbm.port.material.missing.MissingItemsRegistration.register(modBus);} to the
 * {@code HbmPort} constructor next to the other {@code register(modBus)} calls; the {@code registered}
 * guard makes the extra call a no-op and the automatic path stays in place.</p>
 */
public final class MissingItemsRegistration {
    public static final String[] ITEM_NAMES = {
            // billet (18)
            "billet_actinium", "billet_americium_fuel", "billet_au198", "billet_hes", "billet_les",
            "billet_neptunium_fuel", "billet_pb209", "billet_po210be", "billet_pu238be", "billet_ra226be",
            "billet_schrabidium_fuel", "billet_silicon", "billet_solinium", "billet_uzh", "billet_yharonite",
            "billet_zfb_am_mix", "billet_zfb_bismuth", "billet_zfb_pu241",
            // blade (2)
            "blade_titanium", "blade_tungsten",
            // coil (1)
            "coil_magnetized_tungsten",
            // crystal (26)
            "crystal_aluminium", "crystal_beryllium", "crystal_cinnebar", "crystal_coal", "crystal_cobalt",
            "crystal_copper", "crystal_diamond", "crystal_fluorite", "crystal_gold", "crystal_iron",
            "crystal_lapis", "crystal_lead", "crystal_lithium", "crystal_niter", "crystal_osmiridium",
            "crystal_phosphorus", "crystal_plutonium", "crystal_rare", "crystal_redstone", "crystal_starmetal",
            "crystal_sulfur", "crystal_thorium", "crystal_titanium", "crystal_trixite", "crystal_tungsten",
            "crystal_uranium",
            // dust (1)
            "dust_tiny",
            // fragment (8)
            "fragment_actinium", "fragment_boron", "fragment_cerium", "fragment_cobalt", "fragment_lanthanium",
            "fragment_meteorite", "fragment_neodymium", "fragment_niobium",
            // flywheel (1)
            "flywheel_beryllium",
            // ingot (22)
            "ingot_americium_fuel", "ingot_arsenic_bronze", "ingot_au198", "ingot_boron", "ingot_bscco",
            "ingot_cadmium", "ingot_calcium", "ingot_cdalloy", "ingot_cft", "ingot_graphite", "ingot_gunmetal",
            "ingot_hes", "ingot_les", "ingot_magnetized_tungsten", "ingot_mud", "ingot_neptunium_fuel",
            "ingot_pb209", "ingot_phosphorus", "ingot_schrabidium_fuel", "ingot_silicon", "ingot_solinium",
            "ingot_tungsten_carbide",
            // mold (1)
            "mold_base",
            // motor (2)
            "motor_bismuth", "motor_desh",
            // neutron (1)
            "neutron_reflector",
            // nugget (12)
            "nugget_actinium", "nugget_americium_fuel", "nugget_arsenic", "nugget_au198", "nugget_hes",
            "nugget_les", "nugget_mercury_tiny", "nugget_neptunium_fuel", "nugget_pb209",
            "nugget_schrabidium_fuel", "nugget_silicon", "nugget_solinium",
            // pipes (1)
            "pipes_steel",
            // piston (1)
            "piston_selenium",
            // plate (8)
            "plate_combine_steel", "plate_dalekanium", "plate_desh", "plate_dineutronium", "plate_dura_steel",
            "plate_gunmetal", "plate_kevlar", "plate_mixed",
            // powder (50)
            "powder_actinium_tiny", "powder_at209", "powder_au198", "powder_balefire", "powder_borax",
            "powder_boron_tiny", "powder_cadmium", "powder_calcium", "powder_cerium_tiny",
            "powder_chlorocalcite", "powder_chlorophyte", "powder_co60", "powder_combine_steel", "powder_cs137",
            "powder_cs137_tiny", "powder_desh", "powder_desh_mix", "powder_desh_ready", "powder_diamond",
            "powder_emerald", "powder_i131", "powder_i131_tiny", "powder_impure_osmiridium", "powder_iron",
            "powder_lanthanium_tiny", "powder_lapis", "powder_limestone", "powder_lithium",
            "powder_lithium_tiny", "powder_magic", "powder_magnetized_tungsten", "powder_meteorite",
            "powder_meteorite_tiny", "powder_molysite", "powder_neodymium_tiny", "powder_niobium_tiny",
            "powder_nitan_mix", "powder_paleogenite", "powder_paleogenite_tiny", "powder_quartz",
            "powder_semtex_mix", "powder_sodium", "powder_spark_mix", "powder_sr90", "powder_sr90_tiny",
            "powder_steel_tiny", "powder_tcalloy", "powder_tektite", "powder_xe135", "powder_xe135_tiny",
            // sphere (1)
            "sphere_steel",
            // tank (3)
            "fuel_tank_small", "fuel_tank_medium", "fuel_tank_large",
            // thermo (1)
            "thermo_element",
            // turbine (1)
            "turbine_tungsten",
    };
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    static {
        for (String name : ITEM_NAMES) ITEM_MAP.put(name, ITEMS.register(name, () -> new Item(new Item.Properties())));
    }

    private MissingItemsRegistration() { }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    /** Everything this slice contributes to the creative screen. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    /** Registers the slice on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(MissingItemsRegistration::addCreativeItems);
    }

    public static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);
    }

    /** Attaches the deferred register and the creative listener before the registry events fire. */
    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class AutoRegistration {
        private AutoRegistration() { }

        @SubscribeEvent
        public static void construct(FMLConstructModEvent event) {
            register(FMLJavaModLoadingContext.get().getModEventBus());
        }
    }
}
