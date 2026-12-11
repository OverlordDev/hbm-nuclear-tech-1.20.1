package com.hbm.port;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(HbmPort.MOD_ID)
public class HbmPort {
    public static final String MOD_ID = "hbm";
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final RegistryObject<Item> INGOT_COPPER = ITEMS.register("ingot_copper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_COPPER = ITEMS.register("powder_copper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_RED_COPPER = ITEMS.register("ingot_red_copper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_RED_COPPER = ITEMS.register("powder_red_copper", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_STEEL = ITEMS.register("ingot_steel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_STEEL = ITEMS.register("powder_steel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_LEAD = ITEMS.register("ingot_lead", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_LEAD = ITEMS.register("powder_lead", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_ALUMINIUM = ITEMS.register("ingot_aluminium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_ALUMINIUM = ITEMS.register("powder_aluminium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CHUNK_CRYOLITE = ITEMS.register("chunk_cryolite", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_TITANIUM = ITEMS.register("ingot_titanium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_TITANIUM = ITEMS.register("powder_titanium", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> INGOT_TUNGSTEN = ITEMS.register("ingot_tungsten", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> POWDER_TUNGSTEN = ITEMS.register("powder_tungsten", () -> new Item(new Item.Properties()));

    public static final RegistryObject<Block> BLOCK_COPPER = registerMetalBlock("copper", 20.0F);
    public static final RegistryObject<Block> BLOCK_RED_COPPER = registerMetalBlock("red_copper", 25.0F);
    public static final RegistryObject<Block> BLOCK_STEEL = registerMetalBlock("steel", 50.0F);
    public static final RegistryObject<Block> BLOCK_LEAD = registerMetalBlock("lead", 50.0F);
    public static final RegistryObject<Block> BLOCK_ALUMINIUM = registerMetalBlock("aluminium", 20.0F);
    public static final RegistryObject<Block> BLOCK_TITANIUM = registerMetalBlock("titanium", 50.0F);
    public static final RegistryObject<Block> BLOCK_TUNGSTEN = registerMetalBlock("tungsten", 20.0F);


    public static final RegistryObject<Block> ORE_COPPER = registerOre("copper");
    public static final RegistryObject<Block> ORE_TITANIUM = registerOre("titanium");
    public static final RegistryObject<Block> ORE_TUNGSTEN = registerOre("tungsten");
    public static final RegistryObject<Block> ORE_LEAD = registerOre("lead");

    public static final RegistryObject<Block> ORE_ALUMINIUM = registerOre("aluminium");

    private static RegistryObject<Block> registerOre(String metal) {
        String name = "ore_" + metal;
        RegistryObject<Block> block = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of()
                .strength(5.0F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static RegistryObject<Block> registerMetalBlock(String metal, float resistance) {
        String name = "block_" + metal;
        RegistryObject<Block> block = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of()
                .strength(5.0F, resistance).sound(SoundType.METAL).requiresCorrectToolForDrops()));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    public HbmPort() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(this::addCreativeItems);
    }

    private void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(BLOCK_COPPER);
            event.accept(BLOCK_RED_COPPER);
            event.accept(BLOCK_STEEL);
            event.accept(BLOCK_LEAD);
            event.accept(BLOCK_ALUMINIUM);
            event.accept(BLOCK_TITANIUM);
            event.accept(BLOCK_TUNGSTEN);
        }
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(ORE_ALUMINIUM);
            event.accept(ORE_COPPER);
            event.accept(ORE_TITANIUM);
            event.accept(ORE_TUNGSTEN);
            event.accept(ORE_LEAD);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(INGOT_COPPER);
            event.accept(POWDER_COPPER);
            event.accept(INGOT_RED_COPPER);
            event.accept(POWDER_RED_COPPER);
            event.accept(INGOT_STEEL);
            event.accept(POWDER_STEEL);
            event.accept(INGOT_LEAD);
            event.accept(POWDER_LEAD);
            event.accept(INGOT_ALUMINIUM);
            event.accept(POWDER_ALUMINIUM);
            event.accept(CHUNK_CRYOLITE);
            event.accept(INGOT_TITANIUM);
            event.accept(POWDER_TITANIUM);
            event.accept(INGOT_TUNGSTEN);
            event.accept(POWDER_TUNGSTEN);
        }
    }
}
