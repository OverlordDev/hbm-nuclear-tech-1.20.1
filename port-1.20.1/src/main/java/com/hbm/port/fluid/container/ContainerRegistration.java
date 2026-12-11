package com.hbm.port.fluid.container;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Registration of the fluid container items and the registry bootstrap.
 *
 * <p>{@link com.hbm.port.HbmPort} calls {@link #register(IEventBus)}. Items are registered
 * directly through {@link RegisterEvent} rather than a {@code DeferredRegister} because the
 * container registry has to be bootstrapped at the same moment the items become available.</p>
 *
 * <p>Item ids and capacities are the original ones: {@code fluid_tank_empty/full} and
 * {@code fluid_tank_lead_empty/full} hold 1,000 mB, {@code fluid_barrel_empty/full} 16,000 mB,
 * {@code fluid_pack_empty/full} 32,000 mB (the assembly-machine amount; the pack is not a
 * {@code FluidContainerRegistry} entry in the original either), and
 * {@code canister_empty/full} 1,000 mB. {@code fluid_barrel_infinite} is not ported: it needs
 * {@code ItemInfiniteFluid}, which belongs to a later stage.</p>
 */
public final class ContainerRegistration {
    public static final String TANK_EMPTY = "fluid_tank_empty";
    public static final String TANK_FULL = "fluid_tank_full";
    public static final String TANK_LEAD_EMPTY = "fluid_tank_lead_empty";
    public static final String TANK_LEAD_FULL = "fluid_tank_lead_full";
    public static final String BARREL_EMPTY = "fluid_barrel_empty";
    public static final String BARREL_FULL = "fluid_barrel_full";
    public static final String PACK_EMPTY = "fluid_pack_empty";
    public static final String PACK_FULL = "fluid_pack_full";
    public static final String CANISTER_EMPTY = "canister_empty";
    public static final String CANISTER_FULL = "canister_full";
    public static final String GAS_EMPTY = "gas_empty";
    public static final String GAS_FULL = "gas_full";

    public static final int TANK_CAPACITY = 1_000;
    public static final int TANK_LEAD_CAPACITY = 1_000;
    public static final int BARREL_CAPACITY = 16_000;
    /** The assembly-machine amount of a fluid pack; the original does not register a container for it. */
    public static final int PACK_AMOUNT = 32_000;
    public static final int CANISTER_CAPACITY = 1_000;
    public static final int GAS_CAPACITY = 1_000;

    public static Item FLUID_TANK_EMPTY;
    public static Item FLUID_TANK_FULL;
    public static Item FLUID_TANK_LEAD_EMPTY;
    public static Item FLUID_TANK_LEAD_FULL;
    public static Item FLUID_BARREL_EMPTY;
    public static Item FLUID_BARREL_FULL;
    public static Item FLUID_PACK_EMPTY;
    public static Item FLUID_PACK_FULL;
    public static Item FLUID_CANISTER_EMPTY;
    public static Item FLUID_CANISTER_FULL;
    public static Item GAS_EMPTY_ITEM;
    public static Item GAS_FULL_ITEM;

    private static boolean itemsRegistered;

    private ContainerRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        modBus.addListener(ContainerRegistration::onRegister);
        modBus.addListener(ContainerRegistration::addCreativeItems);
    }

    public static void onRegister(RegisterEvent event) {
        event.register(ForgeRegistries.Keys.ITEMS, helper -> {
            if (itemsRegistered) return;
            itemsRegistered = true;

            FLUID_TANK_EMPTY = add(helper, TANK_EMPTY, new Item(new Item.Properties()));
            FLUID_TANK_FULL = add(helper, TANK_FULL,
                    new FluidContainerItem(new Item.Properties(), TANK_CAPACITY, false, () -> FLUID_TANK_EMPTY));
            FLUID_TANK_LEAD_EMPTY = add(helper, TANK_LEAD_EMPTY, new Item(new Item.Properties()));
            FLUID_TANK_LEAD_FULL = add(helper, TANK_LEAD_FULL,
                    new FluidContainerItem(new Item.Properties(), TANK_LEAD_CAPACITY, false, () -> FLUID_TANK_LEAD_EMPTY));
            FLUID_BARREL_EMPTY = add(helper, BARREL_EMPTY, new Item(new Item.Properties()));
            FLUID_BARREL_FULL = add(helper, BARREL_FULL,
                    new FluidContainerItem(new Item.Properties(), BARREL_CAPACITY, false, () -> FLUID_BARREL_EMPTY));
            FLUID_PACK_EMPTY = add(helper, PACK_EMPTY, new Item(new Item.Properties()));
            FLUID_PACK_FULL = add(helper, PACK_FULL,
                    new FluidContainerItem(new Item.Properties(), PACK_AMOUNT, false, () -> FLUID_PACK_EMPTY));
            FLUID_CANISTER_EMPTY = add(helper, CANISTER_EMPTY, new Item(new Item.Properties()));
            FLUID_CANISTER_FULL = add(helper, CANISTER_FULL,
                    new FluidContainerItem(new Item.Properties(), CANISTER_CAPACITY, true, () -> FLUID_CANISTER_EMPTY));
            GAS_EMPTY_ITEM = add(helper, GAS_EMPTY, new Item(new Item.Properties()));
            GAS_FULL_ITEM = add(helper, GAS_FULL,
                    new FluidContainerItem(new Item.Properties(), GAS_CAPACITY, true, () -> GAS_EMPTY_ITEM));

            FluidContainerRegistry.init();
        });
    }

    private static Item add(RegisterEvent.RegisterHelper<Item> helper, String name, Item item) {
        helper.register(new ResourceLocation(HbmPort.MOD_ID, name), item);
        return item;
    }

    /** {@code ItemFluidTank.getSubItems} and {@code ItemCanister.getSubItems} for the creative tab. */
    public static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.TOOLS_AND_UTILITIES) return;
        if (FLUID_TANK_EMPTY == null) return;

        accept(event, FLUID_TANK_EMPTY);
        accept(event, FLUID_TANK_LEAD_EMPTY);
        accept(event, FLUID_BARREL_EMPTY);
        accept(event, FLUID_PACK_EMPTY);
        accept(event, FLUID_CANISTER_EMPTY);
        accept(event, GAS_EMPTY_ITEM);

        for (HbmFluid fluid : HbmFluids.all()) {
            if (fluid.isNone()) continue;
            accept(event, FluidContainerItem.create(FLUID_TANK_FULL, fluid));
            accept(event, FluidContainerItem.create(FLUID_TANK_LEAD_FULL, fluid));
            accept(event, FluidContainerItem.create(FLUID_BARREL_FULL, fluid));
            accept(event, FluidContainerItem.create(FLUID_PACK_FULL, fluid));
            if (fluid == HbmFluids.FLUE) accept(event, FluidContainerItem.create(GAS_FULL_ITEM, fluid));
        }
    }

    private static void accept(BuildCreativeModeTabContentsEvent event, Item item) {
        accept(event, new ItemStack(item));
    }

    private static void accept(BuildCreativeModeTabContentsEvent event, ItemStack stack) {
        event.accept(stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
    }
}
