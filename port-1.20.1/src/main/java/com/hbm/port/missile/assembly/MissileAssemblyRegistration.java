package com.hbm.port.missile.assembly;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the custom missile assembly slice. {@code HbmPort} is merge-owned and is not
 * edited; this class exposes the required explicit {@link #register(IEventBus)} entry point and
 * keeps a guard so a second call is harmless.
 *
 * <p>Because this worktree does not call the entry point yet, the class also self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber}. The merge step may call
 * {@link #register(IEventBus)} from {@code HbmPort} without any effect on ordering.</p>
 *
 * <p>The station block and all 122 part items keep their original ids. The custom missile item is
 * registered as {@code missile_custom} and deliberately stays out of the creative tabs, exactly
 * like the original, because it is an assembly product rather than a creative item.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MissileAssemblyRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_missile_assembly}: iron material, hardness 5, resistance 10. */
    public static final RegistryObject<Block> ASSEMBLY = BLOCKS.register("machine_missile_assembly",
            () -> new MissileAssemblyBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final RegistryObject<Item> ASSEMBLY_ITEM = ITEMS.register("machine_missile_assembly",
            () -> new BlockItem(ASSEMBLY.get(), new Item.Properties()));

    /** {@code ModItems.missile_custom}, stack size 1, original creative tab null. */
    public static final RegistryObject<Item> MISSILE_CUSTOM = ITEMS.register("missile_custom",
            () -> new ItemCustomMissile(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<BlockEntityType<MissileAssemblyEntity>> ASSEMBLY_ENTITY = BLOCK_ENTITIES.register("missile_assembly",
            () -> BlockEntityType.Builder.of(MissileAssemblyEntity::new, ASSEMBLY.get()).build(null));
    public static final RegistryObject<MenuType<MissileAssemblyMenu>> ASSEMBLY_MENU = MENUS.register("missile_assembly",
            () -> new MenuType<>(MissileAssemblyMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    static {
        MissileParts.register(ITEMS);
    }

    private MissileAssemblyRegistration() { }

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
        LaunchTableRegistration.register(modBus);
        modBus.addListener(MissileAssemblyRegistration::addCreativeItems);
        modBus.addListener(MissileAssemblyRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(ASSEMBLY_ITEM);
        if (event.getTabKey() == CreativeModeTabs.COMBAT) MissileParts.all().forEach(event::accept);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(MissileAssemblyClient::registerScreen);
    }
}
