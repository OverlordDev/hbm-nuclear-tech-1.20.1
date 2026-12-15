package com.hbm.port.block.machines5;

import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
public final class Machines5Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "hbm");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "hbm");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "hbm");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "hbm");
    public static final RegistryObject<Block> LARGE = add("machine_tower_large", 4, 13, 5, 10);
    public static final RegistryObject<Block> SMALL = add("machine_tower_small", 2, 19, 5, 10);
    public static final RegistryObject<Block> VACUUM = add("machine_vacuum_distill", 1, 9, 5, 20);
    public static final RegistryObject<Block> SPACER = add("fraction_spacer", 1, 1, 5, 10);
    public static final RegistryObject<Block> GEO = add("machine_hephaestus", 1, 12, 10, 10);
    static final RegistryObject<BlockEntityType<MachineEntity>> ENTITY = ENTITIES.register("machines5", () ->
            BlockEntityType.Builder.of(MachineEntity::new, LARGE.get(), SMALL.get(), VACUUM.get(), SPACER.get(), GEO.get()).build(null));
    static final RegistryObject<BlockEntityType<MachinePort>> PORT = ENTITIES.register("machines5_port", () ->
            BlockEntityType.Builder.of(MachinePort::new, LARGE.get(), SMALL.get(), VACUUM.get(), GEO.get()).build(null));
    static final RegistryObject<MenuType<VacuumMenu>> MENU = MENUS.register("machine_vacuum_distill", () -> IForgeMenuType.create(VacuumMenu::new));
    private static boolean registered;

    private static RegistryObject<Block> add(String id, int radius, int height, int hardness, int resistance) {
        RegistryObject<Block> block = BLOCKS.register(id, () -> new MachineBlock(id.replace("machine_", ""), radius, height, hardness, resistance));
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()) {
            @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
                consumer.accept(MachineRenderer.itemExtensions());
            }
        });
        return block;
    }

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(Machines5Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) BLOCKS.getEntries().forEach(b -> event.accept(b.get()));
    }

    private static AnvilIngredient input(String name, int count) {
        var id = new ResourceLocation(name.contains(":") ? name : "hbm:" + name);
        return new AnvilIngredient(new ItemStack(ForgeRegistries.ITEMS.getValue(id)), count);
    }

    public static void appendTowers(List<AnvilConstructionRecipe> recipes) {
        recipes.add(new AnvilConstructionRecipe(new AnvilIngredient[]{input("brick_concrete", 64),
                input("minecraft:iron_bars", 128), input("machine_condenser", 4)}, new AnvilOutput(new ItemStack(SMALL.get()))).setTier(3));
        recipes.add(new AnvilConstructionRecipe(new AnvilIngredient[]{input("concrete_smooth", 128), input("steel_scaffold", 32),
                input("machine_condenser", 16), input("pipes_steel", 8)}, new AnvilOutput(new ItemStack(LARGE.get()))).setTier(4));
    }
}
