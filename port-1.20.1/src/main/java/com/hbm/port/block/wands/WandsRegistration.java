package com.hbm.port.block.wands;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
 * Registration of the guide, the six structure/logic wand blocks with their two wand tools and
 * the floodlight plus both beam blocks.
 *
 * <p>{@code HbmPort} is merge-owned and not edited: {@link #onConstruct(FMLConstructModEvent)}
 * self-registers this slice on the mod bus for the isolated worktree, and the {@code registered}
 * guard makes an explicit merge-time {@link #register(IEventBus)} call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WandsRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> BOOK_GUIDE = BLOCKS.register("book_guide",
            () -> new GuideBlock(BlockBehaviourProps.iron(5.0F, 10.0F)));
    public static final RegistryObject<Block> WAND_AIR = BLOCKS.register("wand_air",
            () -> new WandAirBlock(BlockBehaviourProps.glass(5.0F, 10.0F)));
    public static final RegistryObject<Block> WAND_JIGSAW = BLOCKS.register("wand_jigsaw",
            () -> new WandJigsawBlock(BlockBehaviourProps.unbreakable()));
    public static final RegistryObject<Block> WAND_LOGIC = BLOCKS.register("wand_logic",
            () -> new WandLogicBlock(BlockBehaviourProps.unbreakable()));
    public static final RegistryObject<Block> WAND_LOOT = BLOCKS.register("wand_loot",
            () -> new WandLootBlock(BlockBehaviourProps.unbreakable()));
    public static final RegistryObject<Block> WAND_STRUCTURE = BLOCKS.register("wand_structure",
            () -> new WandStructureBlock(BlockBehaviourProps.unbreakable()));
    public static final RegistryObject<Block> WAND_TANDEM = BLOCKS.register("wand_tandem",
            () -> new WandTandemBlock(BlockBehaviourProps.unbreakable()));
    public static final RegistryObject<Block> FLOODLIGHT = BLOCKS.register("floodlight",
            () -> new FloodlightBlock(BlockBehaviourProps.iron(5.0F, 10.0F)));
    public static final RegistryObject<Block> FLOODLIGHT_BEAM = BLOCKS.register("floodlight_beam",
            () -> new FloodlightBeamBlock(BeamBaseBlock.beamProperties()));
    public static final RegistryObject<Block> SPOTLIGHT_BEAM = BLOCKS.register("spotlight_beam",
            () -> new SpotlightBeamBlock(BeamBaseBlock.beamProperties()));

    public static final RegistryObject<Item> BOOK_GUIDE_ITEM = blockItem("book_guide", BOOK_GUIDE);
    public static final RegistryObject<Item> WAND_AIR_ITEM = blockItem("wand_air", WAND_AIR);
    public static final RegistryObject<Item> WAND_JIGSAW_ITEM = blockItem("wand_jigsaw", WAND_JIGSAW);
    public static final RegistryObject<Item> WAND_LOGIC_ITEM = blockItem("wand_logic", WAND_LOGIC);
    public static final RegistryObject<Item> WAND_LOOT_ITEM = blockItem("wand_loot", WAND_LOOT);
    public static final RegistryObject<Item> WAND_STRUCTURE_ITEM = ITEMS.register("wand_structure",
            () -> new WandStructureItem(WAND_STRUCTURE.get(), new Item.Properties()));
    public static final RegistryObject<Item> WAND_TANDEM_ITEM = blockItem("wand_tandem", WAND_TANDEM);
    public static final RegistryObject<Item> FLOODLIGHT_ITEM = blockItem("floodlight", FLOODLIGHT);
    public static final RegistryObject<Item> FLOODLIGHT_BEAM_ITEM = blockItem("floodlight_beam", FLOODLIGHT_BEAM);
    public static final RegistryObject<Item> SPOTLIGHT_BEAM_ITEM = blockItem("spotlight_beam", SPOTLIGHT_BEAM);
    public static final RegistryObject<Item> GUIDE_BOOK_ITEM = ITEMS.register("guide_book",
            () -> new GuideBookItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WAND_K_ITEM = ITEMS.register("wand_k",
            () -> new ConstructionWandItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WAND_S_ITEM = ITEMS.register("wand_s",
            () -> new StructureWandItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<BlockEntityType<FloodlightEntity>> FLOODLIGHT_ENTITY = ENTITIES.register("floodlight",
            () -> BlockEntityType.Builder.of(FloodlightEntity::new, FLOODLIGHT.get()).build(null));
    public static final RegistryObject<BlockEntityType<FloodlightBeamEntity>> FLOODLIGHT_BEAM_ENTITY = ENTITIES.register("floodlight_beam",
            () -> BlockEntityType.Builder.of(FloodlightBeamEntity::new, FLOODLIGHT_BEAM.get()).build(null));
    public static final RegistryObject<BlockEntityType<SpotlightBeamEntity>> SPOTLIGHT_BEAM_ENTITY = ENTITIES.register("spotlight_beam",
            () -> BlockEntityType.Builder.of(SpotlightBeamEntity::new, SPOTLIGHT_BEAM.get()).build(null));
    public static final RegistryObject<BlockEntityType<WandStructureEntity>> WAND_STRUCTURE_ENTITY = ENTITIES.register("wand_structure",
            () -> BlockEntityType.Builder.of(WandStructureEntity::new, WAND_STRUCTURE.get()).build(null));
    public static final RegistryObject<BlockEntityType<WandJigsawEntity>> WAND_JIGSAW_ENTITY = ENTITIES.register("wand_jigsaw",
            () -> BlockEntityType.Builder.of(WandJigsawEntity::new, WAND_JIGSAW.get()).build(null));
    public static final RegistryObject<BlockEntityType<WandLogicEntity>> WAND_LOGIC_ENTITY = ENTITIES.register("wand_logic",
            () -> BlockEntityType.Builder.of(WandLogicEntity::new, WAND_LOGIC.get()).build(null));
    public static final RegistryObject<BlockEntityType<WandLootEntity>> WAND_LOOT_ENTITY = ENTITIES.register("wand_loot",
            () -> BlockEntityType.Builder.of(WandLootEntity::new, WAND_LOOT.get()).build(null));
    public static final RegistryObject<BlockEntityType<WandTandemEntity>> WAND_TANDEM_ENTITY = ENTITIES.register("wand_tandem",
            () -> BlockEntityType.Builder.of(WandTandemEntity::new, WAND_TANDEM.get()).build(null));

    private static boolean registered;

    private WandsRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(WandsRegistration::addCreativeItems);
    }

    private static RegistryObject<Item> blockItem(String name, RegistryObject<Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(BOOK_GUIDE_ITEM);
            event.accept(FLOODLIGHT_ITEM);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(WAND_K_ITEM);
            event.accept(WAND_S_ITEM);
            for (ItemStack stack : GuideBookItem.creativeStacks()) event.accept(stack);
        }
    }

    private static final class BlockBehaviourProps {
        private BlockBehaviourProps() { }

        static net.minecraft.world.level.block.state.BlockBehaviour.Properties iron(float hardness, float resistance) {
            return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
        }

        static net.minecraft.world.level.block.state.BlockBehaviour.Properties glass(float hardness, float resistance) {
            return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .strength(hardness, resistance).sound(SoundType.STONE).noCollission().noOcclusion();
        }

        static net.minecraft.world.level.block.state.BlockBehaviour.Properties unbreakable() {
            return net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()
                    .strength(-1.0F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
        }
    }
}
