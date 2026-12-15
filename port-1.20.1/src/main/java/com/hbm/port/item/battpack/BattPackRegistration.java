package com.hbm.port.item.battpack;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * Registration of the {@code ItemBatteryPack} family (original metadata item
 * {@code ModItems.battery_pack}, twelve variants).
 *
 * <p>Port flattening: metadata 0 ({@code BATTERY_REDSTONE}) is the unsuffixed
 * {@code battery_pack}; every other variant is {@code battery_pack_<original enum name lower
 * case>}, e.g. {@code battery_pack_battery_lead} and {@code battery_pack_capacitor_gold}.
 * No port item with any of these twelve ids existed before this slice (the block items
 * {@code capacitor_copper} etc. are the separate {@code MachineCapacitor} blocks), so nothing
 * is reused. See {@code merge/batt1/NOTES.md} for the full meta-to-id table.</p>
 *
 * <p>The items implement the port {@link com.hbm.port.api.energy.IBatteryItem}, so every
 * machine slot that accepts battery items ({@code Library.chargeTEFromItems} in the original,
 * e.g. the battery blocks, the battery socket and the hydrotreater battery slot) uses them
 * directly. Creative entries mirror the original {@code getSubItems}: an empty and a full
 * stack per variant, in enum order.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} and also exposes {@link #register(IEventBus)}; the guard makes
 * a later explicit merge call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BattPackRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    public static final RegistryObject<Item> BATTERY_PACK = pack(ItemBatteryPack.Variant.BATTERY_REDSTONE);
    public static final RegistryObject<Item> BATTERY_PACK_BATTERY_LEAD = pack(ItemBatteryPack.Variant.BATTERY_LEAD);
    public static final RegistryObject<Item> BATTERY_PACK_BATTERY_LITHIUM = pack(ItemBatteryPack.Variant.BATTERY_LITHIUM);
    public static final RegistryObject<Item> BATTERY_PACK_BATTERY_SODIUM = pack(ItemBatteryPack.Variant.BATTERY_SODIUM);
    public static final RegistryObject<Item> BATTERY_PACK_BATTERY_SCHRABIDIUM = pack(ItemBatteryPack.Variant.BATTERY_SCHRABIDIUM);
    public static final RegistryObject<Item> BATTERY_PACK_BATTERY_QUANTUM = pack(ItemBatteryPack.Variant.BATTERY_QUANTUM);
    public static final RegistryObject<Item> BATTERY_PACK_CAPACITOR_COPPER = pack(ItemBatteryPack.Variant.CAPACITOR_COPPER);
    public static final RegistryObject<Item> BATTERY_PACK_CAPACITOR_GOLD = pack(ItemBatteryPack.Variant.CAPACITOR_GOLD);
    public static final RegistryObject<Item> BATTERY_PACK_CAPACITOR_NIOBIUM = pack(ItemBatteryPack.Variant.CAPACITOR_NIOBIUM);
    public static final RegistryObject<Item> BATTERY_PACK_CAPACITOR_TANTALUM = pack(ItemBatteryPack.Variant.CAPACITOR_TANTALUM);
    public static final RegistryObject<Item> BATTERY_PACK_CAPACITOR_BISMUTH = pack(ItemBatteryPack.Variant.CAPACITOR_BISMUTH);
    public static final RegistryObject<Item> BATTERY_PACK_CAPACITOR_SPARK = pack(ItemBatteryPack.Variant.CAPACITOR_SPARK);

    private static boolean registered;

    private BattPackRegistration() { }

    private static RegistryObject<Item> pack(ItemBatteryPack.Variant variant) {
        return ITEMS.register(variant.id, () -> new ItemBatteryPack(variant, new Item.Properties().stacksTo(1)));
    }

    /** Self-registration for this worktree; covered by the guard if the merge also calls {@link #register(IEventBus)}. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Explicit entry point in the port {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(BattPackRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.TOOLS_AND_UTILITIES) return;
        // Original getSubItems: makeEmptyBattery then makeFullBattery per variant, in enum order.
        for (RegistryObject<Item> item : packs()) {
            event.accept(ItemBatteryPack.makeEmptyBattery(new ItemStack(item.get())));
            event.accept(ItemBatteryPack.makeFullBattery(new ItemStack(item.get())));
        }
    }

    /** The twelve pack items in original metadata (enum) order. */
    public static List<RegistryObject<Item>> packs() {
        return List.of(BATTERY_PACK, BATTERY_PACK_BATTERY_LEAD, BATTERY_PACK_BATTERY_LITHIUM,
                BATTERY_PACK_BATTERY_SODIUM, BATTERY_PACK_BATTERY_SCHRABIDIUM, BATTERY_PACK_BATTERY_QUANTUM,
                BATTERY_PACK_CAPACITOR_COPPER, BATTERY_PACK_CAPACITOR_GOLD, BATTERY_PACK_CAPACITOR_NIOBIUM,
                BATTERY_PACK_CAPACITOR_TANTALUM, BATTERY_PACK_CAPACITOR_BISMUTH, BATTERY_PACK_CAPACITOR_SPARK);
    }

    /** The registered item for a variant, in original metadata order. */
    public static Item item(ItemBatteryPack.Variant variant) {
        return packs().get(variant.ordinal()).get();
    }

    /** Empty/full creative-style stacks are built by {@link ItemBatteryPack#makeEmptyBattery} / {@code makeFullBattery}. */
    public static List<ItemStack> creativeStacks() {
        List<ItemStack> stacks = new ArrayList<>();
        for (RegistryObject<Item> item : packs()) {
            stacks.add(ItemBatteryPack.makeEmptyBattery(new ItemStack(item.get())));
            stacks.add(ItemBatteryPack.makeFullBattery(new ItemStack(item.get())));
        }
        return stacks;
    }

    public static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }
}
