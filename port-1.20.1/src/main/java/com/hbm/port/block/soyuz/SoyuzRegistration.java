package com.hbm.port.block.soyuz;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SoyuzRegistration {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "hbm_soyuz");
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "hbm");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "hbm");
    private static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "hbm");
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "hbm");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "hbm");
    public static final RegistryObject<Block> LAMBDA = block("launchpad_lambda", () -> new SoyuzBlock(Layout.LAMBDA));
    public static final RegistryObject<Block> SOYUZ = block("launchpad_soyuz", () -> new SoyuzBlock(Layout.SOYUZ));
    public static final RegistryObject<Block> LEGACY = block("soyuz_launcher", () -> new SoyuzBlock(Layout.LEGACY));
    public static final RegistryObject<Block> CAPSULE = block("soyuz_capsule", SoyuzBlock.Capsule::new);
    public static final RegistryObject<Block> CORE = block("struct_soyuz_core", () -> new SoyuzBlock(Layout.CORE));
    static final RegistryObject<Block> PLATE = block("struct_launcher", () -> new Block(properties()));
    static final RegistryObject<Block> SCAFFOLD = block("struct_scaffold", () -> new Block(properties()));
    static final List<RegistryObject<Item>> ROCKETS = List.of(rocket("", Rarity.UNCOMMON), rocket("_1", Rarity.RARE), rocket("_2", Rarity.EPIC));
    static final RegistryObject<BlockEntityType<SoyuzInventory>> TILE = TILES.register("soyuz_machine", () ->
            BlockEntityType.Builder.of(SoyuzInventory::create, LAMBDA.get(), SOYUZ.get(), LEGACY.get(), CAPSULE.get(), CORE.get()).build(null));
    static final RegistryObject<BlockEntityType<PadPart>> PART = TILES.register("soyuz_part", () ->
            BlockEntityType.Builder.of(PadPart::new, LAMBDA.get(), SOYUZ.get(), LEGACY.get()).build(null));
    static final RegistryObject<MenuType<SoyuzMenu>> MENU = MENUS.register("soyuz_machine", () -> IForgeMenuType.create(SoyuzMenu::new));
    static final RegistryObject<EntityType<Flight>> SOYUZ_FLIGHT = flight("rocket_soyuz", 5, 50, false);
    static final RegistryObject<EntityType<Flight>> LAMBDA_FLIGHT = flight("rocket_lambda", 0.6F, 1.8F, false);
    static final RegistryObject<EntityType<Flight>> DESCENT = flight("entity_soyuz_capsule", 0.6F, 1.8F, true);
    private static boolean registered;

    private SoyuzRegistration() { }

    static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().strength(5, 10).requiresCorrectToolForDrops();
    }

    private static RegistryObject<EntityType<Flight>> flight(String id, float width, float height, boolean fireproof) {
        return ENTITIES.register(id, () -> {
            var builder = EntityType.Builder.<Flight>of(Flight::new, MobCategory.MISC).sized(width, height);
            if (fireproof) builder.fireImmune();
            return builder.build("hbm:" + id);
        });
    }

    private static RegistryObject<Item> rocket(String suffix, Rarity rarity) {
        return ITEMS.register("missile_soyuz" + suffix, () -> new Item(new Item.Properties().stacksTo(1).rarity(rarity)));
    }

    private static RegistryObject<Block> block(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        for (String name : List.of("entity.soyuztakeoff", "alarm.hatch", "door.sliding_seal_stop", "door.garage_stop",
                "door.wgh_big_stop", "door.wgh_stop", "door.garage_move", "door.wgh_start", "door.wgh_big_start",
                "block.soyuzready", "alarm.regularsiren")) {
            SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("hbm_soyuz", name)));
        }
        SOUNDS.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TILES.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(SoyuzRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) ITEMS.getEntries().forEach(item -> event.accept(item.get()));
    }
}
