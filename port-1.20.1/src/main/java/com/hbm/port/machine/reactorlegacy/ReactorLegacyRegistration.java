package com.hbm.port.machine.reactorlegacy;

import com.hbm.port.HbmPort;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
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

/**
 * Registration of the two legacy reactors, their invisible shells, block entities, menus and the
 * complete rod/plate-fuel item families they consume.
 *
 * <p>The original blocks are {@code machine_reactor} (breeding, id 229) and
 * {@code machine_reactor_small} (research, id 248), both Material.iron, hardness 5.0F, resistance
 * 10.0F, texture {@code machine_reactor}/{@code machine_reactor_small} and {@code creativeTab =
 * null}. They are placed in the port's functional-block tab because they have no crafting recipe
 * in this slice (the original recipes need billets/ore-dictionary entries that are not part of the
 * reactor slice; see {@code merge/reactorlegacy/NOTES.md}).</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} and also exposes the required {@link #register(IEventBus)} entry
 * point, with a guard so a merge-time call is harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ReactorLegacyRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    private static final BlockBehaviour.Properties BLOCK_PROPERTIES = BlockBehaviour.Properties.of()
            .strength(5.0F, 10.0F).sound(SoundType.METAL);

    /** {@code ModBlocks.machine_reactor}: breeding reactor core. */
    public static final RegistryObject<Block> MACHINE_REACTOR = BLOCKS.register("machine_reactor",
            () -> new LegacyReactorBlock(BLOCK_PROPERTIES, LegacyReactorBlock.Kind.BREEDING));
    /** Its two invisible 1 x 1 x 3 cells. */
    public static final RegistryObject<Block> MACHINE_REACTOR_PART = BLOCKS.register("machine_reactor_part",
            () -> new ReactorLegacyPartBlock(BLOCK_PROPERTIES.noOcclusion().noLootTable()));
    /** {@code ModBlocks.reactor_research}: research reactor core. */
    public static final RegistryObject<Block> MACHINE_REACTOR_SMALL = BLOCKS.register("machine_reactor_small",
            () -> new LegacyReactorBlock(BLOCK_PROPERTIES, LegacyReactorBlock.Kind.RESEARCH));
    /** Its two invisible 1 x 1 x 3 cells. */
    public static final RegistryObject<Block> MACHINE_REACTOR_SMALL_PART = BLOCKS.register("machine_reactor_small_part",
            () -> new ReactorLegacyPartBlock(BLOCK_PROPERTIES.noOcclusion().noLootTable()));

    public static final RegistryObject<Item> MACHINE_REACTOR_ITEM = ITEMS.register("machine_reactor",
            () -> new BlockItem(MACHINE_REACTOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_REACTOR_SMALL_ITEM = ITEMS.register("machine_reactor_small",
            () -> new BlockItem(MACHINE_REACTOR_SMALL.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<BreedingReactorEntity>> MACHINE_REACTOR_ENTITY =
            BLOCK_ENTITIES.register("reactor_breeding",
                    () -> BlockEntityType.Builder.of(BreedingReactorEntity::new, MACHINE_REACTOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<ResearchReactorEntity>> MACHINE_REACTOR_SMALL_ENTITY =
            BLOCK_ENTITIES.register("reactor_research",
                    () -> BlockEntityType.Builder.of(ResearchReactorEntity::new, MACHINE_REACTOR_SMALL.get()).build(null));

    public static final RegistryObject<MenuType<BreedingReactorMenu>> MACHINE_REACTOR_MENU = MENUS.register("reactor_breeding",
            () -> new MenuType<>(BreedingReactorMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<ResearchReactorMenu>> MACHINE_REACTOR_SMALL_MENU = MENUS.register("reactor_research",
            () -> new MenuType<>(ResearchReactorMenu::new, FeatureFlags.DEFAULT_FLAGS));

    /** Every rod item, keyed by the original {@code rod_<type>} / {@code rod_dual_<type>} id. */
    public static final Map<String, RegistryObject<Item>> RODS = new LinkedHashMap<>();
    /** Every research-reactor plate fuel, keyed by its original item id. */
    public static final Map<String, RegistryObject<Item>> PLATE_FUELS = new LinkedHashMap<>();
    /** Every deprecated plate, keyed by its original item id. */
    public static final Map<String, RegistryObject<Item>> WASTE_PLATES = new LinkedHashMap<>();
    /** Everything this slice registers as an item, for the accessor below. */
    private static final Map<String, RegistryObject<Item>> ALL_ITEMS = new LinkedHashMap<>();

    static {
        for (BreedingRodItem.Type type : BreedingRodItem.Type.values()) {
            registerRod(type, BreedingRodItem.Size.SINGLE);
            registerRod(type, BreedingRodItem.Size.DUAL);
            registerRod(type, BreedingRodItem.Size.QUAD);
        }

        for (PlateFuelType type : PlateFuelType.values()) {
            PLATE_FUELS.put(type.id(), register(type.id(),
                    () -> new PlateFuelItem(new Item.Properties().stacksTo(1), type)));
            WASTE_PLATES.put(type.wasteId(), register(type.wasteId(),
                    () -> new WastePlateItem(new Item.Properties().stacksTo(64), type)));
        }
    }

    private static void registerRod(BreedingRodItem.Type type, BreedingRodItem.Size size) {
        String id = size.id(type);
        RegistryObject<Item> existing = existingRod(id);
        if (existing != null) {
            // NukeBomb2Registration already owns these three breeding-rod variants from the
            // prototype bombs; reusing them keeps one registry entry per original id.
            RODS.put(id, existing);
            ALL_ITEMS.put(id, existing);
            return;
        }
        RODS.put(id, register(id, () -> {
            Item.Properties properties = new Item.Properties().stacksTo(64);
            // The empty rod belongs to MissingItems2Registration; it is resolved lazily because
            // that slice's registry is bound before this one during the item registry event.
            Item empty = MissingItems2Registration.item(switch (size) {
                case SINGLE -> "rod_empty";
                case DUAL -> "rod_dual_empty";
                case QUAD -> "rod_quad_empty";
            });
            if (empty != null) properties.craftRemainder(empty);
            return new BreedingRodItem(properties, type, size);
        }));
    }

    private static RegistryObject<Item> existingRod(String id) {
        return switch (id) {
            case "rod_quad_lead" -> com.hbm.port.block.bomb.nuke.NukeBomb2Registration.ROD_QUAD_LEAD;
            case "rod_quad_uranium" -> com.hbm.port.block.bomb.nuke.NukeBomb2Registration.ROD_QUAD_URANIUM;
            case "rod_quad_np237" -> com.hbm.port.block.bomb.nuke.NukeBomb2Registration.ROD_QUAD_NP237;
            default -> null;
        };
    }

    private static RegistryObject<Item> register(String id, java.util.function.Supplier<Item> supplier) {
        RegistryObject<Item> object = ITEMS.register(id, supplier);
        ALL_ITEMS.put(id, object);
        return object;
    }

    private static boolean registered;

    private ReactorLegacyRegistration() { }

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
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(ReactorLegacyRegistration::addCreativeItems);
    }

    public static Item rod(BreedingRodItem.Type type, BreedingRodItem.Size size) {
        RegistryObject<Item> rod = RODS.get(size.id(type));
        return rod == null ? null : rod.get();
    }

    /** The original {@code fuelMap} output for a plate fuel, as a fresh stack of one. */
    public static ItemStack wastePlate(PlateFuelType type) {
        RegistryObject<Item> waste = WASTE_PLATES.get(type.wasteId());
        return waste == null ? ItemStack.EMPTY : new ItemStack(waste.get());
    }

    public static Item item(String id) {
        RegistryObject<Item> item = ALL_ITEMS.get(id);
        return item == null ? null : item.get();
    }

    public static Map<String, RegistryObject<Item>> rodItems() {
        return Collections.unmodifiableMap(RODS);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_REACTOR_ITEM);
            event.accept(MACHINE_REACTOR_SMALL_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            RODS.values().forEach(event::accept);
            PLATE_FUELS.values().forEach(event::accept);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            WASTE_PLATES.values().forEach(event::accept);
        }
    }
}
