package com.hbm.port.block.deco6;

import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.NoSpawnBlock;
import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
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
public final class Deco6Registration {
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    static final RegistryObject<Block> ROOF = block("deco_asbestos", () -> new BlockOutgas(true));
    static final RegistryObject<Block> BRICK = block("brick_asbestos", () -> new BlockOutgas(false));
    static final RegistryObject<Block> TOP = block("pole_top", () -> new Block(open(15)));
    static final RegistryObject<Block> DISH = block("pole_satellite_receiver", SatelliteDish::new);
    static final RegistryObject<Block> LIGHT = block("deco_emitter", BlockEmitter::new);
    static final RegistryObject<Block> PARTICLES = block("part_emitter", PartEmitter::new);
    static final RegistryObject<BlockEntityType<EmitterEntity>> LIGHT_TYPE = type(LIGHT);
    static final RegistryObject<BlockEntityType<EmitterEntity>> PARTICLE_TYPE = type(PARTICLES);
    private static boolean registered;

    static {
        for (String suffix : List.of("", "_machine_stripe", "_indigo", "_purple", "_pink", "_hazard", "_sand", "_bronze")) {
            block("concrete_colored_ext" + suffix, BlockConcreteColoredExt::new);
        }
    }

    private Deco6Registration() { }

    public static void appendRecipes(List<AnvilConstructionRecipe> recipes) {
        recipes.add(new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(ROOF.get()), 4),
                new AnvilOutput[] {output("ingot_asbestos", 1, 1)}).setTier(1));
        recipes.add(new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(TOP.get()), 1), new AnvilOutput[] {
                output("ingot_tungsten", 3, 1), output("ingot_red_copper", 1, 1), output("ingot_beryllium", 2, 1),
                output("ingot_beryllium", 1, .5F)}).setTier(2));
        recipes.add(new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(DISH.get()), 1), new AnvilOutput[] {
                output("ingot_steel", 3, 1), output("ingot_steel", 2, .5F), output("circuit_vacuum_tube", 1, .5F),
                output("wire_fine_red_copper", 1, 1)}).setTier(2));
    }

    private static AnvilOutput output(String id, int count, float chance) {
        return new AnvilOutput(new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id)), count), chance);
    }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener(Deco6Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) BLOCKS.getEntries().forEach(event::accept);
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    private static RegistryObject<BlockEntityType<EmitterEntity>> type(RegistryObject<Block> block) {
        return TYPES.register(block.getId().getPath(), () -> BlockEntityType.Builder.of(EmitterEntity::new, block.get()).build(null));
    }

    static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    static BlockBehaviour.Properties open(float resistance) {
        return stone(5, resistance).noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false);
    }
}

final class BlockConcreteColoredExt extends NoSpawnBlock {
    BlockConcreteColoredExt() { super(Deco6Registration.stone(15, 140)); }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tile.nospawn").withStyle(ChatFormatting.RED));
        // ItemBlockBlastInfo displayed legacy setResistance(x) * 3 / 5.
        lines.add(Component.literal("Blast Resistance: " + getExplosionResistance() * 3F / 5F).withStyle(ChatFormatting.GOLD));
    }
}
