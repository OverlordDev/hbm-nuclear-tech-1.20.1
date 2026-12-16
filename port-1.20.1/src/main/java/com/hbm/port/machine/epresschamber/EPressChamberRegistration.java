package com.hbm.port.machine.epresschamber;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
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

/**
 * Registration of the electric press and the exposure chamber.
 *
 * <p>Values from {@code ModBlocks}: both cores are Material.iron with hardness 5.0F and resistance
 * 10.0F; {@code machine_epress} uses the {@code machine_epress} texture and
 * {@code machine_exposure_chamber} uses {@code block_aluminium}. The invisible shells are port-only
 * blocks (the original used dummy metadata), so they follow the port's {@code <core>_part} naming.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the required
 * {@link #register(IEventBus)} entry point; the {@code registered} guard makes a second call
 * harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class EPressChamberRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_epress}: iron, hardness 5, resistance 10, {@code machine_epress}. */
    public static final RegistryObject<Block> EPRESS = BLOCKS.register("machine_epress",
            () -> new EPressBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    /** The two invisible shells above the electric press. */
    public static final RegistryObject<Block> EPRESS_PART = BLOCKS.register("machine_epress_part",
            () -> new EPressPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_exposure_chamber}: iron, hardness 5, resistance 10, {@code block_aluminium}. */
    public static final RegistryObject<Block> EXPOSURE_CHAMBER = BLOCKS.register("machine_exposure_chamber",
            () -> new ExposureChamberBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    /** The 172 invisible shells of the exposure chamber. */
    public static final RegistryObject<Block> EXPOSURE_CHAMBER_PART = BLOCKS.register("machine_exposure_chamber_part",
            () -> new ExposureChamberPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> EPRESS_ITEM = ITEMS.register("machine_epress",
            () -> new Render2BlockItem(EPRESS.get(), new Item.Properties()));
    public static final RegistryObject<Item> EXPOSURE_CHAMBER_ITEM = ITEMS.register("machine_exposure_chamber",
            () -> new Render2BlockItem(EXPOSURE_CHAMBER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<EPressEntity>> EPRESS_ENTITY = BLOCK_ENTITIES.register("epress",
            () -> BlockEntityType.Builder.of(EPressEntity::new, EPRESS.get()).build(null));
    public static final RegistryObject<BlockEntityType<EPressPartEntity>> EPRESS_PART_ENTITY = BLOCK_ENTITIES.register("epress_part",
            () -> BlockEntityType.Builder.of(EPressPartEntity::new, EPRESS_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<ExposureChamberEntity>> EXPOSURE_CHAMBER_ENTITY = BLOCK_ENTITIES.register("exposure_chamber",
            () -> BlockEntityType.Builder.of(ExposureChamberEntity::new, EXPOSURE_CHAMBER.get()).build(null));
    public static final RegistryObject<BlockEntityType<ExposureChamberPartEntity>> EXPOSURE_CHAMBER_PART_ENTITY =
            BLOCK_ENTITIES.register("exposure_chamber_part",
                    () -> BlockEntityType.Builder.of(ExposureChamberPartEntity::new, EXPOSURE_CHAMBER_PART.get()).build(null));

    public static final RegistryObject<MenuType<EPressMenu>> EPRESS_MENU = MENUS.register("epress",
            () -> IForgeMenuType.create(EPressMenu::new));
    public static final RegistryObject<MenuType<ExposureChamberMenu>> EXPOSURE_CHAMBER_MENU = MENUS.register("exposure_chamber",
            () -> IForgeMenuType.create(ExposureChamberMenu::new));

    private static boolean registered;

    private EPressChamberRegistration() { }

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
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(EPressChamberRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(EPRESS_ITEM);
            event.accept(EXPOSURE_CHAMBER_ITEM);
        }
    }
}
