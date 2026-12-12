package com.hbm.port.missile;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the missile stage: the normal launch pad (core + eight parts), the ten
 * conventional tier 0..2 missile items, the missile and cluster-submunition entities, the launch
 * pad menu and the test-missile sellafield block.
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited. This class therefore
 * self-registers from {@link FMLConstructModEvent}, which fires after mod construction and before
 * the registry events, and exposes the required explicit {@link #register(IEventBus)} entry point;
 * the guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MissileRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.launch_pad}: material iron, hardness 5, resistance 10, launch_pad texture. */
    public static final RegistryObject<Block> LAUNCH_PAD = BLOCKS.register("launch_pad",
            () -> new LaunchPadBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL)));
    public static final RegistryObject<Block> LAUNCH_PAD_PART = BLOCKS.register("launch_pad_part",
            () -> new LaunchPadPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Item> LAUNCH_PAD_ITEM = ITEMS.register("launch_pad",
            () -> new BlockItem(LAUNCH_PAD.get(), new Item.Properties()));

    /** {@code ModBlocks.sellafield_slaked}: material rock, hardness 5, resistance 10. */
    public static final RegistryObject<Block> SELLAFIELD = BLOCKS.register("sellafield_slaked",
            () -> new SellafieldBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.STONE)));
    public static final RegistryObject<Item> SELLAFIELD_ITEM = ITEMS.register("sellafield_slaked",
            () -> new BlockItem(SELLAFIELD.get(), new Item.Properties()));

    public static final Map<MissileType, RegistryObject<Item>> MISSILE_ITEMS = new EnumMap<>(MissileType.class);
    private static final List<RegistryObject<Item>> CREATIVE_MISSILES = new ArrayList<>();
    static {
        for (MissileType type : MissileType.values()) {
            RegistryObject<Item> item = ITEMS.register(type.id(), () -> new MissileItem(type));
            MISSILE_ITEMS.put(type, item);
            CREATIVE_MISSILES.add(item);
        }
    }

    public static final RegistryObject<BlockEntityType<LaunchPadEntity>> LAUNCH_PAD_ENTITY = BLOCK_ENTITIES.register("launch_pad",
            () -> BlockEntityType.Builder.of(LaunchPadEntity::new, LAUNCH_PAD.get()).build(null));
    public static final RegistryObject<BlockEntityType<LaunchPadPartEntity>> LAUNCH_PAD_PART_ENTITY = BLOCK_ENTITIES.register("launch_pad_part",
            () -> BlockEntityType.Builder.of(LaunchPadPartEntity::new, LAUNCH_PAD_PART.get()).build(null));
    public static final RegistryObject<MenuType<LaunchPadMenu>> LAUNCH_PAD_MENU = MENUS.register("launch_pad",
            () -> new MenuType<>(LaunchPadMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<EntityType<MissileEntity>> MISSILE_ENTITY = ENTITY_TYPES.register("entity_missile",
            () -> EntityType.Builder.<MissileEntity>of(MissileEntity::new, MobCategory.MISC)
                    .sized(1.5F, 1.5F).clientTrackingRange(10).updateInterval(1).build("entity_missile"));
    public static final RegistryObject<EntityType<ClusterBombEntity>> CLUSTER_BOMB_ENTITY = ENTITY_TYPES.register("entity_missile_cluster",
            () -> ClusterBombEntity.type("entity_missile_cluster"));

    private static boolean registered;

    private MissileRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        ENTITY_TYPES.register(modBus);
        MissileNetwork.register();
        modBus.addListener(MissileRegistration::addCreativeItems);
    }

    public static Item item(MissileType type) {
        return MISSILE_ITEMS.get(type).get();
    }

    public static List<Item> creativeMissiles() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : CREATIVE_MISSILES) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) CREATIVE_MISSILES.forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(LAUNCH_PAD_ITEM);
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) event.accept(SELLAFIELD_ITEM);
    }
}
