package com.hbm.port.energy.wiring2;

import com.hbm.port.HbmPort;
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
public final class Wiring2Registration {
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    public static final RegistryObject<Block> LARGE = pylon("large", true, false);
    public static final RegistryObject<Block> STEEL = pylon("medium_steel", false, false);
    public static final RegistryObject<Block> STEEL_T = pylon("medium_steel_transformer", false, true);
    public static final RegistryObject<Block> WOOD = pylon("medium_wood", false, false);
    public static final RegistryObject<Block> WOOD_T = pylon("medium_wood_transformer", false, true);
    public static final RegistryObject<Block> BOX = BLOCKS.register("red_cable_box", () -> new BranchCable(properties().noOcclusion().dynamicShape()));
    public static final RegistryObject<Block> CLASSIC = BLOCKS.register("red_cable_classic", () -> new BranchCable(properties().noOcclusion().dynamicShape()));
    public static final RegistryObject<Block> COATED = BLOCKS.register("red_wire_coated", () -> new DistributionBlock(properties()));
    public static final RegistryObject<Block> GAUGE = BLOCKS.register("red_cable_gauge", () -> new DistributionBlock.Gauge(properties()));
    public static final RegistryObject<Block> PAINT = BLOCKS.register("red_cable_paintable", () -> new DistributionBlock.Paint(properties()));
    static final RegistryObject<BlockEntityType<Pylon.Entity>> PYLON = TYPES.register("wiring2_pylon", () ->
            BlockEntityType.Builder.of(Pylon.Entity::new, LARGE.get(), STEEL.get(), STEEL_T.get(), WOOD.get(), WOOD_T.get()).build(null));
    static final RegistryObject<BlockEntityType<DistributionEntity>> CABLE = TYPES.register("wiring2_cable", () ->
            BlockEntityType.Builder.of(DistributionEntity::create, BOX.get(), CLASSIC.get(), COATED.get(), GAUGE.get(), PAINT.get()).build(null));
    private static boolean registered;

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().strength(5, 10).sound(SoundType.STONE);
    }

    private static RegistryObject<Block> pylon(String name, boolean large, boolean transformer) {
        return BLOCKS.register("red_pylon_" + name, () -> new Pylon(properties().noOcclusion(), large, transformer));
    }

    @SubscribeEvent public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.getEntries().forEach(b -> ITEMS.register(b.getId().getPath(), () -> new BlockItem(b.get(), new Item.Properties())));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener(Wiring2Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        BLOCKS.getEntries().forEach(b -> event.accept(b.get()));
        for (int size = 1; size <= 4; size++) event.accept(box(size, 1));
    }

    static ItemStack box(int size, int count) {
        ItemStack stack = new ItemStack(BOX.get(), count);
        if (size != 0) stack.getOrCreateTagElement("BlockStateTag").putString("size", Integer.toString(size));
        return stack;
    }

    private static ItemStack stack(String name, int count) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, name)), count);
    }

    public static void appendRecipes(List<AnvilConstructionRecipe> recipes) {
        recipes.add(new AnvilConstructionRecipe(new AnvilIngredient[] {AnvilIngredient.tag("hbm:machines3_concrete", 2),
                new AnvilIngredient(stack("steel_scaffold", 8)), new AnvilIngredient(stack("plate_polymer", 8)),
                new AnvilIngredient(stack("coil_copper", 4))}, new AnvilOutput(new ItemStack(LARGE.get()))).setTier(2));
        for (int size = 0; size <= 4; size++) {
            recipes.add(new AnvilConstructionRecipe(new AnvilIngredient[] {AnvilIngredient.tag("forge:ingots/mingrade", 1),
                    new AnvilIngredient(stack("plate_polymer", 1))}, new AnvilOutput(box(size, 16))).setTier(2));
            recipes.add(new AnvilConstructionRecipe(new AnvilIngredient(box(size, 16)), new AnvilOutput[] {
                    new AnvilOutput(stack("ingot_red_copper", 1)), new AnvilOutput(stack("plate_polymer", 1))}).setTier(2));
        }
    }
}
