package com.hbm.port.api.fluid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry of the types used by the UNINOS fluid network: port of the type table of
 * {@code com.hbm.inventory.fluid.Fluids}, restricted to the fluids stage 1 needs.
 *
 * <p>{@link #NONE}, {@link #AIRBLAST}, {@link #FLUE}, {@link #WATER}, {@link #STEAM},
 * {@link #SPENTSTEAM}, {@link #OIL} and {@link #GAS} exist. Adding the full 1.7.10 table would
 * register ~150 ids that no ported machine can use yet; further fluids are added together with the
 * machines that consume them. Ids are assigned in declaration order and never reused, so
 * {@link #NONE} is 0, {@link #AIRBLAST} is 1, {@link #FLUE} is 2, {@link #WATER} is 3,
 * {@link #STEAM} is 4, {@link #SPENTSTEAM} is 5, {@link #OIL} is 6 and {@link #GAS} is 7.</p>
 *
 * <p>This is not the Forge fluid registry. {@code com.hbm.port.fluid.HbmFluids} registers the
 * Forge {@code Fluid}/{@code FluidType} objects used by the blast furnace and by external pipes;
 * this class is the internal id used by {@link com.hbm.port.fluid.HbmFluidTank}, the network keys
 * and the duct NBT. The two layers are intentionally independent until a barrel/machine bridge
 * maps one onto the other.</p>
 */
public final class HbmFluids {
    private static final List<HbmFluid> FLUIDS = new ArrayList<>();
    private static final Map<Integer, HbmFluid> BY_ID = new HashMap<>();
    private static final Map<String, HbmFluid> BY_NAME = new HashMap<>();

    /** {@code Fluids.NONE}, colour and all; networks are never created for it. */
    public static final HbmFluid NONE = create("NONE", 0x888888, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.AIRBLAST}: hot blast air for the blast furnace. */
    public static final HbmFluid AIRBLAST = create("AIRBLAST", 0xFFDADA, 1_200);
    /** {@code Fluids.FLUE}: flue gas leaving the blast furnace. */
    public static final HbmFluid FLUE = create("FLUE", 0x131313, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.WATER}: colour 0x3333FF, room temperature, UNSIPHONABLE in the original. */
    public static final HbmFluid WATER = create("WATER", 0x3333FF, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.STEAM}: colour 0xE5E5E5, 100 C, GASEOUS and UNSIPHONABLE in the original. */
    public static final HbmFluid STEAM = create("STEAM", 0xE5E5E5, 100);
    /**
     * {@code Fluids.SPENTSTEAM}: colour 0x445772, room temperature, NOCON and GASEOUS in the
     * original ({@code new FluidType("SPENTSTEAM", 0x445772, 2, 0, 0, NONE)} with no
     * {@code setTemp}, so it keeps {@code FluidType.ROOM_TEMPERATURE}).
     */
    public static final HbmFluid SPENTSTEAM = create("SPENTSTEAM", 0x445772, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.OIL}: colour 0x020202, room temperature. The original constructor arguments
     * {@code (2, 1, 0)} only describe flammability/viscosity traits, which the port's reduced
     * {@link HbmFluid} does not model.
     */
    public static final HbmFluid OIL = create("OIL", 0x020202, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.GAS}: colour 0xFFFEED, room temperature. Like OIL, the original
     * {@code (1, 4, 1)} arguments are the gaseous/flammable traits not kept by the port.
     */
    public static final HbmFluid GAS = create("GAS", 0xFFFEED, HbmFluid.ROOM_TEMPERATURE);

    private HbmFluids() { }

    private static HbmFluid create(String name, int color, int temperature) {
        if (BY_NAME.containsKey(name)) throw new IllegalStateException("Duplicate fluid name " + name);
        HbmFluid fluid = new HbmFluid(FLUIDS.size(), name, color, temperature);
        FLUIDS.add(fluid);
        BY_ID.put(fluid.getId(), fluid);
        BY_NAME.put(name, fluid);
        return fluid;
    }

    /** {@code Fluids.fromID}: unknown ids resolve to {@link #NONE}. */
    public static HbmFluid fromId(int id) {
        return BY_ID.getOrDefault(id, NONE);
    }

    /** {@code Fluids.fromName}: unknown names resolve to {@link #NONE}. */
    public static HbmFluid fromName(String name) {
        if (name == null) return NONE;
        return BY_NAME.getOrDefault(name, NONE);
    }

    public static List<HbmFluid> all() {
        return Collections.unmodifiableList(FLUIDS);
    }
}
