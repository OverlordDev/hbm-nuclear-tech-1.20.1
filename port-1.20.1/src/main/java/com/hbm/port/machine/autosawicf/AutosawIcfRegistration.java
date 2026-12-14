package com.hbm.port.machine.autosawicf;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * Registration of the autosaw slice: {@code machine_autosaw}, {@code machine_icf_press} and the
 * filled {@code icf_pellet} the press produces.
 *
 * <p>Both original blocks are plain {@code BlockContainer}s with no dummyable shells, so there is
 * no footprint and no part block. Values from {@code ModBlocks}: {@code MachineAutosaw} on
 * {@code Material.iron} with hardness 5 and resistance 10 and the {@code block_steel} texture;
 * {@code MachineICFPress} on {@code Material.iron} with hardness 5 and resistance 60, the
 * {@code machine_icf_press_top} cap and the {@code machine_icf_press_side} walls. 1.7.10 registers
 * no harvest level for either, so neither block requires a correct tool for drops; they only carry
 * the slice-local {@code hbm:autosawicf_mineable} pickaxe entry.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited: {@link AutosawIcfAutoRegistration}
 * calls {@link #register(IEventBus)} from {@code FMLConstructModEvent}, and the guard makes a later
 * explicit call from the merge step harmless.</p>
 */
public final class AutosawIcfRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_autosaw}: iron, 5 / 10, {@code block_steel}. */
    public static final RegistryObject<Block> MACHINE_AUTOSAW = BLOCKS.register("machine_autosaw",
            () -> new AutosawBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion()));
    /** {@code ModBlocks.machine_icf_press}: iron, 5 / 60, top/side textures of the original. */
    public static final RegistryObject<Block> MACHINE_ICF_PRESS = BLOCKS.register("machine_icf_press",
            () -> new IcfPressBlock(BlockBehaviour.Properties.of().strength(5.0F, 60.0F).sound(SoundType.METAL).noOcclusion()));

    public static final RegistryObject<Item> MACHINE_AUTOSAW_ITEM = ITEMS.register("machine_autosaw",
            () -> new MachineInfoItem(MACHINE_AUTOSAW.get(), new Item.Properties(), "block.hbm.machine_autosaw.desc"));
    public static final RegistryObject<Item> MACHINE_ICF_PRESS_ITEM = ITEMS.register("machine_icf_press",
            () -> new MachineInfoItem(MACHINE_ICF_PRESS.get(), new Item.Properties(), "block.hbm.machine_icf_press.desc"));
    /** {@code ModItems.icf_pellet}: the filled pellet, NBT-driven, stack size 1. */
    public static final RegistryObject<Item> ICF_PELLET = ITEMS.register("icf_pellet",
            () -> new IcfPelletItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<BlockEntityType<AutosawEntity>> MACHINE_AUTOSAW_ENTITY = BLOCK_ENTITIES.register("machine_autosaw",
            () -> BlockEntityType.Builder.of(AutosawEntity::new, MACHINE_AUTOSAW.get()).build(null));
    public static final RegistryObject<BlockEntityType<IcfPressEntity>> MACHINE_ICF_PRESS_ENTITY = BLOCK_ENTITIES.register("machine_icf_press",
            () -> BlockEntityType.Builder.of(IcfPressEntity::new, MACHINE_ICF_PRESS.get()).build(null));
    public static final RegistryObject<MenuType<IcfPressMenu>> ICF_PRESS_MENU = MENUS.register("icf_press",
            () -> new MenuType<>(IcfPressMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private AutosawIcfRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(AutosawIcfRegistration::addCreativeItems);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    /** The two core blocks, in registration order. */
    public static List<RegistryObject<Block>> machines() {
        return List.of(MACHINE_AUTOSAW, MACHINE_ICF_PRESS);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_AUTOSAW_ITEM);
            event.accept(MACHINE_ICF_PRESS_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            for (ItemStack pellet : IcfPelletItem.creativePellets()) event.accept(pellet);
        }
    }
}
