package com.hbm.port.block.machines3;

import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.material.circuit.CircuitRegistration;
import com.hbm.port.material.circuit.CircuitType;
import java.util.function.Consumer;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Machines3Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "hbm");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "hbm");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "hbm");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "hbm");
    public static final RegistryObject<Block> MILL = machine("machine_rockmill", 5, 100);
    public static final RegistryObject<Block> CASTER = machine("machine_strand_caster", 5, 10);
    public static final RegistryObject<Block> THRESHER = machine("machine_thresher", 5, 10);
    public static final RegistryObject<Block> INTAKE = machine("machine_intake", 10, 20);
    public static final RegistryObject<Block> VENDING = machine("vending_machine", 5, 10);
    public static final RegistryObject<Block> PREHEATER = BLOCKS.register("press_preheater", () -> new Block(properties(5, 10)));
    static { ITEMS.register("press_preheater", () -> new BlockItem(PREHEATER.get(), new Item.Properties())); }
    public static final RegistryObject<BlockEntityType<MachineEntity>> ENTITY = ENTITIES.register("machines3", () ->
            BlockEntityType.Builder.of(MachineEntity::new, MILL.get(), CASTER.get(), THRESHER.get(), INTAKE.get(), VENDING.get()).build(null));
    public static final RegistryObject<MenuType<MachineMenu>> MENU = MENUS.register("machines3", () -> IForgeMenuType.create(MachineMenu::new));
    private static boolean registered;

    private static BlockBehaviour.Properties properties(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> machine(String name, float hardness, float resistance) {
        RegistryObject<Block> block = BLOCKS.register(name, () -> new MachineBlock(properties(hardness, resistance).noOcclusion()));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()) {
            @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
                consumer.accept(MachineRenderer.itemExtensions());
            }
        });
        return block;
    }

    static Item item(String name) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(name.contains(":") ? name : "hbm:" + name));
    }

    public static AnvilConstructionRecipe thresherRecipe() {
        return new AnvilConstructionRecipe(new AnvilIngredient[]{AnvilIngredient.tag("forge:plates/steel", 8),
                AnvilIngredient.tag("forge:ingots/iron", 12), AnvilIngredient.tag("forge:ingots/copper", 2),
                new AnvilIngredient(new ItemStack(CircuitRegistration.item(CircuitType.VACUUM_TUBE)))},
                new AnvilOutput(new ItemStack(THRESHER.get()))).setTier(2);
    }

    public static final ResourceLocation STRAND_RECIPE = new ResourceLocation("hbm", "assembly/machine_strand_caster");

    private static Ingredient tag(String id) {
        return Ingredient.of(TagKey.create(Registries.ITEM, new ResourceLocation(id)));
    }

    public static AssemblyRecipe strandRecipe() {
        return new AssemblyRecipe(STRAND_RECIPE, NonNullList.of(Ingredient.EMPTY, Ingredient.of(item("ingot_firebrick")),
                tag("forge:plates/cast_steel"), tag("forge:plates/welded/copper"), tag("forge:shells/steel"), tag("hbm:machines3_concrete")),
                new int[]{16, 6, 2, 2, 8}, new ItemStack(CASTER.get()), 200, 100, null, null);
    }

    @SubscribeEvent public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
    }

    @SubscribeEvent public static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        for (RegistryObject<Block> block : BLOCKS.getEntries()) event.accept(block.get());
        ItemStack snacks = new ItemStack(VENDING.get());
        snacks.getOrCreateTagElement("BlockStateTag").putString("snacks", "true");
        event.accept(snacks);
    }
}
