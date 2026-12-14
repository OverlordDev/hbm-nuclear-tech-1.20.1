package com.hbm.port.block.glass;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GlassBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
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
public final class GlassRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static boolean registered;

    public static final RegistryObject<Block> ASH = add("glass_ash", 3F, 0);
    public static final RegistryObject<Block> BORON = add("glass_boron", 0.3F, 0);
    public static final RegistryObject<Block> LEAD = add("glass_lead", 0.3F, 0);
    public static final RegistryObject<Block> POLARIZED = add("glass_polarized", 0.3F, 0);
    public static final RegistryObject<Block> POLONIUM = add("glass_polonium", 0.3F, 5);
    public static final RegistryObject<Block> QUARTZ = add("glass_quartz", QuartzGlass::new);
    public static final RegistryObject<Block> TRINITITE = add("glass_trinitite", 0.3F, 5);
    public static final RegistryObject<Block> URANIUM = add("glass_uranium", 0.3F, 5);

    private GlassRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(GlassRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) ITEMS.getEntries().forEach(event::accept);
    }

    private static RegistryObject<Block> add(String name, float hardness, int light) {
        return add(name, () -> new GlassBlock(BlockBehaviour.Properties.copy(Blocks.GLASS)
                .strength(hardness).sound(SoundType.GLASS).lightLevel(state -> light)));
    }

    private static RegistryObject<Block> add(String name, java.util.function.Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static final class QuartzGlass extends GlassBlock {
        QuartzGlass() {
            super(Properties.copy(Blocks.GLASS).mapColor(MapColor.ICE).strength(1F, 40F).sound(SoundType.GLASS));
        }

        // Legacy setResistance stored three times the argument and explosions read one fifth.
        @Override
        public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
            return getExplosionResistance() * 3F / 5F;
        }
    }
}
