package com.hbm.port.machine.cyclotron;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the cyclotron and PUREX slice: both machines, their invisible shells, block
 * entities, menus, the {@code hbm:purex} recipe type and the original {@code hbm:item.upgradePlug}
 * sound.
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited, so {@link CyclotronAutoRegistration}
 * calls {@link #register(IEventBus)} from {@code FMLConstructModEvent}; adding the same call to
 * {@code HbmPort} later is harmless because of the {@code registered} guard.</p>
 */
public final class CyclotronRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_cyclotron}: Material.iron, hardness 5, resistance 10, cyclotron texture. */
    public static final RegistryObject<Block> MACHINE_CYCLOTRON = BLOCKS.register("machine_cyclotron",
            () -> new CyclotronBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    /** The 74 invisible {@code BlockDummyable} shells of the cyclotron. */
    public static final RegistryObject<Block> MACHINE_CYCLOTRON_PART = BLOCKS.register("machine_cyclotron_part",
            () -> new CyclotronPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_purex}: Material.iron, hardness 5, resistance 30, block_steel texture. */
    public static final RegistryObject<Block> MACHINE_PUREX = BLOCKS.register("machine_purex",
            () -> new PurexBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    /** The 124 invisible {@code BlockDummyable} shells of the PUREX. */
    public static final RegistryObject<Block> MACHINE_PUREX_PART = BLOCKS.register("machine_purex_part",
            () -> new PurexPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_CYCLOTRON_ITEM = ITEMS.register("machine_cyclotron",
            () -> new Render2BlockItem(MACHINE_CYCLOTRON.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_PUREX_ITEM = ITEMS.register("machine_purex",
            () -> new PurexBlockItem(MACHINE_PUREX.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<CyclotronEntity>> MACHINE_CYCLOTRON_ENTITY = BLOCK_ENTITIES.register("machine_cyclotron",
            () -> BlockEntityType.Builder.of(CyclotronEntity::new, MACHINE_CYCLOTRON.get()).build(null));
    public static final RegistryObject<BlockEntityType<CyclotronPartEntity>> MACHINE_CYCLOTRON_PART_ENTITY = BLOCK_ENTITIES.register("machine_cyclotron_part",
            () -> BlockEntityType.Builder.of(CyclotronPartEntity::new, MACHINE_CYCLOTRON_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<PurexEntity>> MACHINE_PUREX_ENTITY = BLOCK_ENTITIES.register("machine_purex",
            () -> BlockEntityType.Builder.of(PurexEntity::new, MACHINE_PUREX.get()).build(null));
    public static final RegistryObject<BlockEntityType<PurexPartEntity>> MACHINE_PUREX_PART_ENTITY = BLOCK_ENTITIES.register("machine_purex_part",
            () -> BlockEntityType.Builder.of(PurexPartEntity::new, MACHINE_PUREX_PART.get()).build(null));

    public static final RegistryObject<MenuType<CyclotronMenu>> MACHINE_CYCLOTRON_MENU = MENUS.register("cyclotron",
            () -> new MenuType<>(CyclotronMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<PurexMenu>> MACHINE_PUREX_MENU = MENUS.register("purex",
            () -> new MenuType<>(PurexMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<PurexRecipe>> PUREX_SERIALIZER = RECIPE_SERIALIZERS.register("purex",
            PurexRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<PurexRecipe>> PUREX_TYPE = RECIPE_TYPES.register("purex",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:purex"; }
            });

    /**
     * The original {@code hbm:item.upgradePlug} sound. 1.20 resource locations only allow
     * {@code [a-z0-9/._-]}, so the path is lower-cased; the asset is the original
     * {@code sounds/tool/upgradePlug.ogg}.
     */
    public static final RegistryObject<SoundEvent> UPGRADE_PLUG = SOUNDS.register("item.upgradeplug",
            () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(HbmPort.MOD_ID, "item.upgradeplug")));

    private static boolean registered;

    private CyclotronRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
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
        modBus.addListener(CyclotronRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_CYCLOTRON_ITEM);
            event.accept(MACHINE_PUREX_ITEM);
        }
    }
}
