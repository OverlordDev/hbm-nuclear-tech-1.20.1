package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
import com.hbm.port.machine.slopperradiolysis.RtgPellets.Pellet;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.flag.FeatureFlags;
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
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the ore slopper and radiolysis chamber slice.
 *
 * <p>Block values are the original {@code ModBlocks} entries: {@code machine_ore_slopper} is
 * hardness 5 / resistance 10 with the {@code block_steel} texture and {@code machine_radiolysis} is
 * hardness 10 / resistance 10 with {@code block_steel_machine}; both use {@code Material.iron},
 * which needs a pickaxe. The invisible parts have no loot table and drop nothing, exactly like
 * {@code BlockDummyable} dummies. The bedrock ore items and the RTG pellet family are registered
 * here because they are the two machines' original inputs and outputs.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited; {@link SlopperRadiolysisAutoRegistration}
 * calls {@link #register(IEventBus)} from {@code FMLConstructModEvent} and the guard makes a later
 * explicit call harmless.</p>
 */
public final class SlopperRadiolysisRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_ore_slopper}: iron, hardness 5, resistance 10, {@code block_steel}. */
    public static final RegistryObject<Block> ORE_SLOPPER = BLOCKS.register("machine_ore_slopper",
            () -> new OreSlopperBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 83 invisible shells of the slopper; eight of them carry the port proxy entity. */
    public static final RegistryObject<Block> ORE_SLOPPER_PART = BLOCKS.register("machine_ore_slopper_part",
            () -> new OreSlopperPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    /** {@code ModBlocks.machine_radiolysis}: iron, hardness 10, resistance 10, {@code block_steel_machine}. */
    public static final RegistryObject<Block> RADIOLYSIS = BLOCKS.register("machine_radiolysis",
            () -> new RadiolysisBlock(BlockBehaviour.Properties.of().strength(10.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 26 invisible shells of the radiolysis chamber; four of them carry the port proxy entity. */
    public static final RegistryObject<Block> RADIOLYSIS_PART = BLOCKS.register("machine_radiolysis_part",
            () -> new RadiolysisPartBlock(BlockBehaviour.Properties.of().strength(10.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> ORE_SLOPPER_ITEM = ITEMS.register("machine_ore_slopper",
            () -> new Render2BlockItem(ORE_SLOPPER.get(), new Item.Properties()));
    public static final RegistryObject<Item> RADIOLYSIS_ITEM = ITEMS.register("machine_radiolysis",
            () -> new Render2BlockItem(RADIOLYSIS.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<OreSlopperEntity>> ORE_SLOPPER_ENTITY = BLOCK_ENTITIES.register("machine_ore_slopper",
            () -> BlockEntityType.Builder.of(OreSlopperEntity::new, ORE_SLOPPER.get()).build(null));
    public static final RegistryObject<BlockEntityType<OreSlopperPartEntity>> ORE_SLOPPER_PART_ENTITY = BLOCK_ENTITIES.register("machine_ore_slopper_part",
            () -> BlockEntityType.Builder.of(OreSlopperPartEntity::new, ORE_SLOPPER_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<RadiolysisEntity>> RADIOLYSIS_ENTITY = BLOCK_ENTITIES.register("machine_radiolysis",
            () -> BlockEntityType.Builder.of(RadiolysisEntity::new, RADIOLYSIS.get()).build(null));
    public static final RegistryObject<BlockEntityType<RadiolysisPartEntity>> RADIOLYSIS_PART_ENTITY = BLOCK_ENTITIES.register("machine_radiolysis_part",
            () -> BlockEntityType.Builder.of(RadiolysisPartEntity::new, RADIOLYSIS_PART.get()).build(null));

    public static final RegistryObject<MenuType<OreSlopperMenu>> ORE_SLOPPER_MENU = MENUS.register("ore_slopper",
            () -> IForgeMenuType.create(OreSlopperMenu::new));
    public static final RegistryObject<MenuType<RadiolysisMenu>> RADIOLYSIS_MENU = MENUS.register("radiolysis",
            () -> IForgeMenuType.create(RadiolysisMenu::new));

    /** {@code ModItems.bedrock_ore_base}: the slopper input, storing one double per ore type in NBT. */
    public static final RegistryObject<Item> BEDROCK_ORE_BASE = ITEMS.register("bedrock_ore_base",
            () -> new BedrockOreBaseItem(new Item.Properties()));
    /** {@code ModItems.bedrock_ore}: the slopper output, BASE grade only in this slice. */
    public static final RegistryObject<Item> BEDROCK_ORE = ITEMS.register("bedrock_ore",
            () -> new BedrockOreItem(new Item.Properties()));
    /** {@code ModItems.pellet_rtg_depleted}: the six decay products, selected by stack tag. */
    public static final RegistryObject<Item> PELLET_RTG_DEPLETED = ITEMS.register("pellet_rtg_depleted",
            () -> new RtgPelletDepletedItem(new Item.Properties()));

    /** The ten original RTG pellets, in {@code ModItems} order. */
    public static final Map<Pellet, RegistryObject<Item>> RTG_PELLETS = new LinkedHashMap<>();

    static {
        for (Pellet pellet : Pellet.values()) {
            RTG_PELLETS.put(pellet, ITEMS.register(pellet.id,
                    () -> new RtgPelletItem(new Item.Properties().stacksTo(1), pellet.heat, pellet.heatNoDecay, pellet.decay, pellet.lifespan())));
        }
    }

    private static boolean registered;

    private SlopperRadiolysisRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(SlopperRadiolysisRegistration::addCreativeItems);
        modBus.addListener(SlopperRadiolysisRegistration::clientSetup);
    }

    /** The original pellet item of one flavour, for tests and future machine ports. */
    public static Item pellet(Pellet pellet) {
        return RTG_PELLETS.get(pellet).get();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ORE_SLOPPER_ITEM);
            event.accept(RADIOLYSIS_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(BEDROCK_ORE_BASE);
            event.accept(BEDROCK_ORE);
            RTG_PELLETS.values().forEach(event::accept);
            event.accept(PELLET_RTG_DEPLETED);
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(SlopperRadiolysisClient::registerScreens);
    }
}
