package com.hbm.port.machine.powergen;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the power generation slice: the industrial combustion engine, the turbofan, their
 * invisible shells and port block entities, both GUI menus, the four piston sets and the three
 * afterburner upgrades.
 *
 * <p>Block values from {@code ModBlocks}: both machines are {@code Material.iron} with hardness 5,
 * resistance 10, the {@code block_steel} texture and pickaxe mining. The piston sets are the
 * original {@code piston_set} metadata values as separate items, stack size 1, and the afterburner
 * upgrades are the original {@code upgrade_afterburn_1..3} items of the {@code AFTERBURN} type.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited: {@link PowerGenAutoRegistration}
 * calls {@link #register(IEventBus)} from {@code FMLConstructModEvent}, and the guard makes an
 * explicit call from the merge harmless.</p>
 */
public final class PowerGenRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_combustion_engine}: Material.iron, hardness 5, resistance 10, block_steel. */
    public static final RegistryObject<Block> MACHINE_COMBUSTION_ENGINE = BLOCKS.register("machine_combustion_engine",
            () -> new CombustionEngineBlock(machine()));
    /** The 23 invisible {@code BlockDummyable} shells of the combustion engine. */
    public static final RegistryObject<Block> MACHINE_COMBUSTION_ENGINE_PART = BLOCKS.register("machine_combustion_engine_part",
            () -> new CombustionEnginePartBlock(part()));
    /** {@code ModBlocks.machine_turbofan}: Material.iron, hardness 5, resistance 10, block_steel. */
    public static final RegistryObject<Block> MACHINE_TURBOFAN = BLOCKS.register("machine_turbofan",
            () -> new TurbofanBlock(machine()));
    /** The 62 invisible {@code BlockDummyable} shells of the turbofan. */
    public static final RegistryObject<Block> MACHINE_TURBOFAN_PART = BLOCKS.register("machine_turbofan_part",
            () -> new TurbofanPartBlock(part()));

    public static final RegistryObject<Item> MACHINE_COMBUSTION_ENGINE_ITEM = ITEMS.register("machine_combustion_engine",
            () -> new Render2BlockItem(MACHINE_COMBUSTION_ENGINE.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_TURBOFAN_ITEM = ITEMS.register("machine_turbofan",
            () -> new Render2BlockItem(MACHINE_TURBOFAN.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<CombustionEngineEntity>> MACHINE_COMBUSTION_ENGINE_ENTITY = BLOCK_ENTITIES.register("machine_combustion_engine",
            () -> BlockEntityType.Builder.of(CombustionEngineEntity::new, MACHINE_COMBUSTION_ENGINE.get()).build(null));
    public static final RegistryObject<BlockEntityType<CombustionEnginePartEntity>> MACHINE_COMBUSTION_ENGINE_PART_ENTITY = BLOCK_ENTITIES.register("machine_combustion_engine_part",
            () -> BlockEntityType.Builder.of(CombustionEnginePartEntity::new, MACHINE_COMBUSTION_ENGINE_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<TurbofanEntity>> MACHINE_TURBOFAN_ENTITY = BLOCK_ENTITIES.register("machine_turbofan",
            () -> BlockEntityType.Builder.of(TurbofanEntity::new, MACHINE_TURBOFAN.get()).build(null));
    public static final RegistryObject<BlockEntityType<TurbofanPartEntity>> MACHINE_TURBOFAN_PART_ENTITY = BLOCK_ENTITIES.register("machine_turbofan_part",
            () -> BlockEntityType.Builder.of(TurbofanPartEntity::new, MACHINE_TURBOFAN_PART.get()).build(null));

    public static final RegistryObject<MenuType<CombustionEngineMenu>> MACHINE_COMBUSTION_ENGINE_MENU = MENUS.register("machine_combustion_engine",
            () -> new MenuType<>(CombustionEngineMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<TurbofanMenu>> MACHINE_TURBOFAN_MENU = MENUS.register("machine_turbofan",
            () -> new MenuType<>(TurbofanMenu::new, FeatureFlags.DEFAULT_FLAGS));

    /** {@code ModItems.piston_set} with {@code EnumPistonType.STEEL}, stack size 1. */
    public static final RegistryObject<Item> PISTON_SET_STEEL = piston("piston_set_steel", ItemPistonSet.PistonType.STEEL);
    public static final RegistryObject<Item> PISTON_SET_DURA = piston("piston_set_dura", ItemPistonSet.PistonType.DURA);
    public static final RegistryObject<Item> PISTON_SET_DESH = piston("piston_set_desh", ItemPistonSet.PistonType.DESH);
    public static final RegistryObject<Item> PISTON_SET_STARMETAL = piston("piston_set_starmetal", ItemPistonSet.PistonType.STARMETAL);

    /** {@code ModItems.upgrade_afterburn_1..3}: {@code UpgradeType.AFTERBURN}, tiers 1..3. */
    public static final RegistryObject<Item> UPGRADE_AFTERBURN_1 = upgrade("upgrade_afterburn_1", 1);
    public static final RegistryObject<Item> UPGRADE_AFTERBURN_2 = upgrade("upgrade_afterburn_2", 2);
    public static final RegistryObject<Item> UPGRADE_AFTERBURN_3 = upgrade("upgrade_afterburn_3", 3);

    private static boolean registered;

    private PowerGenRegistration() { }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties part() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                .noOcclusion().noLootTable().requiresCorrectToolForDrops();
    }

    private static RegistryObject<Item> piston(String name, ItemPistonSet.PistonType type) {
        return ITEMS.register(name, () -> new ItemPistonSet(new Item.Properties().stacksTo(1), type));
    }

    private static RegistryObject<Item> upgrade(String name, int tier) {
        return ITEMS.register(name, () -> new MachineUpgradeItem(new Item.Properties(), UpgradeType.AFTERBURN, tier));
    }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(PowerGenRegistration::addCreativeItems);
    }

    public static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_COMBUSTION_ENGINE_ITEM);
            event.accept(MACHINE_TURBOFAN_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(PISTON_SET_STEEL);
            event.accept(PISTON_SET_DURA);
            event.accept(PISTON_SET_DESH);
            event.accept(PISTON_SET_STARMETAL);
            event.accept(UPGRADE_AFTERBURN_1);
            event.accept(UPGRADE_AFTERBURN_2);
            event.accept(UPGRADE_AFTERBURN_3);
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
