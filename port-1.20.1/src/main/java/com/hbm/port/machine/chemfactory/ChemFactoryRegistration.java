package com.hbm.port.machine.chemfactory;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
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
import net.minecraftforge.registries.RegisterEvent;

/**
 * Registration of the chemical factory, its invisible parts, block entities, menu and block item.
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited here, so the slice wires itself
 * through {@link ChemFactoryHook}, which calls {@link #register(IEventBus)} at mod construction
 * time. The method is also the usual explicit entry point, and the guard makes a second wiring from
 * {@code HbmPort} a no-op.</p>
 *
 * <p>The registrations are done directly in {@link RegisterEvent} rather than with a
 * {@code DeferredRegister}, because a DeferredRegister only added during mod construction could
 * miss the running registry event depending on subscriber order.</p>
 */
public final class ChemFactoryRegistration {
    public static final ResourceLocation MACHINE_ID = new ResourceLocation(HbmPort.MOD_ID, "machine_chemical_factory");
    public static final ResourceLocation MACHINE_PART_ID = new ResourceLocation(HbmPort.MOD_ID, "machine_chemical_factory_part");
    public static final ResourceLocation MENU_ID = new ResourceLocation(HbmPort.MOD_ID, "chemical_factory");

    private static boolean wired;
    private static Block machineChemicalFactory;
    private static Block machineChemicalFactoryPart;
    private static Item machineChemicalFactoryItem;
    private static BlockEntityType<ChemFactoryEntity> entityType;
    private static BlockEntityType<ChemFactoryPartEntity> partEntityType;
    private static MenuType<ChemFactoryMenu> menu;

    private ChemFactoryRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (wired) return;
        wired = true;
        modBus.addListener(ChemFactoryRegistration::onRegister);
        modBus.addListener(ChemFactoryRegistration::addCreativeItems);
    }

    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BLOCK)) {
            if (machineChemicalFactory != null) return;
            machineChemicalFactory = new ChemFactoryBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
            machineChemicalFactoryPart = new ChemFactoryPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops());
            event.register(Registries.BLOCK, MACHINE_ID, () -> machineChemicalFactory);
            event.register(Registries.BLOCK, MACHINE_PART_ID, () -> machineChemicalFactoryPart);
            return;
        }
        if (event.getRegistryKey().equals(Registries.ITEM)) {
            if (machineChemicalFactoryItem != null) return;
            machineChemicalFactoryItem = new ChemFactoryItem(machineChemicalFactory, new Item.Properties(),
                    "block.hbm.machine_chemical_factory.desc");
            event.register(Registries.ITEM, MACHINE_ID, () -> machineChemicalFactoryItem);
            return;
        }
        if (event.getRegistryKey().equals(Registries.BLOCK_ENTITY_TYPE)) {
            if (entityType != null) return;
            entityType = BlockEntityType.Builder.of(ChemFactoryEntity::new, machineChemicalFactory).build(null);
            partEntityType = BlockEntityType.Builder.of(ChemFactoryPartEntity::new, machineChemicalFactoryPart).build(null);
            event.register(Registries.BLOCK_ENTITY_TYPE, MACHINE_ID, () -> entityType);
            event.register(Registries.BLOCK_ENTITY_TYPE, MACHINE_PART_ID, () -> partEntityType);
            return;
        }
        if (event.getRegistryKey().equals(Registries.MENU)) {
            if (menu != null) return;
            menu = new MenuType<>(ChemFactoryMenu::new, FeatureFlags.DEFAULT_FLAGS);
            event.register(Registries.MENU, MENU_ID, () -> menu);
        }
    }

    public static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS && machineChemicalFactoryItem != null) {
            event.accept(new ItemStack(machineChemicalFactoryItem));
        }
    }

    public static Block machineChemicalFactory() { return machineChemicalFactory; }
    public static Block machineChemicalFactoryPart() { return machineChemicalFactoryPart; }
    public static Item machineChemicalFactoryItem() { return machineChemicalFactoryItem; }
    public static BlockEntityType<ChemFactoryEntity> entityType() { return entityType; }
    public static BlockEntityType<ChemFactoryPartEntity> partEntityType() { return partEntityType; }
    public static MenuType<ChemFactoryMenu> menu() { return menu; }
}
