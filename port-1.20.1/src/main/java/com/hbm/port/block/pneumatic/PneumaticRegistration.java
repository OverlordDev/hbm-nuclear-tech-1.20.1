package com.hbm.port.block.pneumatic;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import java.util.EnumMap;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.common.util.ForgeSoundType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PneumaticRegistration {
    enum Kind {
        TUBE("tube", 15), PAINT("tube_paintable", 15), ACCESS("storage_access", 0),
        CLUTTER("storage_clutter", 54), EXPORTER("storage_exporter", 18),
        IMPORTER("storage_importer", 9), MONO("storage_mono", 3);

        final String id;
        final int slots;
        Kind(String path, int slots) {
            this.id = "pneumatic_" + path;
            this.slots = slots;
        }
        boolean tube() { return this == TUBE || this == PAINT; }
        boolean storage() { return this == CLUTTER || this == MONO; }
        Block block() { return ENTRIES.get(this).get(); }
    }

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final EnumMap<Kind, RegistryObject<Block>> ENTRIES = new EnumMap<>(Kind.class);
    private static final SoundType PIPE = new ForgeSoundType(0.85F, 0.85F,
            () -> HbmSounds.get("block.pipePlaced"), SoundType.STONE::getStepSound,
            () -> HbmSounds.get("block.pipePlaced"), SoundType.STONE::getHitSound, SoundType.STONE::getFallSound);
    static {
        for (Kind kind : Kind.values()) {
            ENTRIES.put(kind, BLOCKS.register(kind.id, () -> {
                Properties props = Properties.of().strength(kind == Kind.TUBE ? 2 : 5, 10)
                        .sound(kind == Kind.PAINT ? SoundType.STONE : PIPE).requiresCorrectToolForDrops();
                return switch (kind) {
                    case ACCESS -> new PneumaticBlock.Access(props);
                    case TUBE -> new PneumaticBlock.Tube(props.noOcclusion());
                    case PAINT -> new PneumaticBlock(props.noOcclusion(), kind);
                    default -> new PneumaticBlock(props, kind);
                };
            }));
            ITEMS.register(kind.id, () -> new BlockItem(kind.block(), new Item.Properties()));
        }
    }
    static final RegistryObject<BlockEntityType<PneumaticEntity>> ENTITY = ENTITIES.register("pneumatic",
            () -> BlockEntityType.Builder.of(PneumaticEntity::new, ENTRIES.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));
    static final RegistryObject<MenuType<PneumaticMenu>> MENU = MENUS.register("pneumatic", () -> IForgeMenuType.create(PneumaticMenu::new));
    private static boolean registered;
    static boolean keepContents = true;

    @SubscribeEvent
    public static void config(ModConfigEvent event) {
        if (event.getConfig().getFileName().equals("hbm-crates.toml") && !(event instanceof ModConfigEvent.Unloading)) {
            keepContents = event.getConfig().getConfigData().getOrElse("CRATE_KEEP_CONTENTS", true);
        }
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(PneumaticRegistration::creative);
        TerminalSync.register();
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) ENTRIES.values().forEach(event::accept);
    }
}
