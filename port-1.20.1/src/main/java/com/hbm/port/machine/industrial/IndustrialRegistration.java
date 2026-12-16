package com.hbm.port.machine.industrial;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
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
import net.minecraftforge.registries.RegisterEvent;

/**
 * Registration of the industrial boiler, the industrial generator memorial and the hydrotreater,
 * with their invisible shells, block entities, the hydrotreater menu and the catalytic converter.
 *
 * <p>The ids, hardness/resistance and textures are the original {@code ModBlocks} entries:
 * {@code machine_industrial_boiler} (iron, 5/10, {@code block_steel}),
 * {@code machine_industrial_generator} (iron, 5/10, {@code gold_block}),
 * {@code machine_hydrotreater} (iron, 5/10, {@code block_steel}) and the two shell blocks. The
 * catalytic converter is {@code ModItems.catalytic_converter}: stack size 1, the original
 * {@code textures/items/catalytic_converter.png}.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited; {@link IndustrialAutoRegistration}
 * feeds the same {@link #onRegister(RegisterEvent)} and creative listeners into the mod bus. The
 * guards make an explicit {@link #register(IEventBus)} call from the merge harmless, and no
 * {@code DeferredRegister} is used, so there is exactly one registration per id.</p>
 */
public final class IndustrialRegistration {
    /** {@code ModBlocks.machine_industrial_boiler}. */
    public static Block MACHINE_INDUSTRIAL_BOILER;
    /** Invisible 3 x 5 x 3 shell of the industrial boiler. */
    public static Block MACHINE_INDUSTRIAL_BOILER_PART;
    /** {@code ModBlocks.machine_industrial_generator}. */
    public static Block MACHINE_INDUSTRIAL_GENERATOR;
    /** {@code ModBlocks.machine_hydrotreater}. */
    public static Block MACHINE_HYDROTREATER;
    /** Invisible 3 x 7 x 3 shell of the hydrotreater. */
    public static Block MACHINE_HYDROTREATER_PART;

    public static Item MACHINE_INDUSTRIAL_BOILER_ITEM;
    public static Item MACHINE_INDUSTRIAL_GENERATOR_ITEM;
    public static Item MACHINE_HYDROTREATER_ITEM;

    public static BlockEntityType<IndustrialBoilerEntity> MACHINE_INDUSTRIAL_BOILER_ENTITY;
    public static BlockEntityType<IndustrialBoilerPortEntity> MACHINE_INDUSTRIAL_BOILER_PORT_ENTITY;
    public static BlockEntityType<IndustrialGeneratorEntity> MACHINE_INDUSTRIAL_GENERATOR_ENTITY;
    public static BlockEntityType<HydrotreaterEntity> MACHINE_HYDROTREATER_ENTITY;
    public static BlockEntityType<HydrotreaterPortEntity> MACHINE_HYDROTREATER_PORT_ENTITY;

    public static MenuType<HydrotreaterMenu> MACHINE_HYDROTREATER_MENU;

    private static boolean busRegistered;
    private static boolean blocksRegistered;
    private static boolean itemsRegistered;
    private static boolean entitiesRegistered;
    private static boolean menusRegistered;
    private static boolean functionalAdded;

    private IndustrialRegistration() { }

    /**
     * {@code ModItems.catalytic_converter}: it is already registered by
     * {@code MissingItems2Registration} with the original stack size 1, texture and lang key, so
     * this slice reuses it instead of registering a duplicate id.
     */
    public static Item catalyticConverter() {
        return MissingItems2Registration.item("catalytic_converter");
    }

    /** Merge hook. Safe to call more than once; the auto-wiring uses the same guarded handlers. */
    public static void register(IEventBus modBus) {
        if (busRegistered) return;
        busRegistered = true;
        modBus.addListener(IndustrialRegistration::onRegister);
        modBus.addListener(IndustrialRegistration::addCreativeItems);
    }

