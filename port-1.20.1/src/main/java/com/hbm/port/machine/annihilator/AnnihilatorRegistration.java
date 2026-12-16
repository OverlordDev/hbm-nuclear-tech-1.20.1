package com.hbm.port.machine.annihilator;

import com.hbm.port.HbmPort;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the annihilator and the force field.
 *
 * <p>{@code ModBlocks.machine_annihilator}: material iron, hardness 5, resistance 10,
 * {@code block_steel}; {@code ModBlocks.machine_forcefield}: material iron, hardness 5, resistance
 * 100, {@code machine_forcefield}. The annihilator's 152 shell cells are the invisible
 * {@code machine_annihilator_part}; the three proxy cells carry the part block entity.</p>
 *
 * <p>Both original assembly recipes need ingredients the port does not have (desh plate, the two
 * coils, the radius/health upgrades, the transformer), so both blocks are creative only. The
 * pickaxe entries are in {@code data/hbm/tags/blocks/annihilator_mineable.json} and referenced from
 * the central pickaxe tag.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited; {@link AnnihilatorAutoRegistration} calls
 * {@link #register(IEventBus)} from {@code FMLConstructModEvent}, and the guard makes an explicit
 * call from the merge harmless.</p>
 */
public final class AnnihilatorRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_annihilator}: MachineAnnihilator (Material.iron), 5 / 10, block_steel. */
    public static final RegistryObject<Block> MACHINE_ANNIHILATOR = BLOCKS.register("machine_annihilator",
            () -> new AnnihilatorBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 152 invisible {@code BlockDummyable} shells of the annihilator. */
    public static final RegistryObject<Block> MACHINE_ANNIHILATOR_PART = BLOCKS.register("machine_annihilator_part",
            () -> new AnnihilatorPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_forcefield}: MachineForceField (Material.iron), 5 / 100, machine_forcefield. */
    public static final RegistryObject<Block> MACHINE_FORCEFIELD = BLOCKS.register("machine_forcefield",
            () -> new ForceFieldBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 100.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_ANNIHILATOR_ITEM = ITEMS.register("machine_annihilator",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(MACHINE_ANNIHILATOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_FORCEFIELD_ITEM = ITEMS.register("machine_forcefield",
            () -> new BlockItem(MACHINE_FORCEFIELD.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<AnnihilatorEntity>> MACHINE_ANNIHILATOR_ENTITY = BLOCK_ENTITIES.register("machine_annihilator",
            () -> BlockEntityType.Builder.of(AnnihilatorEntity::new, MACHINE_ANNIHILATOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<AnnihilatorPartEntity>> MACHINE_ANNIHILATOR_PART_ENTITY = BLOCK_ENTITIES.register("machine_annihilator_part",
            () -> BlockEntityType.Builder.of(AnnihilatorPartEntity::new, MACHINE_ANNIHILATOR_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<ForceFieldEntity>> MACHINE_FORCEFIELD_ENTITY = BLOCK_ENTITIES.register("machine_forcefield",
            () -> BlockEntityType.Builder.of(ForceFieldEntity::new, MACHINE_FORCEFIELD.get()).build(null));

    public static final RegistryObject<MenuType<AnnihilatorMenu>> ANNIHILATOR_MENU = MENUS.register("annihilator",
            () -> IForgeMenuType.create(AnnihilatorMenu::new));
    public static final RegistryObject<MenuType<ForceFieldMenu>> FORCE_FIELD_MENU = MENUS.register("force_field",
            () -> IForgeMenuType.create(ForceFieldMenu::new));

    private static boolean registered;

    private AnnihilatorRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        AnnihilatorNetwork.register();
        modBus.addListener(AnnihilatorRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_ANNIHILATOR_ITEM);
        if (event.getTabKey() == CreativeModeTabs.COMBAT) event.accept(MACHINE_FORCEFIELD_ITEM);
    }
}
