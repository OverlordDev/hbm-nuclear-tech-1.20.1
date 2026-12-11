package com.hbm.port.fluid.container;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

/**
 * Port of {@code com.hbm.inventory.FluidContainerRegistry}.
 *
 * <p>The registry is keyed by {@link HbmFluid}, not by a numeric metadata value, and the
 * container map is built from {@link HbmFluids#all()} at {@link #init()} time. Only the fluids
 * that exist in the port's internal registry get containers: with {@code NONE}, {@code AIRBLAST},
 * {@code FLUE}, {@code WATER} and {@code STEAM} that is the universal tank (1,000 mB), the lead
 * tank (1,000 mB) and the fluid barrel (16,000 mB) for the four real fluids, plus the vanilla
 * water bucket and water bottle for {@code WATER}. Adding a fluid to {@link HbmFluids} adds its
 * three containers automatically; no per-fluid item list is maintained here.</p>
 *
 * <p>Amounts and matching rules are the original ones: {@link #getContainer(HbmFluid, ItemStack)}
 * finds the empty container of a fluid, {@link #getFluidContent(ItemStack, HbmFluid)} is the
 * amount of a matching full container, {@link #getFullContainer} and {@link #getEmptyContainer}
 * return copies. {@link #getContainers(HbmFluid)} returns an empty list for an unregistered fluid
 * instead of the original's null, which is the only intentional difference and keeps the call
 * sites null-safe.</p>
 *
 * <p>The original also registered water/lava buckets, a water bottle (250 mB) and a few mod
 * buckets. Those reference {@code Fluids.WATER} and {@code Fluids.LAVA}, which do not exist in
 * this port yet; the vanilla entries are registered only when the fluid is present, so no new
 * fluid type is invented and the entries appear automatically once the fluids are added.</p>
 *
 * <p>Forge's {@code FluidUtil} is deliberately not bridged here: a Forge fluid has no stable
 * mapping onto an internal {@link HbmFluid} in this stage, and guessing one would change HBM
 * container behaviour. The API below is the only fill/drain path.</p>
 */
public final class FluidContainerRegistry {
    /** {@code ItemFluidTank} / {@code fluid_tank_full}: 1,000 mB. */
    public static final int TANK_AMOUNT = 1_000;
    /** {@code fluid_tank_lead_full}: 1,000 mB. */
    public static final int LEAD_TANK_AMOUNT = 1_000;
    /** {@code fluid_barrel_full}: 16,000 mB. */
    public static final int BARREL_AMOUNT = 16_000;
    /** {@code gas_full}: 1,000 mB; the original only gives FLUE (and other gaseous fuels) a gas tank. */
    public static final int GAS_AMOUNT = 1_000;

    private static final List<FluidContainer> ALL_CONTAINERS = new ArrayList<>();
    private static final Map<HbmFluid, List<FluidContainer>> CONTAINER_MAP = new HashMap<>();
    private static boolean initialized;

    private FluidContainerRegistry() { }

