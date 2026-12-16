package com.hbm.port.machine.mixer;

import com.hbm.port.HbmPort;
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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the industrial mixer, its invisible top shell, block entities, menu and the
 * {@code hbm:mixer} recipe type.
 *
 * <p>{@code HbmPort} is owned by the merge step and must not be edited by the mixer slice, so
 * {@link #register(IEventBus)} is called from {@code ChemicalPlantRegistration.register}; the
 * guard makes a later duplicate call from {@code HbmPort} a no-op.</p>
 */
public final class MixerRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_mixer}: Material.iron, hardness 5, resistance 30, block_steel texture. */
    public static final RegistryObject<Block> MACHINE_MIXER = BLOCKS.register("machine_mixer",
            () -> new MixerBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    /** The two invisible {@code BlockDummyable} shells of the mixer column. */
    public static final RegistryObject<Block> MACHINE_MIXER_PART = BLOCKS.register("machine_mixer_part",
            () -> new MixerPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_MIXER_ITEM = ITEMS.register("machine_mixer",
            () -> new Render3BlockItem(MACHINE_MIXER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<MixerEntity>> MACHINE_MIXER_ENTITY = BLOCK_ENTITIES.register("machine_mixer",
            () -> BlockEntityType.Builder.of(MixerEntity::new, MACHINE_MIXER.get()).build(null));
    public static final RegistryObject<BlockEntityType<MixerPartEntity>> MACHINE_MIXER_PART_ENTITY = BLOCK_ENTITIES.register("machine_mixer_part",
            () -> BlockEntityType.Builder.of(MixerPartEntity::new, MACHINE_MIXER_PART.get()).build(null));

    public static final RegistryObject<MenuType<MixerMenu>> MACHINE_MIXER_MENU = MENUS.register("mixer",
            () -> new MenuType<>(MixerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<MixerRecipe>> MIXER_SERIALIZER = RECIPE_SERIALIZERS.register("mixer",
            MixerRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<MixerRecipe>> MIXER_TYPE = RECIPE_TYPES.register("mixer",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:mixer"; }
            });

    private static boolean registered;

    private MixerRegistration() { }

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
        modBus.addListener(MixerRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_MIXER_ITEM);
    }
}
