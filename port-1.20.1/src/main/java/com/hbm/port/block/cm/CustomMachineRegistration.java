package com.hbm.port.block.cm;

import com.hbm.port.HbmPort;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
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

/**
 * Registration of the eight original custom-machine component blocks ({@code ModBlocks.java}
 * lines 1979-1986, {@code register} lines 3356-3363): {@code cm_block}, {@code cm_sheet},
 * {@code cm_engine}, {@code cm_tank}, {@code cm_circuit}, {@code cm_port}, {@code cm_flux} and
 * {@code cm_heat}.
 *
 * <p>All eight are {@code Material.iron}, hardness 5.0F, resistance 10.0F, no light, no harvest
 * level override, no explicit step sound (legacy default stone) and sit in the machines tab.
 * Because 1.20.1 has no item metadata subtypes, each enum metadata value of the six
 * {@code BlockCM}/{@code BlockCMGlass}/{@code BlockCMPort} blocks becomes its own block and item
 * id: metadata 0 keeps the original unsuffixed id, the remaining values append the lower-case
 * enum name ({@code _alloy}, {@code _desh}, {@code _tcalloy}, {@code _copper},
 * {@code _red_copper}, {@code _gold}, {@code _schrabidium}, {@code _bismuth}).</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the
 * required {@link #register(IEventBus)} entry point; the guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CustomMachineRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    public static final Map<String, RegistryObject<Block>> BLOCKS_BY_ID = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> ITEMS_BY_ID = new LinkedHashMap<>();

    public static final RegistryObject<Block> CM_BLOCK = add("cm_block", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_BLOCK_ALLOY = add("cm_block_alloy", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_BLOCK_DESH = add("cm_block_desh", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_BLOCK_TCALLOY = add("cm_block_tcalloy", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_SHEET = add("cm_sheet", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_SHEET_ALLOY = add("cm_sheet_alloy", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_SHEET_DESH = add("cm_sheet_desh", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_SHEET_TCALLOY = add("cm_sheet_tcalloy", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_ENGINE = add("cm_engine", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_ENGINE_DESH = add("cm_engine_desh", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_ENGINE_BISMUTH = add("cm_engine_bismuth", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_TANK = add("cm_tank", () -> new CmTankBlock(cube().noOcclusion()));
    public static final RegistryObject<Block> CM_TANK_ALLOY = add("cm_tank_alloy", () -> new CmTankBlock(cube().noOcclusion()));
    public static final RegistryObject<Block> CM_TANK_DESH = add("cm_tank_desh", () -> new CmTankBlock(cube().noOcclusion()));
    public static final RegistryObject<Block> CM_TANK_TCALLOY = add("cm_tank_tcalloy", () -> new CmTankBlock(cube().noOcclusion()));
    public static final RegistryObject<Block> CM_CIRCUIT = add("cm_circuit", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_CIRCUIT_COPPER = add("cm_circuit_copper", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_CIRCUIT_RED_COPPER = add("cm_circuit_red_copper", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_CIRCUIT_GOLD = add("cm_circuit_gold", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_CIRCUIT_SCHRABIDIUM = add("cm_circuit_schrabidium", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_PORT = add("cm_port", () -> new CmPortBlock(cube()));
    public static final RegistryObject<Block> CM_PORT_ALLOY = add("cm_port_alloy", () -> new CmPortBlock(cube()));
    public static final RegistryObject<Block> CM_PORT_DESH = add("cm_port_desh", () -> new CmPortBlock(cube()));
    public static final RegistryObject<Block> CM_PORT_TCALLOY = add("cm_port_tcalloy", () -> new CmPortBlock(cube()));
    public static final RegistryObject<Block> CM_FLUX = add("cm_flux", () -> new Block(cube()));
    public static final RegistryObject<Block> CM_HEAT = add("cm_heat", () -> new Block(cube()));

    public static final RegistryObject<BlockEntityType<CmPortEntity>> CM_PORT_ENTITY = TYPES.register("cm_port",
            () -> BlockEntityType.Builder.of(CmPortEntity::new,
                    CM_PORT.get(), CM_PORT_ALLOY.get(), CM_PORT_DESH.get(), CM_PORT_TCALLOY.get()).build(null));

    /** Test scaffolding for {@link CustomMachineGameTests}; no item, no loot, no creative entry. */
    public static final RegistryObject<Block> CM_TEST_CORE = BLOCKS.register("cm_test_core",
            () -> new CmTestCore.CoreBlock(BlockBehaviour.Properties.of().strength(1.0F).noLootTable()));
    public static final RegistryObject<BlockEntityType<CmTestCore.CoreEntity>> CM_TEST_CORE_ENTITY = TYPES.register("cm_test_core",
            () -> BlockEntityType.Builder.of(CmTestCore.CoreEntity::new, CM_TEST_CORE.get()).build(null));

    private static boolean registered;

    private CustomMachineRegistration() { }

    private static BlockBehaviour.Properties cube() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> add(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        BLOCKS_BY_ID.put(id, block);
        ITEMS_BY_ID.put(id, ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TYPES.register(modBus);
        modBus.addListener(CustomMachineRegistration::addCreativeItems);
    }

    static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (RegistryObject<Item> item : ITEMS_BY_ID.values()) event.accept(item.get());
        }
    }
}
