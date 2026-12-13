package com.hbm.port.missile.assembly;

import com.hbm.port.missile.assembly.ItemCustomMissilePart.FuelType;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartType;
import javax.annotation.Nullable;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/**
 * The original {@code TileEntityMachineMissileAssembly} slot states and build gate, extracted so
 * the server block entity and the client menu/screen share one implementation.
 *
 * <p>Slot order is the original one: 0 chip, 1 warhead, 2 fuselage, 3 fins, 4 thruster, 5 output.
 * Assembly is instant and free; the original machine has no power or fluid requirement.</p>
 */
public final class MissileAssemblyRules {
    private MissileAssemblyRules() { }

    @Nullable
    private static ItemCustomMissilePart part(Container container, int slot) {
        ItemStack stack = container.getItem(slot);
        return stack.getItem() instanceof ItemCustomMissilePart part ? part : null;
    }

    /** Original {@code chipState}. */
    public static int chipState(Container container) {
        ItemCustomMissilePart part = part(container, MissileAssemblyEntity.SLOT_CHIP);
        return part != null && part.type == PartType.CHIP ? 1 : 0;
    }

    /** Original {@code fuselageState}. */
    public static int fuselageState(Container container) {
        ItemCustomMissilePart part = part(container, MissileAssemblyEntity.SLOT_FUSELAGE);
        return part != null && part.type == PartType.FUSELAGE ? 1 : 0;
    }

    /** Original {@code warheadState}, including the size match and {@code weight <= thrust}. */
    public static int warheadState(Container container) {
        ItemCustomMissilePart warhead = part(container, MissileAssemblyEntity.SLOT_WARHEAD);
        ItemCustomMissilePart fuselage = part(container, MissileAssemblyEntity.SLOT_FUSELAGE);
        ItemCustomMissilePart thruster = part(container, MissileAssemblyEntity.SLOT_THRUSTER);
        if (warhead == null || fuselage == null || thruster == null) return 0;
        if (warhead.type != PartType.WARHEAD || fuselage.type != PartType.FUSELAGE || thruster.type != PartType.THRUSTER) return 0;

        float weight = (Float) warhead.attributes[2];
        float thrust = (Float) thruster.attributes[2];
        return warhead.bottom == fuselage.top && weight <= thrust ? 1 : 0;
    }

    /** Original {@code stabilityState}: -1 when the fin slot is empty, which is allowed. */
    public static int stabilityState(Container container) {
        if (container.getItem(MissileAssemblyEntity.SLOT_FINS).isEmpty()) return -1;
        ItemCustomMissilePart fins = part(container, MissileAssemblyEntity.SLOT_FINS);
        ItemCustomMissilePart fuselage = part(container, MissileAssemblyEntity.SLOT_FUSELAGE);
        if (fins == null || fuselage == null) return 0;
        return fins.top == fuselage.bottom && fins.type == PartType.FINS ? 1 : 0;
    }

    /** Original {@code thrusterState}, including the matching fuel type and fuselage bottom size. */
    public static int thrusterState(Container container) {
        ItemCustomMissilePart thruster = part(container, MissileAssemblyEntity.SLOT_THRUSTER);
        ItemCustomMissilePart fuselage = part(container, MissileAssemblyEntity.SLOT_FUSELAGE);
        if (thruster == null || fuselage == null) return 0;
        if (thruster.type != PartType.THRUSTER || fuselage.type != PartType.FUSELAGE) return 0;
        return thruster.top == fuselage.bottom
                && (FuelType) thruster.attributes[0] == (FuelType) fuselage.attributes[0] ? 1 : 0;
    }

    /** Original {@code canBuild}. */
    public static boolean canBuild(Container container) {
        return container.getItem(MissileAssemblyEntity.SLOT_OUTPUT).isEmpty()
                && chipState(container) == 1
                && warheadState(container) == 1
                && fuselageState(container) == 1
                && thrusterState(container) == 1
                && stabilityState(container) != 0;
    }
}
