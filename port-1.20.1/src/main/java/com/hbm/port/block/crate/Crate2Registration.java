package com.hbm.port.block.crate;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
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
 * Registration of the four remaining original crate blocks: {@code crate_supply}, {@code crate_tungsten},
 * {@code crate_weapon} and {@code drone_crate}. Values come from {@code ModBlocks.java}.
 *
 * <p>{@code HbmPort} is merge-owned and is not edited. This class self-registers from
 * {@link FMLConstructModEvent} and also exposes {@link #register(IEventBus)}; the {@code registered} guard
 * makes a later merge call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Crate2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.crate_supply}: Material.wood, wood sound, hardness 1, resistance 2.5, crate_can render. */
    public static final RegistryObject<Block> SUPPLY = BLOCKS.register("crate_supply",
            () -> new SupplyCrateBlock(Properties.of().strength(1.0F, 2.5F).sound(SoundType.WOOD).noOcclusion()));
    /** {@code ModBlocks.crate_tungsten}: Material.iron, metal sound, hardness 7.5, resistance 300. */
    public static final RegistryObject<Block> TUNGSTEN = BLOCKS.register("crate_tungsten",
            () -> new TungstenCrateBlock(Properties.of().strength(7.5F, 300.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.crate_weapon}: BlockCrate, Material.wood, wood sound, hardness 5, resistance 10. */
    public static final RegistryObject<Block> WEAPON = BLOCKS.register("crate_weapon",
            () -> new BlockCrate(Properties.of().strength(5.0F, 10.0F).sound(SoundType.WOOD), CrateLoot.WEAPON));
    /** {@code ModBlocks.drone_crate}: Material.iron, default stone sound, hardness 0.1, resistance 10. */
    public static final RegistryObject<Block> DRONE = BLOCKS.register("drone_crate",
            () -> new DroneCrateBlock(Properties.of().strength(0.1F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> SUPPLY_ITEM = ITEMS.register("crate_supply",
            () -> new BlockItem(SUPPLY.get(), new Item.Properties()));
    public static final RegistryObject<Item> TUNGSTEN_ITEM = ITEMS.register("crate_tungsten",
            () -> new StorageCrateItem((BlockStorageCrate) TUNGSTEN.get()));
    public static final RegistryObject<Item> WEAPON_ITEM = ITEMS.register("crate_weapon",
            () -> new BlockItem(WEAPON.get(), new Item.Properties()));
    public static final RegistryObject<Item> DRONE_ITEM = ITEMS.register("drone_crate",
            () -> new BlockItem(DRONE.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<SupplyCrateEntity>> SUPPLY_ENTITY = ENTITIES.register("supply_crate",
            () -> BlockEntityType.Builder.of(SupplyCrateEntity::new, SUPPLY.get()).build(null));
    public static final RegistryObject<BlockEntityType<TungstenCrateEntity>> TUNGSTEN_ENTITY = ENTITIES.register("tungsten_crate",
            () -> BlockEntityType.Builder.of(TungstenCrateEntity::new, TUNGSTEN.get()).build(null));
    public static final RegistryObject<BlockEntityType<DroneCrateEntity>> DRONE_ENTITY = ENTITIES.register("drone_crate",
            () -> BlockEntityType.Builder.of(DroneCrateEntity::new, DRONE.get()).build(null));
    public static final RegistryObject<MenuType<DroneCrateMenu>> DRONE_MENU = MENUS.register("drone_crate",
            () -> new MenuType<>(DroneCrateMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private Crate2Registration() { }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(Crate2Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(SUPPLY_ITEM);
        event.accept(TUNGSTEN_ITEM);
        event.accept(WEAPON_ITEM);
        event.accept(DRONE_ITEM);
    }
}
