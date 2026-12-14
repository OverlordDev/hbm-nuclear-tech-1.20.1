package com.hbm.port.machine.ammopress;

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
 * Registration of the ammo press and the automatic crafting table.
 *
 * <p>Values from {@code ModBlocks}: the ammo press is material iron, hardness 5, resistance 10 and
 * the {@code block_steel} texture; the autocrafter is material iron, hardness 10, resistance 20 and
 * its own top/side/bottom textures. The ammo press footprint is the original
 * {@code {1, 0, 0, 0, 1, 1}} (3 x 2 x 1).</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited; see
 * {@link AmmoPressAutoRegistration} for the self-registration path. The guard makes an explicit
 * call from the merge harmless.</p>
 */
public final class AmmoPressRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_ammo_press}: material iron, hardness 5, resistance 10, block_steel. */
    public static final RegistryObject<Block> AMMO_PRESS = BLOCKS.register("machine_ammo_press",
            () -> new AmmoPressBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The five invisible {@code BlockDummyable} shells of the ammo press. */
    public static final RegistryObject<Block> AMMO_PRESS_PART = BLOCKS.register("machine_ammo_press_part",
            () -> new AmmoPressPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion()));
    /** {@code ModBlocks.machine_autocrafter}: material iron, hardness 10, resistance 20. */
    public static final RegistryObject<Block> AUTOCRAFTER = BLOCKS.register("machine_autocrafter",
            () -> new AutocrafterBlock(BlockBehaviour.Properties.of().strength(10.0F, 20.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> AMMO_PRESS_ITEM = ITEMS.register("machine_ammo_press",
            () -> new AmmoPressItem(AMMO_PRESS.get(), new Item.Properties()));
    public static final RegistryObject<Item> AUTOCRAFTER_ITEM = ITEMS.register("machine_autocrafter",
            () -> new BlockItem(AUTOCRAFTER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<AmmoPressEntity>> AMMO_PRESS_ENTITY = BLOCK_ENTITIES.register("ammo_press",
            () -> BlockEntityType.Builder.of(AmmoPressEntity::new, AMMO_PRESS.get()).build(null));
    public static final RegistryObject<BlockEntityType<AmmoPressPartEntity>> AMMO_PRESS_PART_ENTITY = BLOCK_ENTITIES.register("ammo_press_part",
            () -> BlockEntityType.Builder.of(AmmoPressPartEntity::new, AMMO_PRESS_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<AutocrafterEntity>> AUTOCRAFTER_ENTITY = BLOCK_ENTITIES.register("autocrafter",
            () -> BlockEntityType.Builder.of(AutocrafterEntity::new, AUTOCRAFTER.get()).build(null));

    public static final RegistryObject<MenuType<AmmoPressMenu>> AMMO_PRESS_MENU = MENUS.register("ammo_press",
            () -> IForgeMenuType.create(AmmoPressMenu::new));
    public static final RegistryObject<MenuType<AutocrafterMenu>> AUTOCRAFTER_MENU = MENUS.register("autocrafter",
            () -> IForgeMenuType.create(AutocrafterMenu::new));

    private static boolean registered;

    private AmmoPressRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(AmmoPressRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(AMMO_PRESS_ITEM);
            event.accept(AUTOCRAFTER_ITEM);
        }
    }
}

