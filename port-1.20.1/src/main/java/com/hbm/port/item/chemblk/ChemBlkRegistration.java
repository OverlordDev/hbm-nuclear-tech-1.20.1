package com.hbm.port.item.chemblk;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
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
 * Registration of the plain items that blocked the remaining chemical-plant
 * recipes: {@code powder_cement}, {@code ingot_c4}, {@code chocolate}, the
 * {@code fuel_additive}, {@code bacteria} and {@code chunk_ore} variants the port
 * was missing, and the non-crude {@code oil_tar} subtypes.
 *
 * <p>1.7.10 packed the variants into metadata items ({@code ModItems.fuel_additive},
 * {@code bacteria}, {@code chunk_ore}, {@code oil_tar}); the port flattens them
 * one item per variant (see the per-family enums). Two variants already exist
 * port-side and are not re-registered: crude tar as {@code hbm:oil_tar} (oil
 * slice) and {@code chunk_malachite} / {@code chunk_cryolite} (stones / HbmPort).
 * Everything keeps the original stack size of 64. {@code powder_cement}
 * ({@code ItemLemon(2, 0.5F, false)}) and {@code ingot_c4}
 * ({@code ItemLemon(4, 5F, true)}) keep their exact nutrition/saturation;
 * {@code chocolate} is the {@code ItemPill(0)} of {@link ChocolateItem}.</p>
 *
 * <p>Forge tags for the tar family live in {@code data/forge/tags/items/oil_tar.json}
 * (the four {@code ANY_TAR.any()} subtypes) and {@code oil_tar/<subtype>.json};
 * the other families had no ore-dictionary entries in the original beyond the
 * single-item frames the recipes name directly.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers
 * from {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and
 * also exposes {@link #register(IEventBus)}; the {@code registered} guard makes
 * a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ChemBlkRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    static {
        registerPlain("powder_cement", food(2, 0.5F));
        registerPlain("ingot_c4", food(4, 5.0F));
        ITEM_MAP.put("chocolate", ITEMS.register("chocolate", ChocolateItem::new));
        for (FuelAdditiveType type : FuelAdditiveType.values()) registerPlain(type.id(), null);
        for (BacteriaType type : BacteriaType.values()) registerPlain(type.id(), null);
        for (ChunkType type : ChunkType.values()) {
            if (!type.existing()) registerPlain(type.id(), null);
        }
        for (TarType type : TarType.values()) {
            if (!type.existing()) registerPlain(type.id(), null);
        }
    }

    private ChemBlkRegistration() { }

    private static FoodProperties food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation).build();
    }

    private static void registerPlain(String id, FoodProperties food) {
        ITEM_MAP.put(id, ITEMS.register(id, () -> {
            Item.Properties properties = new Item.Properties();
            if (food != null) properties.food(food);
            return new Item(properties);
        }));
    }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Registers the chemblk items on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(ChemBlkRegistration::addCreativeItems);
    }

    /** The item for a chemblk id, resolving the already-registered crude tar and chunks too. */
    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        if (item != null) return item.get();
        return BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    public static Item item(TarType type) { return item(type.id()); }

    public static Item item(BacteriaType type) { return item(type.id()); }

    public static Item item(ChunkType type) { return item(type.id()); }

    public static Item item(FuelAdditiveType type) { return item(type.id()); }

    /** All seventeen item ids registered by this slice, in registration order. */
    public static List<String> ids() { return List.copyOf(ITEM_MAP.keySet()); }

    /** Everything this slice contributes to the creative screen; the game tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            for (Item item : creativeItems()) {
                if (item != ITEM_MAP.get("chocolate").get()) event.accept(item);
            }
        }
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) event.accept(ITEM_MAP.get("chocolate").get());
    }
}
