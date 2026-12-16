package com.hbm.port.machine.assembly;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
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

/**
 * Registration of the assembly machine module. HbmPort calls {@link #register(IEventBus)}.
 */
public final class AssemblyRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> ASSEMBLY_MACHINE = BLOCKS.register("machine_assembly_machine",
            () -> new AssemblyBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> ASSEMBLY_MACHINE_ITEM = ITEMS.register("machine_assembly_machine",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(ASSEMBLY_MACHINE.get(), new Item.Properties()));
    /** Invisible dummy cell of the 3 x 3 x 3 assembly machine body; no item, no loot. */
    public static final RegistryObject<Block> ASSEMBLY_MACHINE_PART = BLOCKS.register("machine_assembly_machine_part",
            () -> new AssemblyPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .noLootTable()));
    public static final RegistryObject<BlockEntityType<AssemblyEntity>> ASSEMBLY_ENTITY = BLOCK_ENTITIES.register("machine_assembly_machine",
            () -> BlockEntityType.Builder.of(AssemblyEntity::new, ASSEMBLY_MACHINE.get()).build(null));
    public static final RegistryObject<BlockEntityType<AssemblyPartEntity>> ASSEMBLY_PART_ENTITY = BLOCK_ENTITIES.register("machine_assembly_machine_part",
            () -> BlockEntityType.Builder.of(AssemblyPartEntity::new, ASSEMBLY_MACHINE_PART.get()).build(null));
    public static final RegistryObject<MenuType<AssemblyMenu>> ASSEMBLY_MENU = MENUS.register("assembly_machine",
            () -> new MenuType<>(AssemblyMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<RecipeSerializer<AssemblyRecipe>> ASSEMBLY_SERIALIZER = RECIPE_SERIALIZERS.register("assembly",
            AssemblyRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<AssemblyRecipe>> ASSEMBLY_TYPE = RECIPE_TYPES.register("assembly",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:assembly"; }
            });

    public static final RegistryObject<Item> BLUEPRINTS = ITEMS.register("blueprints",
            () -> new BlueprintItem(new Item.Properties()));
    public static final RegistryObject<Item> UPGRADE_TEMPLATE = ITEMS.register("upgrade_template",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> UPGRADE_SPEED_1 = upgrade("upgrade_speed_1", MachineUpgradeItem.UpgradeType.SPEED, 1);
    public static final RegistryObject<Item> UPGRADE_SPEED_2 = upgrade("upgrade_speed_2", MachineUpgradeItem.UpgradeType.SPEED, 2);
    public static final RegistryObject<Item> UPGRADE_SPEED_3 = upgrade("upgrade_speed_3", MachineUpgradeItem.UpgradeType.SPEED, 3);
    public static final RegistryObject<Item> UPGRADE_EFFECT_1 = upgrade("upgrade_effect_1", MachineUpgradeItem.UpgradeType.EFFECT, 1);
    public static final RegistryObject<Item> UPGRADE_EFFECT_2 = upgrade("upgrade_effect_2", MachineUpgradeItem.UpgradeType.EFFECT, 2);
    public static final RegistryObject<Item> UPGRADE_EFFECT_3 = upgrade("upgrade_effect_3", MachineUpgradeItem.UpgradeType.EFFECT, 3);
    public static final RegistryObject<Item> UPGRADE_POWER_1 = upgrade("upgrade_power_1", MachineUpgradeItem.UpgradeType.POWER, 1);
    public static final RegistryObject<Item> UPGRADE_POWER_2 = upgrade("upgrade_power_2", MachineUpgradeItem.UpgradeType.POWER, 2);
    public static final RegistryObject<Item> UPGRADE_POWER_3 = upgrade("upgrade_power_3", MachineUpgradeItem.UpgradeType.POWER, 3);
    public static final RegistryObject<Item> UPGRADE_OVERDRIVE_1 = upgrade("upgrade_overdrive_1", MachineUpgradeItem.UpgradeType.OVERDRIVE, 1);
    public static final RegistryObject<Item> UPGRADE_OVERDRIVE_2 = upgrade("upgrade_overdrive_2", MachineUpgradeItem.UpgradeType.OVERDRIVE, 2);
    public static final RegistryObject<Item> UPGRADE_OVERDRIVE_3 = upgrade("upgrade_overdrive_3", MachineUpgradeItem.UpgradeType.OVERDRIVE, 3);

    private static boolean registered;

    private AssemblyRegistration() { }

    private static RegistryObject<Item> upgrade(String name, MachineUpgradeItem.UpgradeType type, int tier) {
        return ITEMS.register(name, () -> new MachineUpgradeItem(new Item.Properties().stacksTo(1), type, tier));
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        RECIPE_TYPES.register(modBus);
        modBus.addListener(AssemblyRegistration::addCreativeItems);
        modBus.addListener(AssemblyRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(ASSEMBLY_MACHINE_ITEM);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(UPGRADE_TEMPLATE);
            event.accept(UPGRADE_SPEED_1);
            event.accept(UPGRADE_SPEED_2);
            event.accept(UPGRADE_SPEED_3);
            event.accept(UPGRADE_EFFECT_1);
            event.accept(UPGRADE_EFFECT_2);
            event.accept(UPGRADE_EFFECT_3);
            event.accept(UPGRADE_POWER_1);
            event.accept(UPGRADE_POWER_2);
            event.accept(UPGRADE_POWER_3);
            event.accept(UPGRADE_OVERDRIVE_1);
            event.accept(UPGRADE_OVERDRIVE_2);
            event.accept(UPGRADE_OVERDRIVE_3);
            for (String pool : AssemblyRecipes.KNOWN_POOLS) event.accept(BlueprintItem.make(pool));
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(AssemblyClient::registerScreen);
    }
}
