package com.hbm.port.block.door;

import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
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
 * Registration of the door family: the four two-block doors ({@code door_metal},
 * {@code door_office}, {@code door_bunker}, {@code door_red}), the steel trapdoor
 * ({@code trapdoor_steel}) and the seven-block blast door ({@code blast_door} core plus six
 * {@code blast_door_part} segments).
 *
 * <p>All values are the original {@code ModBlocks} entries: the four doors are
 * {@code new BlockModDoor(Material.iron)} with hardness/resistance 5/5, 10/10, 10/100 and 10/100
 * and no explicit step sound (the 1.7.10 {@code Block} default is stone); the trapdoor is
 * {@code new BlockNTMTrapdoor(Material.iron)} with hardness 3, resistance 8 and the metal step
 * sound; the blast door is {@code new BlastDoor(Material.iron)} with hardness 10 and resistance
 * 1,000 and likewise no explicit step sound.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited. The class therefore self-registers from
 * its own static initialiser (which the {@code @Mod.EventBusSubscriber} scan triggers) and from
 * {@link FMLConstructModEvent}; the guard makes every later {@link #register(IEventBus)} call,
 * including the one the merge step may add to {@code HbmPort}, harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DoorRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, HbmPort.MOD_ID);

    /**
     * {@code hbm:block.openDoor}, the sound both the opening and the closing door play. 1.20.1
     * resource locations are lower case only, so the id is spelled {@code block.open_door}; the
     * volume and the {@code rand * 0.1 + 0.9} pitch are the original ones.
     */
    public static final SoundEvent OPEN_DOOR = SoundEvent.createVariableRangeEvent(new ResourceLocation(HbmPort.MOD_ID, "block.open_door"));
    /** {@code hbm:block.reactorStart}, blast door start, volume 0.5, pitch 0.75. */
    public static final SoundEvent REACTOR_START = SoundEvent.createVariableRangeEvent(new ResourceLocation(HbmPort.MOD_ID, "block.reactor_start"));
    /** {@code hbm:block.reactorStop}, blast door stop, volume 0.5, pitch 1.0. */
    public static final SoundEvent REACTOR_STOP = SoundEvent.createVariableRangeEvent(new ResourceLocation(HbmPort.MOD_ID, "block.reactor_stop"));

    /**
     * The four doors share the vanilla door behaviour of the original {@code BlockModDoor}, which is
     * a copy of the 1.7.10 door code. Both sound slots carry {@code hbm:block.openDoor} because the
     * original played that single sound for opening and closing alike.
     */
    public static final BlockSetType DOOR_SET = new BlockSetType("hbm_door", true, SoundType.STONE,
            OPEN_DOOR, OPEN_DOOR, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundEvents.IRON_TRAPDOOR_OPEN,
            SoundEvents.STONE_PRESSURE_PLATE_CLICK_OFF, SoundEvents.STONE_PRESSURE_PLATE_CLICK_ON,
            SoundEvents.STONE_BUTTON_CLICK_OFF, SoundEvents.STONE_BUTTON_CLICK_ON);

    /** {@code ModBlocks.door_metal}: iron, hardness 5, resistance 5. */
    public static final RegistryObject<Block> DOOR_METAL = door("door_metal", 5.0F, 5.0F);
    /** {@code ModBlocks.door_office}: iron, hardness 10, resistance 10. */
    public static final RegistryObject<Block> DOOR_OFFICE = door("door_office", 10.0F, 10.0F);
    /** {@code ModBlocks.door_bunker}: iron, hardness 10, resistance 100. */
    public static final RegistryObject<Block> DOOR_BUNKER = door("door_bunker", 10.0F, 100.0F);
    /** {@code ModBlocks.door_red}: iron, hardness 10, resistance 100. */
    public static final RegistryObject<Block> DOOR_RED = door("door_red", 10.0F, 100.0F);

    /** {@code ModBlocks.trapdoor_steel}: iron, hardness 3, resistance 8, metal step sound. */
    public static final RegistryObject<Block> TRAPDOOR_STEEL = BLOCKS.register("trapdoor_steel",
            () -> new NTMTrapdoorBlock(BlockBehaviour.Properties.of().strength(3.0F, 8.0F)
                    .sound(SoundType.METAL).noOcclusion().dynamicShape()));
    public static final RegistryObject<Item> TRAPDOOR_STEEL_ITEM = ITEMS.register("trapdoor_steel",
            () -> new BlockItem(TRAPDOOR_STEEL.get(), new Item.Properties()));

    /** {@code ModBlocks.blast_door}: iron, hardness 10, resistance 1,000. */
    public static final RegistryObject<Block> BLAST_DOOR = BLOCKS.register("blast_door",
            () -> new BlastDoorBlock(BlockBehaviour.Properties.of().strength(10.0F, 1_000.0F).sound(SoundType.STONE)));
    /** The six segments of the door column; the original {@code ModBlocks.dummy_block_blast}. */
    public static final RegistryObject<Block> BLAST_DOOR_PART = BLOCKS.register("blast_door_part",
            () -> new BlastDoorPartBlock(BlockBehaviour.Properties.of().strength(10.0F, 10_000.0F)
                    .sound(SoundType.STONE).noLootTable()));
    public static final RegistryObject<Item> BLAST_DOOR_ITEM = ITEMS.register("blast_door",
            () -> new BlockItem(BLAST_DOOR.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<BlastDoorEntity>> BLAST_DOOR_ENTITY = BLOCK_ENTITIES.register("blast_door",
            () -> BlockEntityType.Builder.of(BlastDoorEntity::new, BLAST_DOOR.get()).build(null));

    static {
        SOUNDS.register("block.open_door", () -> OPEN_DOOR);
        SOUNDS.register("block.reactor_start", () -> REACTOR_START);
        SOUNDS.register("block.reactor_stop", () -> REACTOR_STOP);
    }

    private static boolean registered;

    static {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private DoorRegistration() { }

    private static RegistryObject<Block> door(String id, float hardness, float resistance) {
        RegistryObject<Block> block = BLOCKS.register(id, () -> new ModDoorBlock(
                BlockBehaviour.Properties.of().strength(hardness, resistance).noOcclusion(), DOOR_SET));
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstructMod(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener(DoorRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(DOOR_METAL);
        event.accept(DOOR_OFFICE);
        event.accept(DOOR_BUNKER);
        event.accept(DOOR_RED);
        event.accept(TRAPDOOR_STEEL_ITEM);
        event.accept(BLAST_DOOR_ITEM);
    }
}
