package com.hbm.port.machine.centrifuge;

import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import com.hbm.port.client.tesr.Render3BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registration of the centrifuge module; HbmPort calls {@link #register(IEventBus)}. */
public final class CentrifugeRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, HbmPort.MOD_ID);

    public static final RegistryObject<Block> CENTRIFUGE = BLOCKS.register("machine_centrifuge",
            () -> new CentrifugeBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CENTRIFUGE_PART = BLOCKS.register("machine_centrifuge_part",
            () -> new CentrifugePartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> CENTRIFUGE_ITEM = ITEMS.register("machine_centrifuge",
            () -> new Render3BlockItem(CENTRIFUGE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<CentrifugeEntity>> CENTRIFUGE_ENTITY = BLOCK_ENTITIES.register("machine_centrifuge",
            () -> BlockEntityType.Builder.of(CentrifugeEntity::new, CENTRIFUGE.get()).build(null));
    public static final RegistryObject<MenuType<CentrifugeMenu>> CENTRIFUGE_MENU = MENUS.register("centrifuge",
            () -> new MenuType<>(CentrifugeMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<RecipeSerializer<CentrifugeRecipe>> CENTRIFUGE_SERIALIZER = RECIPE_SERIALIZERS.register("centrifuge",
            CentrifugeRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<CentrifugeRecipe>> CENTRIFUGE_TYPE = RECIPE_TYPES.register("centrifuge",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:centrifuge"; }
            });
    public static final RegistryObject<SoundEvent> CENTRIFUGE_LOOP = SOUNDS.register("block.centrifuge_operate",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(HbmPort.MOD_ID, "block.centrifuge_operate")));

    private static boolean registered;

    private CentrifugeRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        RECIPE_TYPES.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener(CentrifugeRegistration::addCreativeItems);
        modBus.addListener(CentrifugeRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(CENTRIFUGE_ITEM);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(CentrifugeClient::registerScreen);
    }
}
