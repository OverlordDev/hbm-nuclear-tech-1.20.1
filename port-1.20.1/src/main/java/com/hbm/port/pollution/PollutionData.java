package com.hbm.port.pollution;

import com.hbm.port.api.fluid.trait.PollutionType;
import java.util.Locale;
import net.minecraft.nbt.CompoundTag;

/**
 * Port of {@code PollutionHandler.PollutionData}: the four pollutant values of one 64 x 64 chunk
 * cell. The array order is the original {@link PollutionType} order, and the NBT keys are the
 * lower-case enum names the original wrote ({@code soot}, {@code poison}, {@code heavymetal},
 * {@code fallout}).
 */
public class PollutionData {
    public float[] pollution = new float[PollutionType.values().length];

    public static PollutionData fromNBT(CompoundTag nbt) {
        PollutionData data = new PollutionData();
        for (int i = 0; i < PollutionType.values().length; i++) {
            data.pollution[i] = nbt.getFloat(PollutionType.values()[i].name().toLowerCase(Locale.US));
        }
        return data;
    }

    public void toNBT(CompoundTag nbt) {
        for (int i = 0; i < PollutionType.values().length; i++) {
            nbt.putFloat(PollutionType.values()[i].name().toLowerCase(Locale.US), this.pollution[i]);
        }
    }
}
