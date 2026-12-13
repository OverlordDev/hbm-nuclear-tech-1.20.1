package com.hbm.port.item.bobmazon;

import com.hbm.port.HbmPort;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the Bobmazon catalog and its delivery crate.
 *
 * <p>Ids are the original {@code ModItems.bobmazon} / {@code ModItems.bobmazon_hidden} and the
 * original entity name {@code entity_bobmazon_delivery} from {@code EntityMappings}. Both catalog
 * items are stack size 1 and use the original 16 x 16 textures. The hidden catalog keeps the
 * original empty creative tab, so only the normal catalog is added to the port's closest tab,
 * {@link CreativeModeTabs#TOOLS_AND_UTILITIES} (the original used the consumables tab).</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited. {@code ToolRegistration}
 * already receives the mod bus from {@code HbmPort} and calls {@link #register(IEventBus)}; the
 * guard makes a second call harmless. The original {@code ItemCatalog} lives in
 * {@code com.hbm.items.tool}, which is why the tool slice carries the merge point.</p>
 */
public final class BobmazonRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModItems.bobmazon}: the public catalog, original texture {@code bobmazon}. */
    public static final RegistryObject<Item> CATALOG = ITEMS.register("bobmazon",
            () -> new CatalogItem(BobmazonOffers.CatalogKind.STANDARD, new Item.Properties().stacksTo(1)));

    /** {@code ModItems.bobmazon_hidden}: the hidden catalog, original texture {@code bobmazon_special}. */
    public static final RegistryObject<Item> HIDDEN_CATALOG = ITEMS.register("bobmazon_hidden",
            () -> new CatalogItem(BobmazonOffers.CatalogKind.SPECIAL, new Item.Properties().stacksTo(1)));

    /**
     * {@code EntityBobmazon}: 1 x 3 hitbox, spawned at y = 300 and falling 4 x -0.5 blocks per tick.
     * The original tracking range was 1000 blocks; 1.20.1 counts chunks, so 64 chunks is the
     * closest value.
     */
    public static final RegistryObject<EntityType<BobmazonCrateEntity>> CRATE = ENTITIES.register("entity_bobmazon_delivery",
            () -> EntityType.Builder.<BobmazonCrateEntity>of(BobmazonCrateEntity::new, MobCategory.MISC)
                    .sized(1F, 3F).clientTrackingRange(64).updateInterval(1).build("entity_bobmazon_delivery"));

    /** The original catalog was a GuiScreen, not a container; the port uses one menu type. */
    public static final RegistryObject<MenuType<BobmazonMenu>> MENU = MENUS.register("bobmazon",
            () -> IForgeMenuType.create(BobmazonMenu::new));

    private static boolean registered;

    private BobmazonRegistration() { }

    /** Registers the slice on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(BobmazonRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(CATALOG);
    }
}
