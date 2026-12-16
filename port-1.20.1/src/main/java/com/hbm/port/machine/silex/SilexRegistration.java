package com.hbm.port.machine.silex;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.fel.FelBlock;
import com.hbm.port.machine.fel.FelEntity;
import com.hbm.port.machine.fel.FelMenu;
import com.hbm.port.machine.fel.FelPartBlock;
import com.hbm.port.machine.fel.FelPartEntity;
import com.hbm.port.machine.fel.FelWavelength;
import com.hbm.port.machine.fel.ItemFelCrystal;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the FEL ({@code machine_fel}) and SILEX ({@code machine_silex}) slices: the two
 * machines, their invisible dummies, the five original laser crystals and the two menus.
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited here, so {@link SilexModEvents}
 * registers this module from the mod bus before the registry events; the guard makes a later
 * explicit call from the merged {@code HbmPort} a no-op.</p>
 *
 * <p>Hardness and resistance are the original 5.0 / 10.0 for both machines. The original blocks
 * were never given a {@code setHarvestLevel} call, so they never needed a pickaxe to drop; the
 * port therefore does not set {@code requiresCorrectToolForDrops}. The pickaxe tag entries the
 * merged data pack may want are listed in {@code merge/silex/pickaxe_entries.json}.</p>
 */
public final class SilexRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_fel}: Material.iron, hardness 5, resistance 10, block_steel. */
    public static final RegistryObject<Block> MACHINE_FEL = BLOCKS.register("machine_fel",
            () -> new FelBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion()));
    /** 62 invisible dummies; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_FEL_PART = BLOCKS.register("machine_fel_part",
            () -> new FelPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable()));
    /** {@code ModBlocks.machine_silex}: Material.iron, hardness 5, resistance 10, block_steel. */
    public static final RegistryObject<Block> MACHINE_SILEX = BLOCKS.register("machine_silex",
            () -> new SilexBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion()));
    /** 26 invisible dummies; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_SILEX_PART = BLOCKS.register("machine_silex_part",
            () -> new SilexPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable()));

    public static final RegistryObject<Item> MACHINE_FEL_ITEM = ITEMS.register("machine_fel",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(MACHINE_FEL.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_SILEX_ITEM = ITEMS.register("machine_silex",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(MACHINE_SILEX.get(), new Item.Properties()));

    /** {@code ModItems.laser_crystal_co2} .. {@code laser_crystal_digamma}, stack size 1. */
    public static final RegistryObject<Item> LASER_CRYSTAL_CO2 = crystal("laser_crystal_co2", FelWavelength.IR);
    public static final RegistryObject<Item> LASER_CRYSTAL_BISMUTH = crystal("laser_crystal_bismuth", FelWavelength.VISIBLE);
    public static final RegistryObject<Item> LASER_CRYSTAL_CMB = crystal("laser_crystal_cmb", FelWavelength.UV);
    public static final RegistryObject<Item> LASER_CRYSTAL_DNT = crystal("laser_crystal_dnt", FelWavelength.GAMMA);
    public static final RegistryObject<Item> LASER_CRYSTAL_DIGAMMA = crystal("laser_crystal_digamma", FelWavelength.DRX);

    public static final RegistryObject<BlockEntityType<FelEntity>> MACHINE_FEL_ENTITY = BLOCK_ENTITIES.register("machine_fel",
            () -> BlockEntityType.Builder.of(FelEntity::new, MACHINE_FEL.get()).build(null));
    public static final RegistryObject<BlockEntityType<FelPartEntity>> MACHINE_FEL_PART_ENTITY = BLOCK_ENTITIES.register("machine_fel_part",
            () -> BlockEntityType.Builder.of(FelPartEntity::new, MACHINE_FEL_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<SilexEntity>> MACHINE_SILEX_ENTITY = BLOCK_ENTITIES.register("machine_silex",
            () -> BlockEntityType.Builder.of(SilexEntity::new, MACHINE_SILEX.get()).build(null));
    public static final RegistryObject<BlockEntityType<SilexPartEntity>> MACHINE_SILEX_PART_ENTITY = BLOCK_ENTITIES.register("machine_silex_part",
            () -> BlockEntityType.Builder.of(SilexPartEntity::new, MACHINE_SILEX_PART.get()).build(null));

    public static final RegistryObject<MenuType<FelMenu>> MACHINE_FEL_MENU = MENUS.register("fel",
            () -> new MenuType<>(FelMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<SilexMenu>> MACHINE_SILEX_MENU = MENUS.register("silex",
            () -> new MenuType<>(SilexMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private SilexRegistration() { }

    private static RegistryObject<Item> crystal(String id, FelWavelength wavelength) {
        return ITEMS.register(id, () -> new ItemFelCrystal(new Item.Properties().stacksTo(1), wavelength));
    }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(SilexRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_FEL_ITEM);
            event.accept(MACHINE_SILEX_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(LASER_CRYSTAL_CO2);
            event.accept(LASER_CRYSTAL_BISMUTH);
            event.accept(LASER_CRYSTAL_CMB);
            event.accept(LASER_CRYSTAL_DNT);
            event.accept(LASER_CRYSTAL_DIGAMMA);
        }
    }
}