    static void onRegister(RegisterEvent event) {
        ResourceKey<? extends Registry<?>> key = event.getRegistryKey();
        if (key.equals(Registries.BLOCK)) registerBlocks(event);
        else if (key.equals(Registries.ITEM)) registerItems(event);
        else if (key.equals(Registries.BLOCK_ENTITY_TYPE)) registerBlockEntities(event);
        else if (key.equals(Registries.MENU)) registerMenus(event);
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static void registerBlocks(RegisterEvent event) {
        if (blocksRegistered) return;
        blocksRegistered = true;
        MACHINE_INDUSTRIAL_BOILER = reg(event, Registries.BLOCK, "machine_industrial_boiler",
                () -> new IndustrialBoilerBlock(machine()));
        MACHINE_INDUSTRIAL_BOILER_PART = reg(event, Registries.BLOCK, "machine_industrial_boiler_part",
                () -> new IndustrialBoilerPartBlock(machine().noOcclusion().noLootTable()));
        MACHINE_INDUSTRIAL_GENERATOR = reg(event, Registries.BLOCK, "machine_industrial_generator",
                () -> new IndustrialGeneratorBlock(machine()));
        MACHINE_HYDROTREATER = reg(event, Registries.BLOCK, "machine_hydrotreater",
                () -> new HydrotreaterBlock(machine()));
        MACHINE_HYDROTREATER_PART = reg(event, Registries.BLOCK, "machine_hydrotreater_part",
                () -> new HydrotreaterPartBlock(machine().noOcclusion().noLootTable()));
    }

    private static void registerItems(RegisterEvent event) {
        if (itemsRegistered) return;
        itemsRegistered = true;
        MACHINE_INDUSTRIAL_BOILER_ITEM = reg(event, Registries.ITEM, "machine_industrial_boiler",
                () -> new IndustrialBoilerItem(MACHINE_INDUSTRIAL_BOILER, new Item.Properties()));
        MACHINE_INDUSTRIAL_GENERATOR_ITEM = reg(event, Registries.ITEM, "machine_industrial_generator",
                () -> new BlockItem(MACHINE_INDUSTRIAL_GENERATOR, new Item.Properties()));
        MACHINE_HYDROTREATER_ITEM = reg(event, Registries.ITEM, "machine_hydrotreater",
                () -> new Render2BlockItem(MACHINE_HYDROTREATER, new Item.Properties()));
    }

    @SuppressWarnings("unchecked")
    private static void registerBlockEntities(RegisterEvent event) {
        if (entitiesRegistered) return;
        entitiesRegistered = true;
        MACHINE_INDUSTRIAL_BOILER_ENTITY = (BlockEntityType<IndustrialBoilerEntity>) IndustrialRegistration
                .<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "machine_industrial_boiler",
                        () -> BlockEntityType.Builder.of(IndustrialBoilerEntity::new, MACHINE_INDUSTRIAL_BOILER).build(null));
        MACHINE_INDUSTRIAL_BOILER_PORT_ENTITY = (BlockEntityType<IndustrialBoilerPortEntity>) IndustrialRegistration
                .<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "machine_industrial_boiler_port",
                        () -> BlockEntityType.Builder.of(IndustrialBoilerPortEntity::new, MACHINE_INDUSTRIAL_BOILER_PART).build(null));
        MACHINE_INDUSTRIAL_GENERATOR_ENTITY = (BlockEntityType<IndustrialGeneratorEntity>) IndustrialRegistration
                .<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "machine_industrial_generator",
                        () -> BlockEntityType.Builder.of(IndustrialGeneratorEntity::new, MACHINE_INDUSTRIAL_GENERATOR).build(null));
        MACHINE_HYDROTREATER_ENTITY = (BlockEntityType<HydrotreaterEntity>) IndustrialRegistration
                .<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "machine_hydrotreater",
                        () -> BlockEntityType.Builder.of(HydrotreaterEntity::new, MACHINE_HYDROTREATER).build(null));
        MACHINE_HYDROTREATER_PORT_ENTITY = (BlockEntityType<HydrotreaterPortEntity>) IndustrialRegistration
                .<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "machine_hydrotreater_port",
                        () -> BlockEntityType.Builder.of(HydrotreaterPortEntity::new, MACHINE_HYDROTREATER_PART).build(null));
    }

    @SuppressWarnings("unchecked")
    private static void registerMenus(RegisterEvent event) {
        if (menusRegistered) return;
        menusRegistered = true;
        MACHINE_HYDROTREATER_MENU = (MenuType<HydrotreaterMenu>) IndustrialRegistration
                .<MenuType<?>>reg(event, Registries.MENU, "hydrotreater",
                        () -> new MenuType<>(HydrotreaterMenu::new, FeatureFlags.DEFAULT_FLAGS));
    }

    static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS && !functionalAdded) {
            functionalAdded = true;
            event.accept(MACHINE_INDUSTRIAL_BOILER_ITEM);
            event.accept(MACHINE_INDUSTRIAL_GENERATOR_ITEM);
            event.accept(MACHINE_HYDROTREATER_ITEM);
        }
    }

    /** Direct registry insert shared by the bus listener and the automatic subscriber. */
    @SuppressWarnings("unchecked")
    private static <T> T reg(RegisterEvent event, ResourceKey<? extends net.minecraft.core.Registry<T>> registryKey,
            String name, Supplier<T> supplier) {
        AtomicReference<T> holder = new AtomicReference<>();
        event.register(registryKey, new ResourceLocation(HbmPort.MOD_ID, name), () -> {
            T value = supplier.get();
            holder.set(value);
            return value;
        });
        if (holder.get() == null) throw new IllegalStateException("Registry event did not evaluate " + name);
        return holder.get();
    }
}
