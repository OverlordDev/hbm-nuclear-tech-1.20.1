package com.hbm.port.block.crate;

import com.hbm.port.HbmPort;
import com.hbm.port.block.miscmat.MiscMatRegistration;
import com.hbm.port.material.tool.ToolRegistration;
import java.util.function.Supplier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class CrateRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final ForgeConfigSpec.Builder CONFIG = new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue OPEN_HELD = CONFIG.define("CRATE_OPEN_HELD", true);
    static final ForgeConfigSpec.BooleanValue KEEP_CONTENTS = CONFIG.define("CRATE_KEEP_CONTENTS", true);
    private static boolean registered;

    public static final RegistryObject<Block> CRATE = block("crate", () -> new BlockCrate(Properties.of().strength(5, 10).sound(SoundType.WOOD), CrateLoot.SUPPLY));
    public static final RegistryObject<Block> LEAD = block("crate_lead", () -> new BlockCrate(metal(), CrateLoot.LEAD));
    public static final RegistryObject<Block> METAL = block("crate_metal", () -> new BlockCrate(metal(), CrateLoot.METAL));
    public static final RegistryObject<Block> RED = block("crate_red", () -> new BlockCrate(metal(), CrateLoot.RED));
    public static final RegistryObject<Block> AMMO = block("crate_ammo", BlockAmmoCrate::new);
    public static final RegistryObject<Block> CAN = block("crate_can", BlockCanCrate::new);
    public static final RegistryObject<Block> JUNGLE = block("crate_jungle", BlockJungleCrate::new);
    public static final RegistryObject<Block> IRON = block("crate_iron", () -> new BlockStorageCrate(metal(), 36));
    public static final RegistryObject<Block> DESH = block("crate_desh", () -> new BlockStorageCrate(metal(), 104));
    public static final RegistryObject<Item> CROWBAR = ITEMS.register("crowbar",
            () -> new SwordItem(ToolRegistration.STEEL, 5, -2.4F, new Item.Properties()));
    public static final RegistryObject<BlockEntityType<CrateEntity>> ENTITY = ENTITIES.register("storage_crate",
            () -> BlockEntityType.Builder.of(CrateEntity::new, IRON.get(), DESH.get(), MiscMatRegistration.SAFE.get()).build(null));

    public static Block safe(Properties properties) {
        return new BlockStorageCrate(properties, 15) {
            { registerDefaultState(defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING, net.minecraft.core.Direction.SOUTH)); }
        };
    }

    public static Item storageItem(Block block) {
        return new StorageCrateItem((BlockStorageCrate) block);
    }
    public static final RegistryObject<MenuType<CrateMenu>> MENU = MENUS.register("storage_crate",
            () -> IForgeMenuType.create(CrateMenu::new));

    private static Properties metal() {
        return Properties.of().strength(5, 10).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> factory) {
        RegistryObject<Block> result = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> result.get() instanceof BlockStorageCrate storage
                ? new StorageCrateItem(storage) : new BlockItem(result.get(), new Item.Properties()));
        return result;
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, CONFIG.build(), "hbm-crates.toml");
        bus.addListener(CrateRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            BLOCKS.getEntries().stream().filter(entry -> entry != RED).forEach(entry -> event.accept(entry.get()));
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(CROWBAR.get());
    }
}
