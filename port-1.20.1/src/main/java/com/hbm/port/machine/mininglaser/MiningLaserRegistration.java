package com.hbm.port.machine.mininglaser;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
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
 * Registration of the mining laser.
 *
 * <p>{@code ModBlocks.machine_mining_laser} is material iron with hardness 5, blast resistance 100
 * and the {@code machine_mining_laser} texture; the 26 invisible shells use the same values. The
 * block item is the original two-line tooltip carrier.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited; {@link MiningLaserAutoRegistration}
 * calls {@link #register(IEventBus)} from {@code FMLConstructModEvent}, and the guard makes an
 * explicit call from the merge harmless.</p>
 */
public final class MiningLaserRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_mining_laser}: Material.iron, hardness 5, resistance 100. */
    public static final RegistryObject<Block> MACHINE_MINING_LASER = BLOCKS.register("machine_mining_laser",
            () -> new MiningLaserBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 100.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 26 invisible {@code BlockDummyable} shells of the mining laser. */
    public static final RegistryObject<Block> MACHINE_MINING_LASER_PART = BLOCKS.register("machine_mining_laser_part",
            () -> new MiningLaserPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 100.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_MINING_LASER_ITEM = ITEMS.register("machine_mining_laser",
            () -> new MiningLaserBlockItem(MACHINE_MINING_LASER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<MiningLaserEntity>> MACHINE_MINING_LASER_ENTITY = BLOCK_ENTITIES.register("machine_mining_laser",
            () -> BlockEntityType.Builder.of(MiningLaserEntity::new, MACHINE_MINING_LASER.get()).build(null));
    public static final RegistryObject<BlockEntityType<MiningLaserPartEntity>> MACHINE_MINING_LASER_PART_ENTITY = BLOCK_ENTITIES.register("machine_mining_laser_part",
            () -> BlockEntityType.Builder.of(MiningLaserPartEntity::new, MACHINE_MINING_LASER_PART.get()).build(null));

    public static final RegistryObject<MenuType<MiningLaserMenu>> MINING_LASER_MENU = MENUS.register("mining_laser",
            () -> new MenuType<>(MiningLaserMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private MiningLaserRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(MiningLaserRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_MINING_LASER_ITEM);
    }
}
