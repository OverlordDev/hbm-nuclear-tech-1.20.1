package com.hbm.port.machine.autosawicf;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.items.machine.ItemICFPellet.EnumICFFuel} together with the two lookup
 * tables that {@code ItemICFPellet.init()} fills: {@code fluidMap} and {@code materialMap}.
 *
 * <p>The four numeric columns are the original constructor arguments in declaration order:
 * colour, reaction multiplier, depletion speed and fusing difficulty. All thirteen values and their
 * order are unchanged, because the pellet stores {@code ordinal()} in its NBT.</p>
 *
 * <p>The fluid half of the table is complete: every fluid the original maps is ported. The material
 * half is reduced to the materials whose one-ingot item exists in the port; see
 * {@link #ITEM_FUELS} and {@code merge/autosawicf/NOTES.md}. The original resolved a stack through
 * {@code Mats.getMaterialsFromItem} and required exactly {@code MaterialShapes.INGOT.q(1)} quanta,
 * which is 72 for an ingot as well as for a dust, so both forms are listed here.</p>
 */
public enum IcfFuel {
    HYDROGEN(0x4040FF, 1.00D, 0.85D, 1.00D),
    DEUTERIUM(0x2828CB, 1.25D, 1.00D, 1.00D),
    TRITIUM(0x000092, 1.50D, 1.00D, 1.05D),
    HELIUM3(0xFFF09F, 1.75D, 1.00D, 1.25D),
    HELIUM4(0xFF9B60, 2.00D, 1.00D, 1.50D),
    LITHIUM(0xE9E9E9, 1.25D, 0.85D, 2.00D),
    BERYLLIUM(0xA79D80, 2.00D, 1.00D, 2.50D),
    BORON(0x697F89, 3.00D, 0.50D, 3.50D),
    CARBON(0x454545, 2.00D, 1.00D, 5.00D),
    OXYGEN(0xB4E2FF, 1.25D, 1.50D, 7.50D),
    SODIUM(0xDFE4E7, 3.00D, 0.75D, 8.75D),
    CHLORINE(0xDAE598, 2.50D, 1.00D, 9.25D),
    CALCIUM(0xD2C7A9, 3.00D, 1.00D, 9.75D);

    public final int color;
    public final double reactionMult;
    public final double depletionSpeed;
    public final double fusingDifficulty;

    IcfFuel(int color, double reactionMult, double depletionSpeed, double fusingDifficulty) {
        this.color = color;
        this.reactionMult = reactionMult;
        this.depletionSpeed = depletionSpeed;
        this.fusingDifficulty = fusingDifficulty;
    }

    private static final Map<HbmFluid, IcfFuel> FLUID_FUELS = new LinkedHashMap<>();
    private static final List<Map.Entry<String, IcfFuel>> ITEM_FUELS = new ArrayList<>();

    static {
        FLUID_FUELS.put(HbmFluids.HYDROGEN, HYDROGEN);
        FLUID_FUELS.put(HbmFluids.DEUTERIUM, DEUTERIUM);
        FLUID_FUELS.put(HbmFluids.TRITIUM, TRITIUM);
        FLUID_FUELS.put(HbmFluids.HELIUM3, HELIUM3);
        FLUID_FUELS.put(HbmFluids.HELIUM4, HELIUM4);
        FLUID_FUELS.put(HbmFluids.OXYGEN, OXYGEN);
        FLUID_FUELS.put(HbmFluids.CHLORINE, CHLORINE);

        item("lithium", LITHIUM);
        item("powder_lithium", LITHIUM);
        item("ingot_beryllium", BERYLLIUM);
        item("powder_beryllium", BERYLLIUM);
        item("ingot_boron", BORON);
        item("powder_boron", BORON);
        item("ingot_graphite", CARBON);
        item("ingot_calcium", CALCIUM);
        item("powder_calcium", CALCIUM);
    }

    private static void item(String id, IcfFuel fuel) {
        ITEM_FUELS.add(Map.entry("hbm:" + id, fuel));
    }

    /** {@code ItemICFPellet.fluidMap.get(type)}; {@code null} when the fluid is not an ICF fuel. */
    public static IcfFuel fromFluid(HbmFluid fluid) {
        return FLUID_FUELS.get(fluid);
    }

    /** {@code ItemICFPellet.materialMap.get(mat.material)} for one ingot of an item. */
    public static IcfFuel fromItem(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (Map.Entry<String, IcfFuel> entry : ITEM_FUELS) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(entry.getKey()));
            if (item != null && stack.is(item)) return entry.getValue();
        }
        return null;
    }

    /** All item ids of the material half, in table order, for the data audit test. */
    public static List<String> itemFuelIds() {
        List<String> ids = new ArrayList<>();
        for (Map.Entry<String, IcfFuel> entry : ITEM_FUELS) ids.add(entry.getKey());
        return ids;
    }

    /** The thirteen enum names in ordinal order, for the data audit test. */
    public static List<String> names() {
        List<String> names = new ArrayList<>();
        for (IcfFuel fuel : values()) names.add(fuel.name());
        return names;
    }
}
