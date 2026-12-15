package com.hbm.port.block.pile;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.oreproc.CrystallizerRecipe;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
public final class PileRegistration {
    private static final DeferredRegister<RecipeType<?>> RECIPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    public static final RegistryObject<RecipeType<AssemblyRecipe>> ASSEMBLY = RECIPES.register("pile_assembly", () -> RecipeType.simple(new ResourceLocation("hbm", "pile_assembly")));
    static final RegistryObject<RecipeSerializer<AssemblyRecipe>> SERIALIZER = SERIALIZERS.register("pile_assembly", PileRecipe.Serializer::new);
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    static final RegistryObject<Block> GRAPHITE = BLOCKS.register("block_graphite", Graphite::new);
    static final RegistryObject<Block> BRICK = BLOCKS.register("pile_brick", PileBrick::new);
    static final RegistryObject<Block> PILE = BLOCKS.register("pile_block", PileBlock::new);
    static final RegistryObject<Block> DEVICE = BLOCKS.register("pile_device", PileDevice::new);
    static final RegistryObject<BlockEntityType<LegacyEntity>> LEGACY = TYPES.register("pile_legacy", () ->
            BlockEntityType.Builder.of(LegacyEntity::new, Channel.Kind.FUEL.block.get(), Channel.Kind.LITHIUM.block.get(),
                    Channel.Kind.SOURCE.block.get(), Channel.Kind.PLUTONIUM.block.get(), Channel.Kind.DETECTOR.block.get()).build(null));
    static final RegistryObject<BlockEntityType<PileEntity>> PART = TYPES.register("pile_block", () ->
            BlockEntityType.Builder.of(PileEntity::new, PILE.get()).build(null));
    static final RegistryObject<BlockEntityType<DeviceEntity>> MACHINE = TYPES.register("pile_device", () ->
            BlockEntityType.Builder.of(DeviceEntity::new, DEVICE.get()).build(null));
    private static boolean registered;

    static BlockBehaviour.Properties metal(float hardness) {
        return BlockBehaviour.Properties.of().strength(hardness, 10).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    static Item item(String path) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, path));
    }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        for (Channel.Kind k : Channel.Kind.values()) {
            k.block = BLOCKS.register("block_graphite_" + k.name().toLowerCase(java.util.Locale.ROOT),
                    () -> k.ticking ? new Channel.Active(k) : new Channel(k));
        }
        for (RegistryObject<Block> b : BLOCKS.getEntries()) {
            if (b != DEVICE) ITEMS.register(b.getId().getPath(), () -> new BlockItem(b.get(), new Item.Properties()));
        }
        for (int i = 0; i < 3; i++) {
            int type = i;
            ITEMS.register(PileDevice.ids.get(i), () -> new PileDevice.DeviceItem(type));
        }
        for (String rod : List.of("uranium", "pu239", "plutonium", "source", "boron", "lithium", "detector")) {
            ITEMS.register("pile_rod_" + rod, () -> new Item(new Item.Properties()));
        }
        for (Rod rod : Rod.values()) rod.item = ITEMS.register(rod.id(), () -> new Rod.RodItem(rod));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        RECIPES.register(bus);
        SERIALIZERS.register(bus);
        bus.addListener(PileRegistration::creative);
    }

    public static CrystallizerRecipe graphiteRecipe() {
        return new CrystallizerRecipe(ResourceLocation.parse("hbm:crystallizer/coal_block_to_graphite"),
                Ingredient.of(Items.COAL_BLOCK), HbmFluids.PEROXIDE, 500, 1, 600, 0, new ItemStack(GRAPHITE.get()));
    }

    public static List<AnvilConstructionRecipe> anvilRecipes() {
        return List.of(rodRecipe("ra226be", Rod.RA226BE), rodRecipe("po210be", Rod.PO210BE),
                rodRecipe("zirconium", Rod.ZR), rodRecipe("uranium", Rod.NU),
                recycle("moderator", "blank", null), recycle("control_mod", "control", "nugget_bismuth"),
                recycle("rod_reasim_mod", "rod_reasim", "ingot_tcalloy"), recycle("rod_mod", "rod", "nugget_bismuth"));
    }

    private static AnvilConstructionRecipe rodRecipe(String material, Rod rod) {
        return new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(item("billet_" + material), rod == Rod.ZR ? 1 : 3)),
                new AnvilOutput(new ItemStack(rod.item.get(), rod == Rod.ZR ? 3 : 1))).setTier(2);
    }

    private static AnvilConstructionRecipe recycle(String input, String output, String extra) {
        AnvilOutput base = new AnvilOutput(new ItemStack(item("rbmk_" + output)));
        AnvilOutput graphite = new AnvilOutput(new ItemStack(GRAPHITE.get(), 4));
        return new AnvilConstructionRecipe(new AnvilIngredient(new ItemStack(item("rbmk_" + input))), extra == null
                ? new AnvilOutput[]{base, graphite} : new AnvilOutput[]{base, graphite, new AnvilOutput(new ItemStack(item(extra), 4))}).setTier(4);
    }

    private static void creative(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            e.accept(GRAPHITE.get());
            e.accept(BRICK.get());
            for (String id : PileDevice.ids) e.accept(item(id));
            for (Rod rod : Rod.values()) e.accept(rod.item.get());
        }
    }
}
