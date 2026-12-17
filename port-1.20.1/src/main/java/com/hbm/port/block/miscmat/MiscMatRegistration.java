package com.hbm.port.block.miscmat;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.crate.CrateRegistration;
import com.hbm.port.fluid.container.FluidContainer;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.material.Components;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Port of ten 1.7.10 blocks: {@code ancient_scrap}, {@code block_electrical_scrap},
 * {@code block_scrap}, {@code block_slag}, {@code block_meteor_molten}, {@code block_cap},
 * {@code safe}, {@code lox_barrel}, {@code taint_barrel} and {@code vitrified_barrel}.
 * Metadata variants use their own ids: metadata 0 keeps the unsuffixed id, the others append the
 * lowercase enum name ({@code block_cap_quantum}, ..., {@code block_slag_broken}).
 */
public final class MiscMatRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<LootItemFunctionType> LOOT_FUNCTIONS = DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, HbmPort.MOD_ID);

    static final RegistryObject<LootItemFunctionType> CAP_COUNT = LOOT_FUNCTIONS.register("cap_count",
            () -> new LootItemFunctionType(new CapCountFunction.FunctionSerializer()));

    /** {@code BlockCap.EnumCapBlock} order: NUKA is metadata 0 and keeps the bare {@code block_cap} id. */
    static final String[] CAP_IDS = {"block_cap", "block_cap_quantum", "block_cap_sparkle", "block_cap_rad",
            "block_cap_korl", "block_cap_fritz"};
    static final String[] CAP_ITEMS = {"cap_nuka", "cap_quantum", "cap_sparkle", "cap_rad", "cap_korl", "cap_fritz"};

    static final RegistryObject<RecipeSerializer<SafeRecipe>> SAFE_UPGRADE = RECIPES.register("safe_upgrade",
            () -> new SimpleCraftingRecipeSerializer<>(SafeRecipe::new));
    static final RegistryObject<EntityType<PrimedBarrel>> PRIMED = ENTITIES.register("primed_barrel",
            () -> EntityType.Builder.<PrimedBarrel>of(PrimedBarrel::new, MobCategory.MISC).sized(0.98F, 0.98F).build("hbm:primed_barrel"));

    public static final RegistryObject<Block> ANCIENT_SCRAP = add("ancient_scrap", AncientScrap::new);
    public static final RegistryObject<Block> BLOCK_SCRAP = add("block_scrap",
            () -> new FallingBlock(Properties.of().strength(2.5F, 5F).sound(SoundType.GRAVEL)));
    public static final RegistryObject<Block> BLOCK_ELECTRICAL_SCRAP = add("block_electrical_scrap",
            () -> new FallingBlock(solid(2.5F, 5F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> BLOCK_SLAG = add("block_slag", () -> new Block(solid(2F, 0F)));
    public static final RegistryObject<Block> BLOCK_SLAG_BROKEN = add("block_slag_broken", () -> new Block(solid(2F, 0F)));
    public static final RegistryObject<Block> BLOCK_METEOR_MOLTEN = add("block_meteor_molten", MoltenMeteor::new);
    public static final RegistryObject<Block> BLOCK_CAP = add(CAP_IDS[0], () -> new Block(solid(5F, 10F)));
    public static final RegistryObject<Block> BLOCK_CAP_QUANTUM = add(CAP_IDS[1], () -> new Block(solid(5F, 10F)));
    public static final RegistryObject<Block> BLOCK_CAP_SPARKLE = add(CAP_IDS[2], () -> new Block(solid(5F, 10F)));
    public static final RegistryObject<Block> BLOCK_CAP_RAD = add(CAP_IDS[3], () -> new Block(solid(5F, 10F)));
    public static final RegistryObject<Block> BLOCK_CAP_KORL = add(CAP_IDS[4], () -> new Block(solid(5F, 10F)));
    public static final RegistryObject<Block> BLOCK_CAP_FRITZ = add(CAP_IDS[5], () -> new Block(solid(5F, 10F)));
    public static final RegistryObject<Block> SAFE = add("safe", () -> CrateRegistration.safe(solid(7.5F, 10000F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> LOX_BARREL = add("lox_barrel", () -> new MiscBarrel(MiscBarrel.Kind.LOX));
    public static final RegistryObject<Block> TAINT_BARREL = add("taint_barrel", () -> new MiscBarrel(MiscBarrel.Kind.TAINT));
    public static final RegistryObject<Block> VITRIFIED_BARREL = add("vitrified_barrel", () -> new MiscBarrel(MiscBarrel.Kind.VITRIFIED));

    public static final RegistryObject<Block> RED_BARREL = add("red_barrel", () -> new MiscBarrel(MiscBarrel.Kind.RED));
    public static final RegistryObject<Block> PINK_BARREL = add("pink_barrel", () -> new MiscBarrel(MiscBarrel.Kind.PINK));
    public static final RegistryObject<Block> YELLOW_BARREL = add("yellow_barrel", () -> new MiscBarrel(MiscBarrel.Kind.YELLOW));

    private static boolean registered;

    private MiscMatRegistration() { }

    static Properties solid(float hardness, float resistance) {
        return Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> add(String id, Supplier<Block> create) {
        RegistryObject<Block> block = BLOCKS.register(id, create);
        ITEMS.register(id, () -> switch (id) {
            case "safe" -> CrateRegistration.storageItem(block.get());
            case "block_scrap" -> new BlockItem(block.get(), new Item.Properties()) {
                @Override public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> type) { return 400; }
            };
            case "lox_barrel", "taint_barrel", "red_barrel", "pink_barrel" -> new BlockItem(block.get(), new Item.Properties()) {
                @Override public void appendHoverText(ItemStack stack, @Nullable net.minecraft.world.level.Level level,
                        List<Component> tooltip, TooltipFlag flag) {
                    tooltip.add(Component.literal("Static fluid barrel"));
                }
            };
            default -> new BlockItem(block.get(), new Item.Properties());
        });
        return block;
    }


    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        RECIPES.register(bus);
        LOOT_FUNCTIONS.register(bus);
        bus.addListener(MiscMatRegistration::creative);
        bus.addListener(MiscMatRegistration::commonSetup);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        for (RegistryObject<Block> entry : BLOCKS.getEntries()) {
            boolean functional = entry == SAFE || entry.get() instanceof MiscBarrel;
            if (event.getTabKey() == (functional ? CreativeModeTabs.FUNCTIONAL_BLOCKS : CreativeModeTabs.BUILDING_BLOCKS)) {
                event.accept(entry.get());
            }
        }
    }

    /** {@code FluidContainerRegistry}: the LOX barrel is the full container for 10,000 mB OXYGEN, tank_steel the empty one. */
    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            FluidContainerRegistry.register(new FluidContainer(
                    new ItemStack(LOX_BARREL.get()), new ItemStack(Components.TANK_STEEL.get()), HbmFluids.OXYGEN, 10000));
            FluidContainerRegistry.register(new FluidContainer(
                    new ItemStack(RED_BARREL.get()), new ItemStack(Components.TANK_STEEL.get()), HbmFluids.DIESEL, 10000));
            FluidContainerRegistry.register(new FluidContainer(
                    new ItemStack(PINK_BARREL.get()), new ItemStack(Components.TANK_STEEL.get()), HbmFluids.KEROSENE, 10000));
        });
    }
}
