package com.hbm.port.machine.gascent;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of {@code com.hbm.inventory.recipes.GasCentrifugeRecipes}.
 *
 * <p>{@link PseudoFluidType} keeps every constant and value of the original inner class:
 * {@code NONE}, {@code HEUF6}, {@code MEUF6}, {@code LEUF6}, {@code NUF6}, {@code PF6},
 * {@code MUD_HEAVY} and {@code MUD}, with the original consumed/produced amounts, output stage,
 * high-speed flag and item outputs. A centrifuge consumes the current tank's
 * {@code fluidConsumed}, adds {@code fluidProduced} to its output tank and inserts the item
 * outputs; when its output tank is cascaded into a neighbour, the neighbour's input becomes this
 * type and the neighbour's output becomes {@code outputFluid}.</p>
 *
 * <p>Two port differences, both forced by scope: the original stored {@link ItemStack}s in the
 * type table, here the item ids are stored and resolved lazily so class loading never touches the
 * item registry before it is frozen; and {@code Fluids.WATZ}, which feeds {@code MUD}, is not
 * ported, so only the two hexafluoride conversions exist. The pseudo types themselves and the NEI
 * display recipes are complete, including the {@code powder_iron} output of {@code MUD_HEAVY},
 * which resolves to nothing until that item is ported.</p>
 *
 * <p>The original NEI table {@code gasCent} keyed a {@code FluidStack} without equals/hashCode, so
 * the two 1,200 mB UF6 entries both survive; they are kept here in declaration order. Its WATZ
 * entry is omitted together with the fluid.</p>
 */
public final class GasCentrifugeRecipes {
    /** {@code fluidConversions}: real fluid to the first pseudo-fluid stage. */
    public static final Map<HbmFluid, PseudoFluidType> fluidConversions = new HashMap<>();
    /** The original {@code gasCent} display table, in {@code put} order. */
    private static final List<DisplayRecipe> DISPLAY = new ArrayList<>();

    /**
     * Port of the original inner class. {@code fluidConsumed}, {@code fluidProduced},
     * {@code outputFluid}, {@code isHighSpeed} and {@code output} are the original fields; the
     * {@code id} is added for the menu sync and is the declaration order.
     */
    public static final class PseudoFluidType {
        /** {@code HashMap<String, PseudoFluidType> types}. */
        public static final Map<String, PseudoFluidType> types = new LinkedHashMap<>();

        /** {@code NONE}: empty tank, no recipe, null output array. */
        public static final PseudoFluidType NONE = new PseudoFluidType("NONE", 0, 0, null, false, (Output[]) null);
        /** 300 in, 1 mB out, to NONE, high-speed only: 2 x U238, 1 x U235, 1 x fluorite. */
        public static final PseudoFluidType HEUF6 = new PseudoFluidType("HEUF6", 300, 0, NONE, true,
                new Output("nugget_u238", 2), new Output("nugget_u235", 1), new Output("fluorite", 1));
        /** 200 in, 100 out, to HEUF6: 1 x U238. */
        public static final PseudoFluidType MEUF6 = new PseudoFluidType("MEUF6", 200, 100, HEUF6, false,
                new Output("nugget_u238", 1));
        /** 300 in, 200 out, to MEUF6: 1 x U238 and 1 x fluorite. */
        public static final PseudoFluidType LEUF6 = new PseudoFluidType("LEUF6", 300, 200, MEUF6, false,
                new Output("nugget_u238", 1), new Output("fluorite", 1));
        /** 400 in, 300 out, to LEUF6: 1 x U238. The UF6 start of the uranium chain. */
        public static final PseudoFluidType NUF6 = new PseudoFluidType("NUF6", 400, 300, LEUF6, false,
                new Output("nugget_u238", 1));
        /** 300 in, 1 mB out, to NONE: 1 x Pu238, 2 x Pu mix, 1 x fluorite. The PUF6 start. */
        public static final PseudoFluidType PF6 = new PseudoFluidType("PF6", 300, 0, NONE, false,
                new Output("nugget_pu238", 1), new Output("nugget_pu_mix", 2), new Output("fluorite", 1));
        /** 500 in, 1 mB out, to NONE: 1 x iron powder, 1 x dust, 1 x tiny nuclear waste. */
        public static final PseudoFluidType MUD_HEAVY = new PseudoFluidType("MUD_HEAVY", 500, 0, NONE, false,
                new Output("powder_iron", 1), new Output("dust", 1), new Output("nuclear_waste_tiny", 1));
        /** 1,000 in, 500 out, to MUD_HEAVY: 1 x lead powder and 1 x dust. The WATZ start. */
        public static final PseudoFluidType MUD = new PseudoFluidType("MUD", 1000, 500, MUD_HEAVY, false,
                new Output("powder_lead", 1), new Output("dust", 1));

