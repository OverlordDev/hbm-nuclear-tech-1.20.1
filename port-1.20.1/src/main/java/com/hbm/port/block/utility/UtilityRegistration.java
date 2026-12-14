package com.hbm.port.block.utility;

import com.hbm.port.HbmPort;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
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

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class UtilityRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, HbmPort.MOD_ID);
    static final Map<String, RegistryObject<SoundEvent>> AUDIO = new LinkedHashMap<>();
    static final Map<String, RegistryObject<Block>> ALL = new LinkedHashMap<>();
    static final Map<String, RegistryObject<BlockEntityType<UtilityEntity>>> ENTITIES = new LinkedHashMap<>();
    static final RegistryObject<MenuType<UtilityMenu>> MENU = MENUS.register("utility", () -> IForgeMenuType.create(UtilityMenu::new));
    static final RegistryObject<Block> PART = BLOCKS.register("utility_part", UtilityPart::new);
    static final RegistryObject<BlockEntityType<UtilityPart.Link>> LINK = TYPES.register("utility_part",
            () -> BlockEntityType.Builder.of(UtilityPart::create, PART.get()).build(null));
    private static boolean registered;

    static {
        add("geiger", 0);
        add("crate_steel", 54);
        add("mass_storage", 3);
        add("mass_storage_desh", 3);
        add("mass_storage_alloy", 3);
        add("mass_storage_wood", 3);
        add("machine_well", 8);
        add("heater_electric", 0);
        add("heater_oilburner", 4);
        add("machine_waste_drum", 12);
        absorb("rad_absorber", 2.5F);
        absorb("rad_absorber_red", 10F);
        absorb("rad_absorber_green", 100F);
        absorb("rad_absorber_pink", 10000F);
        for (String sound : new String[]{"crateopen", "crateclose", "storageopen", "storageclose", "techboop",
                "geiger1", "geiger2", "geiger3", "geiger4", "geiger5", "geiger6", "electrichum", "upgradeplug"}) {
            String path = "utility." + sound;
            AUDIO.put(sound, SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation("hbm", path))));
        }
    }

    private static void add(String id, int slots) {
        RegistryObject<Block> block = BLOCKS.register(id, () -> new UtilityBlock(id, slots));
        ALL.put(id, block);
        ITEMS.register(id, () -> switch (id) {
            case "crate_steel" -> new SteelCrateItem(block.get());
            case "heater_electric", "heater_oilburner" -> new BlockItem(block.get(), new Item.Properties()) {
                @Override public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
                    int offset = id.equals("heater_electric") ? 2 : 1;
                    var core = context.getClickedPos().relative(context.getHorizontalDirection(), offset);
                    if (!context.getLevel().getBlockState(core).canBeReplaced()) return null;
                    return BlockPlaceContext.at(context, core, context.getClickedFace());
                }
            };
            default -> new BlockItem(block.get(), new Item.Properties());
        });
        ENTITIES.put(id, TYPES.register(id, () -> BlockEntityType.Builder.<UtilityEntity>of(UtilityEntity::create, block.get()).build(null)));
    }

    private static void absorb(String id, float amount) {
        RegistryObject<Block> block = BLOCKS.register(id, () -> new AbsorberBlock(amount));
        ALL.put(id, block);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        MENUS.register(bus);
        SOUNDS.register(bus);
        bus.addListener(UtilityRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) ALL.values().forEach(b -> event.accept(b.get()));
    }
}