    /**
     * Builds the container map from the registered {@link HbmFluids} plus the vanilla bucket and
     * bottle entries. Called by {@link ContainerRegistration} after the items exist; idempotent.
     */
    public static void init() {
        if (initialized) return;
        if (ContainerRegistration.FLUID_TANK_EMPTY == null) {
            throw new IllegalStateException("Fluid container items must be registered before FluidContainerRegistry.init()");
        }
        ALL_CONTAINERS.clear();
        CONTAINER_MAP.clear();
        initialized = true;

        registerVanillaContainers();

        for (HbmFluid fluid : HbmFluids.all()) {
            if (fluid.isNone()) continue;
            register(new FluidContainer(FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, fluid),
                    new ItemStack(ContainerRegistration.FLUID_TANK_EMPTY), fluid, TANK_AMOUNT));
            register(new FluidContainer(FluidContainerItem.create(ContainerRegistration.FLUID_TANK_LEAD_FULL, fluid),
                    new ItemStack(ContainerRegistration.FLUID_TANK_LEAD_EMPTY), fluid, LEAD_TANK_AMOUNT));
            register(new FluidContainer(FluidContainerItem.create(ContainerRegistration.FLUID_BARREL_FULL, fluid),
                    new ItemStack(ContainerRegistration.FLUID_BARREL_EMPTY), fluid, BARREL_AMOUNT));
            if (fluid == HbmFluids.FLUE) {
                register(new FluidContainer(FluidContainerItem.create(ContainerRegistration.GAS_FULL_ITEM, fluid),
                        new ItemStack(ContainerRegistration.GAS_EMPTY_ITEM), fluid, GAS_AMOUNT));
            }
        }
    }

    /**
     * The vanilla entries of the original {@code register()}. The water bucket and water bottle
     * are added because {@link HbmFluids#WATER} now exists; the lava bucket waits for a
     * {@code LAVA} type, so no fluid is invented here.
     */
    private static void registerVanillaContainers() {
        HbmFluid water = HbmFluids.fromName("WATER");
        if (!water.isNone()) {
            register(new FluidContainer(new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.BUCKET), water, 1_000));
            register(new FluidContainer(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER),
                    new ItemStack(Items.GLASS_BOTTLE), water, 250));
        }
        HbmFluid lava = HbmFluids.fromName("LAVA");
        if (!lava.isNone()) {
            register(new FluidContainer(new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.BUCKET), lava, 1_000));
        }
    }

    /** {@code FluidContainerRegistry.registerContainer}. {@code NONE} entries are ignored. */
    public static void register(FluidContainer container) {
        if (container == null || container.type == null || container.type.isNone() || container.fullContainer == null) return;
        ALL_CONTAINERS.add(container);
        CONTAINER_MAP.computeIfAbsent(container.type, type -> new ArrayList<>()).add(container);
    }

    /** {@code clearRegistry}; a later {@link #init()} rebuilds the map. */
    public static void clearRegistry() {
        ALL_CONTAINERS.clear();
        CONTAINER_MAP.clear();
        initialized = false;
    }

    /** {@code getContainers(type)}; empty instead of null for an unregistered fluid. */
    public static List<FluidContainer> getContainers(HbmFluid type) {
        List<FluidContainer> containers = CONTAINER_MAP.get(type);
        return containers == null ? List.of() : Collections.unmodifiableList(containers);
    }

    /** Every registered container in registration order. */
    public static List<FluidContainer> allContainers() {
        return Collections.unmodifiableList(ALL_CONTAINERS);
    }

    /**
     * {@code getContainer(type, stack)}: the entry whose <em>empty</em> container matches, used to
     * fill a held empty tank from a machine.
     */
    public static FluidContainer getContainer(HbmFluid type, ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        for (FluidContainer container : getContainers(type)) {
            if (container.matchesEmpty(stack)) return container;
        }
        return null;
    }

    /**
     * The entry matching a full or empty container stack. Full containers are checked first so
     * {@link #getFluid(ItemStack)} and {@link #getAmount(ItemStack)} see the stored fluid.
     */
    public static FluidContainer getContainer(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        for (FluidContainer container : ALL_CONTAINERS) {
            if (container.matchesFull(stack)) return container;
        }
        for (FluidContainer container : ALL_CONTAINERS) {
            if (container.matchesEmpty(stack)) return container;
        }
        return null;
    }

    /** {@code getFluidContent(stack, type)}: mB of a matching full container, else 0. */
    public static int getFluidContent(ItemStack stack, HbmFluid type) {
        if (stack == null || stack.isEmpty()) return 0;
        for (FluidContainer container : getContainers(type)) {
            if (container.matchesFull(stack)) return container.content;
        }
        return 0;
    }

    /** The stored fluid, or {@code NONE} for an empty container. Original name: {@code getFluidType}. */
    public static HbmFluid getFluid(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return HbmFluids.NONE;
        for (FluidContainer container : ALL_CONTAINERS) {
            if (container.matchesFull(stack)) return container.type;
        }
        return HbmFluids.NONE;
    }

    /** Original name of {@link #getFluid(ItemStack)}, kept for call sites copied from 1.7.10. */
    public static HbmFluid getFluidType(ItemStack stack) {
        return getFluid(stack);
    }

    /** {@code getFluidContent} without a type argument: the amount of a full container, else 0. */
    public static int getAmount(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0;
        for (FluidContainer container : ALL_CONTAINERS) {
            if (container.matchesFull(stack)) return container.content;
        }
        return 0;
    }

    /** {@code getFullContainer(empty, type)}: a copy of the full container, or null. */
    public static ItemStack getFullContainer(ItemStack empty, HbmFluid type) {
        FluidContainer container = getContainer(type, empty);
        return container == null ? null : container.fullContainer.copy();
    }

    /** {@code getEmptyContainer(full)}: a copy of the empty container, or null. */
    public static ItemStack getEmptyContainer(ItemStack full) {
        if (full == null || full.isEmpty()) return null;
        for (FluidContainer container : ALL_CONTAINERS) {
            if (container.matchesFull(full)) {
                return container.emptyContainer == null ? null : container.emptyContainer.copy();
            }
        }
        return null;
    }

    public static boolean isContainer(ItemStack stack) {
        return getContainer(stack) != null;
    }

    /**
     * Stack-level fill helper: returns a copy of the full container when {@code empty} is the
     * registered empty container for {@code type} and at least {@code amountAvailable} mB is
     * available, otherwise {@link ItemStack#EMPTY}. Equivalent to the tank check in
     * {@code FluidLoaderStandard.fillItem}.
     */
    public static ItemStack fillContainer(ItemStack empty, HbmFluid type, int amountAvailable) {
        FluidContainer container = getContainer(type, empty);
        if (container == null || amountAvailable < container.content) return ItemStack.EMPTY;
        return container.fullContainer.copy();
    }

    /**
     * Stack-level drain helper: returns a copy of the empty container for a registered full
     * stack, otherwise {@link ItemStack#EMPTY}. The caller is responsible for shrinking the full
     * stack and the tank side of the transfer.
     */
    public static ItemStack drainContainer(ItemStack full) {
        ItemStack empty = getEmptyContainer(full);
        return empty == null ? ItemStack.EMPTY : empty;
    }
}
