package com.hbm.port.block.decopipes;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.util.ForgeSoundType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DecoPipesRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final SoundType GRATE = new ForgeSoundType(0.5F, 1.0F, SoundType.STONE::getBreakSound,
            () -> HbmSounds.get("step.metalBlock"), SoundType.STONE::getPlaceSound,
            SoundType.STONE::getHitSound, SoundType.STONE::getFallSound);
    private static boolean registered;

    private DecoPipesRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        for (String style : List.of("", "_rim", "_framed", "_quad")) {
            for (String finish : List.of("", "_rusted", "_green", "_green_rusted", "_red", "_marked")) {
                String id = "deco_pipe" + style + finish;
                var block = BLOCKS.register(id, DecoPipeBlock::new);
                ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
            }
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(DecoPipesRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) ITEMS.getEntries().forEach(event::accept);
    }

    // BlockPipe inherited full bounds. RenderPipe used rType only to select the mesh.
    static final class DecoPipeBlock extends RotatedPillarBlock {
        DecoPipeBlock() {
            super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F, 5.0F)
                    .sound(GRATE).requiresCorrectToolForDrops().noOcclusion());
        }

        @Override
        public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
            // Use the basic pickaxe requirement until the slice tag is included at merge time.
            return player.hasCorrectToolForDrops(state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                    ? state : Blocks.STONE.defaultBlockState());
        }

        @Override
        public int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
            return 0;
        }

        @Override
        public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Purely decorative"));
        }
    }
}
