package com.hbm.port.block.final1;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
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

/**
 * Registration of the eleven remaining slab, spawner, tester and barrier blocks.
 *
 * <p>Slab families keep the original multi-material blocks as one {@code variant} property:
 * {@code brick_slab} over reinforced_stone, reinforced_brick, brick_obsidian, brick_light,
 * brick_compound, brick_asbestos, brick_fire; {@code concrete_brick_slab} over brick_concrete,
 * brick_concrete_mossy, brick_concrete_cracked, brick_concrete_broken, brick_ducrete;
 * {@code concrete_slab} over concrete_smooth, concrete, concrete_asbestos, ducrete_smooth,
 * ducrete, asphalt. Each double slab is its own block dropping two single slabs, as in the
 * original. The per-material slab ids from {@code SlabRegistration} (concrete_smooth_slab
 * etc.) already in the tree are untouched and coexist with these family ids.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the
 * required {@link #register(IEventBus)} entry point; the {@code registered} guard makes a
 * second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Final1Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static boolean registered;

    record Family(String id, String[] bases, float hardness, float resistance) { }

    static final Family[] FAMILIES = {
            new Family("brick_slab", new String[] {"reinforced_stone", "reinforced_brick", "brick_obsidian",
                    "brick_light", "brick_compound", "brick_asbestos", "brick_fire"}, 15.0F, 100.0F),
            new Family("concrete_brick_slab", new String[] {"brick_concrete", "brick_concrete_mossy",
                    "brick_concrete_cracked", "brick_concrete_broken", "brick_ducrete"}, 15.0F, 160.0F),
            new Family("concrete_slab", new String[] {"concrete_smooth", "concrete", "concrete_asbestos",
                    "ducrete_smooth", "ducrete", "asphalt"}, 15.0F, 140.0F),
    };

    static final List<RegistryObject<Block>> SINGLE_SLABS = new ArrayList<>();
    static final List<RegistryObject<Block>> DOUBLE_SLABS = new ArrayList<>();

    public static final RegistryObject<Block> DUNGEON_SPAWNER = add("dungeon_spawner",
            () -> new DungeonSpawnerBlock(Properties.of().strength(-1.0F, 500_000.0F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> METEOR_SPAWNER = add("meteor_spawner",
            () -> new MeteorSpawnerBlock(stone(15.0F, 360.0F)));
    public static final RegistryObject<Block> EVENT_TESTER = add("event_tester",
            () -> new EventTesterBlock(Properties.of().strength(2.5F, 0.0F).sound(SoundType.STONE)));
    public static final RegistryObject<Block> OBJ_TESTER = add("obj_tester",
            () -> new ObjTesterBlock(Properties.of().strength(2.5F, 10.0F).sound(SoundType.STONE).noOcclusion()));
    public static final RegistryObject<Block> WOOD_BARRIER = add("wood_barrier",
            () -> new WoodBarrierBlock(Properties.of().strength(5.0F, 15.0F).sound(SoundType.WOOD)
                    .ignitedByLava().noOcclusion().dynamicShape()));

    static final RegistryObject<BlockEntityType<DungeonSpawnerBlockEntity>> DUNGEON_ENTITY = TYPES.register("dungeon_spawner",
            () -> BlockEntityType.Builder.of(DungeonSpawnerBlockEntity::new, DUNGEON_SPAWNER.get()).build(null));
    static final RegistryObject<BlockEntityType<MeteorSpawnerBlockEntity>> METEOR_ENTITY = TYPES.register("meteor_spawner",
            () -> BlockEntityType.Builder.of(MeteorSpawnerBlockEntity::new, METEOR_SPAWNER.get()).build(null));
    static final RegistryObject<BlockEntityType<EventTesterBlockEntity>> EVENT_ENTITY = TYPES.register("event_tester",
            () -> BlockEntityType.Builder.of(EventTesterBlockEntity::new, EVENT_TESTER.get()).build(null));
    static final RegistryObject<BlockEntityType<ObjTesterBlockEntity>> OBJ_ENTITY = TYPES.register("obj_tester",
            () -> BlockEntityType.Builder.of(ObjTesterBlockEntity::new, OBJ_TESTER.get()).build(null));
    static final RegistryObject<MenuType<EventTesterMenu>> EVENT_MENU = MENUS.register("event_tester",
            () -> IForgeMenuType.create(EventTesterMenu::new));

    static {
        for (Family family : FAMILIES) {
            String doubleId = doubleId(family.id());
            // The pair is created by registry id so neither supplier touches the other block
            // before the registry bake (entry order between DeferredRegisters is not fixed).
            RegistryObject<Block> pair = RegistryObject.create(
                    new net.minecraft.resources.ResourceLocation(HbmPort.MOD_ID, doubleId), ForgeRegistries.BLOCKS);
            RegistryObject<Block> single = add(family.id(), () -> new MultiSlab(
                    stone(family.hardness(), family.resistance()), family.id(), family.bases(), pair::get));
            BLOCKS.register(doubleId, () -> new MultiDoubleSlab(
                    stone(family.hardness(), family.resistance()), family.id(), family.bases(), single::get));
            ITEMS.register(doubleId, () -> new BlockItem(pair.get(), new Item.Properties()));
            SINGLE_SLABS.add(single);
            DOUBLE_SLABS.add(pair);
        }
    }

    private Final1Registration() { }

    static String doubleId(String id) {
        return switch (id) {
            case "brick_slab" -> "brick_double_slab";
            case "concrete_brick_slab" -> "concrete_brick_double_slab";
            case "concrete_slab" -> "concrete_double_slab";
            default -> throw new IllegalArgumentException(id);
        };
    }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        MENUS.register(bus);
        bus.addListener(Final1Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.BUILDING_BLOCKS) return;
        for (RegistryObject<Block> slab : SINGLE_SLABS) {
            MultiSlab block = (MultiSlab) slab.get();
            for (int i = 0; i < block.bases().length; i++) event.accept(MultiSlab.stack(block, i));
        }
        event.accept(METEOR_SPAWNER.get());
        event.accept(WOOD_BARRIER.get());
    }

    private static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> add(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }
}
