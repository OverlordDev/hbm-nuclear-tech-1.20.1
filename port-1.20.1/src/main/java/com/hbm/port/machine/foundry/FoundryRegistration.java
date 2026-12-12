package com.hbm.port.machine.foundry;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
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
import net.minecraftforge.registries.RegisterEvent;

/**
 * Registration of the crucible/foundry slice. HbmPort does not call {@link #register(IEventBus)}
 * yet, so a slice-local {@code @EventBusSubscriber} wires the same listeners automatically; the
 * merge can call {@code register(modBus)} from HbmPort without double-registering (the guards below
 * are shared). Blocks and items are registered with the registry event directly, which also makes
 * this class independent of the deferred-register call site.
 */
public final class FoundryRegistration {
    public static Block MACHINE_CRUCIBLE;
    public static Block MACHINE_CRUCIBLE_PART;
    public static Block FOUNDRY_MOLD;
    public static Block FOUNDRY_BASIN;
    public static Block FOUNDRY_CHANNEL;
    public static Block FOUNDRY_TANK;
    public static Block FOUNDRY_OUTLET;
    public static Block FOUNDRY_SLAGTAP;
    public static Block SLAG;

    public static Item MACHINE_CRUCIBLE_ITEM;
    public static Item FOUNDRY_MOLD_ITEM;
    public static Item FOUNDRY_BASIN_ITEM;
    public static Item FOUNDRY_CHANNEL_ITEM;
    public static Item FOUNDRY_TANK_ITEM;
    public static Item FOUNDRY_OUTLET_ITEM;
    public static Item FOUNDRY_SLAGTAP_ITEM;
    public static Item SLAG_ITEM;
    public static Item MOLD;
    public static Item SCRAPS;
    public static Item INGOT_DURA_STEEL;
    public static Item INGOT_FERROURANIUM;
    public static Item INGOT_TCALLOY;
    public static Item INGOT_BISMUTH_BRONZE;

    public static BlockEntityType<CrucibleEntity> CRUCIBLE_ENTITY;
    public static BlockEntityType<FoundryMoldEntity> FOUNDRY_MOLD_ENTITY;
    public static BlockEntityType<FoundryBasinEntity> FOUNDRY_BASIN_ENTITY;
    public static BlockEntityType<FoundryChannelEntity> FOUNDRY_CHANNEL_ENTITY;
    public static BlockEntityType<FoundryTankEntity> FOUNDRY_TANK_ENTITY;
    public static BlockEntityType<FoundryOutletEntity> FOUNDRY_OUTLET_ENTITY;
    public static BlockEntityType<FoundrySlagtapEntity> FOUNDRY_SLAGTAP_ENTITY;
    public static BlockEntityType<SlagEntity> SLAG_ENTITY;

    public static MenuType<CrucibleMenu> CRUCIBLE_MENU;

    private static boolean busRegistered;
    private static boolean blocksRegistered;
    private static boolean itemsRegistered;
    private static boolean entitiesRegistered;
    private static boolean menusRegistered;

    private FoundryRegistration() { }

    /** Merge hook. Safe to call more than once; the auto-wiring uses the same guarded handlers. */
    public static void register(IEventBus modBus) {
        if (busRegistered) return;
        busRegistered = true;
        modBus.addListener(FoundryRegistration::onRegister);
        modBus.addListener(FoundryRegistration::addCreativeItems);
    }

    /** Slice-local wiring so the module works before HbmPort is edited by the merge. */
    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class AutoWire {
        @SubscribeEvent public static void onRegister(RegisterEvent event) { FoundryRegistration.onRegister(event); }
        @SubscribeEvent public static void onCreative(BuildCreativeModeTabContentsEvent event) { FoundryRegistration.addCreativeItems(event); }
    }

