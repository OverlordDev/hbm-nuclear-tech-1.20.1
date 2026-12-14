package com.hbm.port.block.geology;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolActions;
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
public final class GeologyRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static boolean registered;

    static {
        for (String metal : List.of("aluminium", "copper", "iron", "titanium")) {
            add("cluster_" + metal, 5, 15);
        }
        for (String name : List.of("cluster_depth_iron", "cluster_depth_titanium", "cluster_depth_tungsten",
                "depth_brick", "depth_nether_brick", "depth_nether_tiles", "depth_tiles")) {
            add(name, -1, 10);
        }
        add("depth_dnt", -1, 60000);
        add("block_meteor_treasure", 15, 360);

        // ItemPoolsSingle rewards absent from the port. Only the dropped forms are needed here.
        for (String name : List.of("ingot_starmetal", "gem_alexandrite", "crate_can")) {
            ITEMS.register(name, () -> new Item(new Item.Properties()));
        }
        ITEMS.register("scrumpy", () -> new Item(new Item.Properties().durability(1)));
        for (String name : List.of("blueprint_folder_discover", "serum", "heart_piece")) {
            ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(1)));
        }
    }

    private GeologyRegistration() { }

    private static void add(String name, float hardness, float resistance) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> {
            var properties = BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE);
            // As in DepthRegistration, no IDepthRockTool exists to grant the 1/50 exception yet.
            if (hardness < 0) return new Block(properties) {
                @Override
                public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.translatable("trait.tile.depth").withStyle(ChatFormatting.YELLOW));
                }
            };
            return new Block(properties.requiresCorrectToolForDrops()) {
                // The shared vanilla pickaxe tag is merge-owned. Material.rock had no extra tier gate.
                @Override
                public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
                    return player.getMainHandItem().canPerformAction(ToolActions.PICKAXE_DIG);
                }
            };
        });
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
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
        bus.addListener(GeologyRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            BLOCKS.getEntries().forEach(block -> event.accept(block.get().asItem()));
        }
    }
}
