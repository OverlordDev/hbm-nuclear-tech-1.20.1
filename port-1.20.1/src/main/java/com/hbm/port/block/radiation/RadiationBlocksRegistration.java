package com.hbm.port.block.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.material.waste.NuclearWasteItem;
import com.hbm.port.radiation.source.HazardBlock;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RadiationBlocksRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static boolean registered;

    public static final RegistryObject<Block> CORIUM = add("block_corium", () -> new HazardBlock(stone(100, 6000)));
    public static final RegistryObject<Block> COBBLE = add("block_corium_cobble", () -> new CoriumCobble(stone(100, 6000).randomTicks()));
    public static final RegistryObject<Block> TRINITITE_BLOCK = add("block_trinitite", () -> new HazardBlock(stone(5, 10)));
    public static final RegistryObject<Block> WASTE = add("block_waste", () -> new NuclearWasteBlock(stone(5, 10)));
    public static final RegistryObject<Block> PAINTED = add("block_waste_painted", () -> new NuclearWasteBlock(stone(5, 10)));
    public static final RegistryObject<Block> VITRIFIED = add("block_waste_vitrified", () -> new NuclearWasteBlock(stone(5, 10)));
    public static final RegistryObject<Block> CRYSTAL = add("crystal_hardened", () -> new Block(stone(15, Float.POSITIVE_INFINITY)));
    public static final RegistryObject<Block> SELLAFIELD = add("sellafield", () -> new SellafiteBlock(stone(5, 0).randomTicks()));
    public static final RegistryObject<Block> LEAVES = add("waste_leaves", WasteLeaves::new);
    public static final RegistryObject<Block> ORE = add("waste_trinitite", TrinititeOre::new);
    public static final RegistryObject<Block> RED_ORE = add("waste_trinitite_red", TrinititeOre::new);
    public static final RegistryObject<Item> TRINITITE = ITEMS.register("trinitite", () -> new NuclearWasteItem(new Item.Properties()));

    private RadiationBlocksRegistration() { }

    private static Properties stone(float hardness, float resistance) {
        return Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> add(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()) {
            @Override
            public String getDescriptionId(ItemStack stack) {
                return getBlock() instanceof SellafiteBlock ? getDescriptionId() + "." + SellafiteBlock.stage(stack)
                        : super.getDescriptionId(stack);
            }
        });
        return block;
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(RadiationBlocksRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(TRINITITE);
        if (event.getTabKey() != CreativeModeTabs.BUILDING_BLOCKS) return;
        for (RegistryObject<Block> block : BLOCKS.getEntries()) {
            if (block == SELLAFIELD) {
                for (int stage : SellafiteBlock.STAGE.getPossibleValues()) event.accept(SellafiteBlock.stack(stage));
            } else if (block != CRYSTAL) event.accept(block);
        }
    }
}
