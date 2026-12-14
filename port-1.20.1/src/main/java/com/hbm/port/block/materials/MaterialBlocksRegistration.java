package com.hbm.port.block.materials;

import com.hbm.port.HbmPort;
import com.hbm.port.radiation.source.HazardBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MaterialBlocksRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static boolean registered;

    static {
        add("actinium", () -> new HazardBlock(metal(10)));
        add("australium", () -> new Block(metal(10).sound(SoundType.STONE)));
        add("bakelite", () -> new Block(Properties.of().strength(3, 5).sound(SoundType.STONE).requiresCorrectToolForDrops()));
        add("boron", () -> new Block(metal(10)));
        add("cadmium", () -> new Block(metal(90)));
        add("cdalloy", () -> new Block(metal(70)));
        add("coke", CokeBlock::new);
        add("coke_lignite", CokeBlock::new);
        add("coke_petroleum", CokeBlock::new);
        add("combine_steel", () -> new Block(metal(600)));
        add("desh", () -> new Block(metal(300)));
        add("dineutronium", () -> new Block(metal(60000)));
        add("dura_steel", () -> new Block(metal(200)));
        add("euphemium", () -> new Block(metal(60000)));
        add("euphemium_cluster", () -> new RotatedPillarBlock(metal(60000).sound(SoundType.STONE)));
        add("fiberglass", () -> new RotatedPillarBlock(Properties.of().strength(5, 15).sound(SoundType.WOOL)));
        add("insulator", () -> new RotatedPillarBlock(Properties.of().strength(5, 10).sound(SoundType.WOOL)));
        add("lanthanium", () -> new Block(metal(10)));
    }

    private MaterialBlocksRegistration() { }

    private static Properties metal(float resistance) {
        return Properties.of().strength(5, resistance).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static void add(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register("block_" + name, factory);
        ITEMS.register("block_" + name, () -> {
            if (block.get() instanceof CokeBlock) return new BlockItem(block.get(), new Item.Properties()) {
                @Override
                public int getBurnTime(ItemStack stack, RecipeType<?> recipeType) {
                    return 200 * 160;
                }
            };
            Rarity rarity = switch (name) {
                case "australium" -> Rarity.UNCOMMON;
                case "euphemium", "euphemium_cluster" -> Rarity.EPIC;
                default -> Rarity.COMMON;
            };
            return new BlockItem(block.get(), new Item.Properties().rarity(rarity));
        });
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
        bus.addListener(MaterialBlocksRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) ITEMS.getEntries().forEach(event::accept);
    }

    private static final class CokeBlock extends Block {
        private CokeBlock() {
            super(metal(10));
        }

        @Override
        public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
            return 5;
        }

        @Override
        public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
            return 10;
        }
    }
}
