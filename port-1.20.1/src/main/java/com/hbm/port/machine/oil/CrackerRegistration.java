package com.hbm.port.machine.oil;

import com.hbm.port.HbmPort;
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
 * Registration of the catalytic cracking tower, its invisible shells, its block entities and the
 * {@code hbm:cracking} recipe type.
 *
 * <p>{@link #register(IEventBus)} is called from {@link CrackerModEvents}; the module does not
 * touch {@code HbmPort}, following the pre-integration pattern of the other machine ports. The
 * original recipe map was the config file {@code hbmCracking.json}; the port uses the datapack
 * recipe name {@code hbm:cracking}.</p>
 */
public final class CrackerRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_catalytic_cracker}: Material.iron, hardness 5, resistance 10, block_steel. */
    public static final RegistryObject<Block> MACHINE_CRACKER = BLOCKS.register("machine_catalytic_cracker",
            () -> new CrackerBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 367 invisible {@code BlockDummyable} shells of the tower. */
    public static final RegistryObject<Block> MACHINE_CRACKER_PART = BLOCKS.register("machine_catalytic_cracker_part",
            () -> new CrackerPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_CRACKER_ITEM = ITEMS.register("machine_catalytic_cracker",
            () -> new BlockItem(MACHINE_CRACKER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<CrackerEntity>> MACHINE_CRACKER_ENTITY = BLOCK_ENTITIES.register("machine_catalytic_cracker",
            () -> BlockEntityType.Builder.of(CrackerEntity::new, MACHINE_CRACKER.get()).build(null));
    public static final RegistryObject<BlockEntityType<CrackerPartEntity>> MACHINE_CRACKER_PORT_ENTITY = BLOCK_ENTITIES.register("machine_catalytic_cracker_port",
            () -> BlockEntityType.Builder.of(CrackerPartEntity::new, MACHINE_CRACKER_PART.get()).build(null));

    public static final RegistryObject<RecipeSerializer<CrackingRecipe>> CRACKING_SERIALIZER = RECIPE_SERIALIZERS.register("cracking",
            CrackingRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<CrackingRecipe>> CRACKING_TYPE = RECIPE_TYPES.register("cracking",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:cracking"; }
            });

    private static boolean registered;

    private CrackerRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        RECIPE_TYPES.register(modBus);
        modBus.addListener(CrackerRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_CRACKER_ITEM);
    }
}
