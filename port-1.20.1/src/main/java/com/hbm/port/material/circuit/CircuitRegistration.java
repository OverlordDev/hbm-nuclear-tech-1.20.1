package com.hbm.port.material.circuit;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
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
 * The circuit components of 1.7.10's {@code ItemCircuit}: 21 {@code EnumCircuitType} values registered as one
 * plain item each, because the port does not keep 1.7.10 metadata items.
 *
 * <p>Original order is preserved for registration and {@link #CREATIVE_ORDER} repeats
 * {@code ItemCircuit#getSubItems}, which listed the same 21 subtypes in a different order. The items have no
 * special behaviour and no tooltip (the original {@code addInformation} body is commented out), so they are
 * plain {@link Item}s with the default stack size of 64 and live in the ingredients tab like the parts chain.</p>
 *
 * <p>HbmPort does not call this class yet; the mod-bus subscriber at the bottom calls
 * {@link #register(IEventBus)} on {@code FMLConstructModEvent}, which is before {@code RegisterEvent}.
 * Registering twice is harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CircuitRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<CircuitType, RegistryObject<Item>> ITEM_MAP = new EnumMap<>(CircuitType.class);

    /** {@code ItemCircuit#getSubItems} order. */
    private static final CircuitType[] CREATIVE_ORDER = {
            CircuitType.VACUUM_TUBE, CircuitType.NUMITRON, CircuitType.CAPACITOR, CircuitType.CAPACITOR_TANTALIUM,
            CircuitType.ATOMIC_CLOCK, CircuitType.PCB, CircuitType.SILICON, CircuitType.CHIP, CircuitType.CHIP_BISMOID,
            CircuitType.CHIP_QUANTUM, CircuitType.ANALOG, CircuitType.BASIC, CircuitType.ADVANCED,
            CircuitType.CAPACITOR_BOARD, CircuitType.BISMOID, CircuitType.QUANTUM, CircuitType.CRYSTAL,
            CircuitType.CONTROLLER_CHASSIS, CircuitType.CONTROLLER, CircuitType.CONTROLLER_ADVANCED,
            CircuitType.CONTROLLER_QUANTUM
    };

    private static boolean registered;

    static {
        for (CircuitType type : CircuitType.values()) {
            ITEM_MAP.put(type, ITEMS.register(type.itemName(), () -> new Item(new Item.Properties())));
        }
    }

    private CircuitRegistration() { }

    /** Registers every circuit item on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(CircuitRegistration::addCreativeItems);
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static Item item(CircuitType type) {
        RegistryObject<Item> item = ITEM_MAP.get(type);
        return item == null ? null : item.get();
    }

    public static Item item(String id) {
        for (CircuitType type : CircuitType.values()) {
            if (type.id().equals(id)) return item(type);
        }
        return null;
    }

    /** Texture seen by the item model, e.g. {@code hbm:item/circuit.vacuum_tube}. */
    public static ResourceLocation texture(CircuitType type) {
        return new ResourceLocation(HbmPort.MOD_ID, "item/" + type.sprite());
    }

    /** {@code ItemCircuit#getSubItems} order, used by the creative tab and its game test. */
    public static CircuitType[] creativeOrder() {
        return CREATIVE_ORDER.clone();
    }

    /** Everything this slice contributes to the creative screen. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (CircuitType type : CREATIVE_ORDER) items.add(item(type));
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);
    }
}
