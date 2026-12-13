package com.hbm.port.radiation.contamination;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Per-entity contamination list, the capability replacement for the {@code contamination} part of
 * {@code HbmLivingProps}.
 *
 * <p>The original kept the list in the {@code HbmLivingProps} compound as
 * {@code hfr_cont_count} plus one {@code cont_<i>} compound per effect. A Forge capability is the
 * 1.20.1 replacement (the radiation slice already stores {@code hfr_radiation} this way); the
 * capability's own compound keeps the original {@code hfr_cont_count}/{@code cont_<i>} keys, so
 * the inner layout is unchanged. Forge stores the compound under the capability id
 * {@code hbm:contamination} instead of under a {@code HbmLivingProps} parent, the same deviation
 * the radiation capability already documents.</p>
 *
 * <p>The list is returned live, like the original {@code getCont}. Effects are only removed by
 * {@link Contamination#tick} or {@link Contamination#clearContamination}; the original had no
 * size cap.</p>
 */
public final class EntityContamination implements ICapabilitySerializable<CompoundTag> {
    public static final String NBT_COUNT = "hfr_cont_count";
    public static final String NBT_EFFECT_PREFIX = "cont_";

    public static final Capability<EntityContamination> CAPABILITY =
            CapabilityManager.get(new CapabilityToken<>() { });

    private final List<ContaminationEffect> effects = new ArrayList<>();

    /** The capability, or {@code null} for entities without one (non-living entities). */
    @Nullable
    public static EntityContamination get(Entity entity) {
        if (entity == null) return null;
        return entity.getCapability(CAPABILITY).orElse(null);
    }

    /** The live effect list, the original {@code HbmLivingProps.getCont(entity).contamination}. */
    public List<ContaminationEffect> getEffects() {
        return effects;
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        return capability == CAPABILITY ? LazyOptional.of(() -> this).cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt(NBT_COUNT, effects.size());
        for (int i = 0; i < effects.size(); i++) {
            tag.put(NBT_EFFECT_PREFIX + i, effects.get(i).save());
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        effects.clear();
        int count = tag.getInt(NBT_COUNT);
        for (int i = 0; i < count; i++) {
            if (!tag.contains(NBT_EFFECT_PREFIX + i, Tag.TAG_COMPOUND)) continue;
            ContaminationEffect effect = ContaminationEffect.load(
                    tag.getCompound(NBT_EFFECT_PREFIX + i));
            if (effect != null) effects.add(effect);
        }
    }
}