        /** {@code public String name}: the constant id, also the NBT and lang suffix. */
        public final String name;
        private final int id;
        private final int fluidConsumed;
        private final int fluidProduced;
        private final PseudoFluidType outputFluid;
        private final boolean isHighSpeed;
        private final Output[] outputs;

        private PseudoFluidType(String name, int fluidConsumed, int fluidProduced, PseudoFluidType outputFluid,
                boolean isHighSpeed, Output... outputs) {
            this.name = name;
            this.id = types.size();
            this.fluidConsumed = fluidConsumed;
            this.fluidProduced = fluidProduced;
            this.outputFluid = outputFluid;
            this.isHighSpeed = isHighSpeed;
            this.outputs = outputs;
            types.put(name, this);
        }

        public int getId() { return this.id; }
        public int getFluidConsumed() { return this.fluidConsumed; }
        public int getFluidProduced() { return this.fluidProduced; }
        public PseudoFluidType getOutputType() { return this.outputFluid; }
        public boolean getIfHighSpeed() { return this.isHighSpeed; }

        /** {@code getOutput()}: fresh stacks in the original order; {@code null} only for NONE. */
        public ItemStack[] getOutput() {
            if (this.outputs == null) return null;
            ItemStack[] stacks = new ItemStack[this.outputs.length];
            int size = 0;
            for (Output output : this.outputs) {
                Item item = GasCentrifugeRecipes.item(output.item());
                if (item == null) continue;
                stacks[size++] = new ItemStack(item, output.count());
            }
            return size == stacks.length ? stacks : Arrays.copyOf(stacks, size);
        }

        /** The original raw output array, including items that are not ported yet. */
        public List<Output> getOutputDefinitions() {
            return this.outputs == null ? null : List.of(this.outputs);
        }

        /** {@code hbmpseudofluid.<lowercase name>}. */
        public String getTranslationKey() { return "hbmpseudofluid." + this.name.toLowerCase(Locale.US); }
        /** {@code getName()} without the client-only translation table. */
        public Component getDisplayName() { return Component.translatable(this.getTranslationKey()); }

        @Override public String toString() { return this.name; }

        /** One original {@code ItemStack(ModItems.x, count)} entry. */
        public record Output(String item, int count) { }

        /** {@code types.get(name)}; the caller falls back to NONE. */
        public static PseudoFluidType byName(String name) {
            return types.getOrDefault(name, NONE);
        }

        /** Inverse of {@link #getId()}; unknown ids fall back to NONE. */
        public static PseudoFluidType byId(int id) {
            for (PseudoFluidType type : types.values()) if (type.id == id) return type;
            return NONE;
        }
    }

    static {
        // from GasCentrifugeRecipes.register(); Fluids.WATZ is not ported.
        fluidConversions.put(HbmFluids.UF6, PseudoFluidType.NUF6);
        fluidConversions.put(HbmFluids.PUF6, PseudoFluidType.PF6);

        DISPLAY.add(new DisplayRecipe(HbmFluids.UF6, 1_200, List.of(
                new PseudoFluidType.Output("nugget_u238", 11), new PseudoFluidType.Output("nugget_u235", 1),
                new PseudoFluidType.Output("fluorite", 4)), true, 4));
        DISPLAY.add(new DisplayRecipe(HbmFluids.UF6, 1_200, List.of(
                new PseudoFluidType.Output("nugget_u238", 6), new PseudoFluidType.Output("nugget_uranium_fuel", 6),
                new PseudoFluidType.Output("fluorite", 4)), false, 2));
        DISPLAY.add(new DisplayRecipe(HbmFluids.PUF6, 900, List.of(
                new PseudoFluidType.Output("nugget_pu238", 3), new PseudoFluidType.Output("nugget_pu_mix", 6),
                new PseudoFluidType.Output("fluorite", 3)), false, 1));
        // The original new FluidStack(1000, Fluids.WATZ) entry is omitted: WATZ is not ported.
    }

    private GasCentrifugeRecipes() { }

    /** The original {@code getGasCentrifugeRecipes()} content, without the NEI item wrapper. */
    public static List<DisplayRecipe> displayRecipes() {
        return List.copyOf(DISPLAY);
    }

    /** Resolves an original {@code ModItems} id; {@code null} when that item is not ported yet. */
    public static Item item(String name) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, name));
        return item == Items.AIR ? null : item;
    }

    /** Resolves an original item id to a stack, or {@link ItemStack#EMPTY} when it is not ported. */
    public static ItemStack stack(String name, int count) {
        Item item = item(name);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    /**
     * One row of the original {@code gasCent} NEI table: fluid input, item outputs, whether the
     * high-speed upgrade is required, and how many centrifuges the cascade needs.
     */
    public record DisplayRecipe(HbmFluid input, int inputAmount, List<PseudoFluidType.Output> outputs,
            boolean highSpeed, int centrifuges) { }
}