    private static void onRegister(RegisterEvent event) {
        ResourceKey<? extends net.minecraft.core.Registry<?>> key = event.getRegistryKey();
        if (key.equals(Registries.BLOCK)) registerBlocks(event);
        else if (key.equals(Registries.ITEM)) registerItems(event);
        else if (key.equals(Registries.BLOCK_ENTITY_TYPE)) registerBlockEntities(event);
        else if (key.equals(Registries.MENU)) registerMenus(event);
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.STONE);
    }

    private static void registerBlocks(RegisterEvent event) {
        if (blocksRegistered) return;
        blocksRegistered = true;
        MACHINE_CRUCIBLE = reg(event, Registries.BLOCK, "machine_crucible", () -> new CrucibleBlock(machine()));
        MACHINE_CRUCIBLE_PART = reg(event, Registries.BLOCK, "machine_crucible_part",
                () -> new CruciblePartBlock(machine().noOcclusion().noLootTable()));
        FOUNDRY_MOLD = reg(event, Registries.BLOCK, "foundry_mold", () -> new FoundryMoldBlock(machine().noOcclusion()));
        FOUNDRY_BASIN = reg(event, Registries.BLOCK, "foundry_basin", () -> new FoundryBasinBlock(machine().noOcclusion()));
        FOUNDRY_CHANNEL = reg(event, Registries.BLOCK, "foundry_channel", () -> new FoundryChannelBlock(machine().noOcclusion()));
        FOUNDRY_TANK = reg(event, Registries.BLOCK, "foundry_tank", () -> new FoundryTankBlock(machine()));
        FOUNDRY_OUTLET = reg(event, Registries.BLOCK, "foundry_outlet", () -> new FoundryOutletBlock(machine().noOcclusion()));
        FOUNDRY_SLAGTAP = reg(event, Registries.BLOCK, "foundry_slagtap", () -> new FoundrySlagtapBlock(machine().noOcclusion()));
        SLAG = reg(event, Registries.BLOCK, "slag", () -> new SlagBlock(machine().noOcclusion().noLootTable()));
    }

    private static void registerItems(RegisterEvent event) {
        if (itemsRegistered) return;
        itemsRegistered = true;
        MACHINE_CRUCIBLE_ITEM = reg(event, Registries.ITEM, "machine_crucible", () -> new CrucibleItem(MACHINE_CRUCIBLE, new Item.Properties()));
        FOUNDRY_MOLD_ITEM = reg(event, Registries.ITEM, "foundry_mold", () -> new BlockItem(FOUNDRY_MOLD, new Item.Properties()));
        FOUNDRY_BASIN_ITEM = reg(event, Registries.ITEM, "foundry_basin", () -> new BlockItem(FOUNDRY_BASIN, new Item.Properties()));
        FOUNDRY_CHANNEL_ITEM = reg(event, Registries.ITEM, "foundry_channel", () -> new BlockItem(FOUNDRY_CHANNEL, new Item.Properties()));
        FOUNDRY_TANK_ITEM = reg(event, Registries.ITEM, "foundry_tank", () -> new BlockItem(FOUNDRY_TANK, new Item.Properties()));
        FOUNDRY_OUTLET_ITEM = reg(event, Registries.ITEM, "foundry_outlet", () -> new BlockItem(FOUNDRY_OUTLET, new Item.Properties()));
        FOUNDRY_SLAGTAP_ITEM = reg(event, Registries.ITEM, "foundry_slagtap", () -> new BlockItem(FOUNDRY_SLAGTAP, new Item.Properties()));
        SLAG_ITEM = reg(event, Registries.ITEM, "slag", () -> new BlockItem(SLAG, new Item.Properties()));
        MOLD = reg(event, Registries.ITEM, "mold", () -> new ItemMold(new Item.Properties()));
        SCRAPS = reg(event, Registries.ITEM, "scraps", () -> new ItemScraps(new Item.Properties()));
        INGOT_DURA_STEEL = reg(event, Registries.ITEM, "ingot_dura_steel", () -> new Item(new Item.Properties()));
        INGOT_FERROURANIUM = reg(event, Registries.ITEM, "ingot_ferrouranium", () -> new Item(new Item.Properties()));
        INGOT_TCALLOY = reg(event, Registries.ITEM, "ingot_tcalloy", () -> new Item(new Item.Properties()));
        INGOT_BISMUTH_BRONZE = reg(event, Registries.ITEM, "ingot_bismuth_bronze", () -> new Item(new Item.Properties()));
    }

    @SuppressWarnings("unchecked")
    private static void registerBlockEntities(RegisterEvent event) {
        if (entitiesRegistered) return;
        entitiesRegistered = true;
        CRUCIBLE_ENTITY = (BlockEntityType<CrucibleEntity>) FoundryRegistration.<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "machine_crucible",
                () -> BlockEntityType.Builder.of(CrucibleEntity::new, MACHINE_CRUCIBLE, MACHINE_CRUCIBLE_PART).build(null));
        FOUNDRY_MOLD_ENTITY = (BlockEntityType<FoundryMoldEntity>) FoundryRegistration.<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "foundry_mold",
                () -> BlockEntityType.Builder.of(FoundryMoldEntity::new, FOUNDRY_MOLD).build(null));
        FOUNDRY_BASIN_ENTITY = (BlockEntityType<FoundryBasinEntity>) FoundryRegistration.<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "foundry_basin",
                () -> BlockEntityType.Builder.of(FoundryBasinEntity::new, FOUNDRY_BASIN).build(null));
        FOUNDRY_CHANNEL_ENTITY = (BlockEntityType<FoundryChannelEntity>) FoundryRegistration.<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "foundry_channel",
                () -> BlockEntityType.Builder.of(FoundryChannelEntity::new, FOUNDRY_CHANNEL).build(null));
        FOUNDRY_TANK_ENTITY = (BlockEntityType<FoundryTankEntity>) FoundryRegistration.<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "foundry_tank",
                () -> BlockEntityType.Builder.of(FoundryTankEntity::new, FOUNDRY_TANK).build(null));
        FOUNDRY_OUTLET_ENTITY = (BlockEntityType<FoundryOutletEntity>) FoundryRegistration.<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "foundry_outlet",
                () -> BlockEntityType.Builder.of(FoundryOutletEntity::new, FOUNDRY_OUTLET).build(null));
        FOUNDRY_SLAGTAP_ENTITY = (BlockEntityType<FoundrySlagtapEntity>) FoundryRegistration.<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "foundry_slagtap",
                () -> BlockEntityType.Builder.of(FoundrySlagtapEntity::new, FOUNDRY_SLAGTAP).build(null));
        SLAG_ENTITY = (BlockEntityType<SlagEntity>) FoundryRegistration.<BlockEntityType<?>>reg(event, Registries.BLOCK_ENTITY_TYPE, "slag",
                () -> BlockEntityType.Builder.of(SlagEntity::new, SLAG).build(null));
    }

    @SuppressWarnings("unchecked")
    private static void registerMenus(RegisterEvent event) {
        if (menusRegistered) return;
        menusRegistered = true;
        CRUCIBLE_MENU = (MenuType<CrucibleMenu>) FoundryRegistration.<MenuType<?>>reg(event, Registries.MENU, "crucible",
                () -> new MenuType<>(CrucibleMenu::new, FeatureFlags.DEFAULT_FLAGS));
    }

    @SuppressWarnings("unchecked")
    private static <T> T reg(RegisterEvent event, ResourceKey<? extends net.minecraft.core.Registry<T>> registryKey,
            String name, Supplier<T> supplier) {
        java.util.concurrent.atomic.AtomicReference<T> holder = new java.util.concurrent.atomic.AtomicReference<>();
        event.register(registryKey, new ResourceLocation(HbmPort.MOD_ID, name), () -> {
            T value = supplier.get();
            holder.set(value);
            return value;
        });
        if (holder.get() == null) throw new IllegalStateException("Registry event did not evaluate " + name);
        return holder.get();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_CRUCIBLE_ITEM);
            event.accept(FOUNDRY_MOLD_ITEM);
            event.accept(FOUNDRY_BASIN_ITEM);
            event.accept(FOUNDRY_CHANNEL_ITEM);
            event.accept(FOUNDRY_TANK_ITEM);
            event.accept(FOUNDRY_OUTLET_ITEM);
            event.accept(FOUNDRY_SLAGTAP_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(INGOT_DURA_STEEL);
            event.accept(INGOT_FERROURANIUM);
            event.accept(INGOT_TCALLOY);
            event.accept(INGOT_BISMUTH_BRONZE);
            event.accept(MOLD);
            event.accept(SCRAPS);
            for (ItemMold.Mold mold : ItemMold.MOLDS) {
                event.getEntries().put(ItemMold.stackFor(mold), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            }
            for (MoltenMaterial material : MoltenMaterials.ordered()) {
                if (material.behavior() == MoltenMaterial.SmeltingBehavior.SMELTABLE
                        || material.behavior() == MoltenMaterial.SmeltingBehavior.ADDITIVE) {
                    event.getEntries().put(ItemScraps.create(new MoltenStack(material, MoltenShapes.INGOT.q(1))),
                            CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                }
            }
        }
    }
}
