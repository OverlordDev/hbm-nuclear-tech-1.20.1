package com.hbm.port.radiation.contamination;

import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;

/**
 * Port of the contamination half of {@code HbmLivingProps} and of
 * {@code EntityEffectHandler.handleContamination}.
 *
 * <p>The original "contamination" is not a scalar: it is a list of
 * {@link ContaminationEffect}s attached to a living entity. Each server tick the list is walked,
 * every effect adds its current {@code getRad()} through
 * {@code ContaminationUtil.contaminate(..., ignoreArmor ? RAD_BYPASS : CREATIVE, rad)} and then
 * loses one tick of duration; effects at zero are removed. Because the rad is read before the
 * decrement, an effect with {@code maxRad = 1} over 200 ticks applies {@code 1} on the first tick,
 * {@code 0.005} on the last, and {@code 100.5} RAD in total.</p>
 *
 * <p>Interactions, as in the original: contamination adds to the entity radiation dose and to the
 * environmental {@code radEnv} counter, so it reaches the geiger reading and every radiation
 * sickness threshold (200/400/600/800/1000). The dose addition is multiplied by
 * {@code 10^-resistance} for normal effects and is unmodified for {@code ignoreArmor} effects.
 * Radiation does not create contamination effects; the only original producer was
 * {@code BlockFallout.onBlockClicked} adding {@code new ContaminationEffect(1F, 200, false)}, and
 * that block is not in this port. Radaway reduces the dose only and leaves the effects running.
 * The decon shower clears the whole list.</p>
 *
 * <p>The original method was {@code HbmLivingProps.getCont}/{@code addCont}; the descriptive
 * names here are the same list operations. None of these methods is gated by
 * {@code RadiationConfig.enableContamination}, matching the original, where the list still ticked
 * down while the config blocked the dose increment.</p>
 */
public final class Contamination {
    /** {@code EntityEffectHandler.handleContamination}, called from the living tick. */
    public static void tick(LivingEntity entity) {
        if (entity.level().isClientSide) return;
        EntityContamination data = EntityContamination.get(entity);
        if (data == null || data.getEffects().isEmpty()) return;

        List<ContaminationEffect> expired = new ArrayList<>();
        for (ContaminationEffect effect : data.getEffects()) {
            RadiationContamination.contaminate(entity, effect.ignoresArmor()
                    ? ContaminationType.RAD_BYPASS : ContaminationType.CREATIVE, effect.getRad());
            if (effect.tick()) expired.add(effect);
        }
        data.getEffects().removeAll(expired);
    }

    /** {@code HbmLivingProps.getCont}: the live list, empty for an entity without the capability. */
    public static List<ContaminationEffect> getContamination(LivingEntity entity) {
        EntityContamination data = EntityContamination.get(entity);
        return data == null ? List.of() : data.getEffects();
    }

    /** Replaces the live list; the original had no setter, this is the port's API surface. */
    public static void setContamination(LivingEntity entity, List<ContaminationEffect> effects) {
        EntityContamination data = EntityContamination.get(entity);
        if (data == null) return;
        data.getEffects().clear();
        data.getEffects().addAll(effects);
    }

    /** {@code HbmLivingProps.addCont}. */
    public static void addContamination(LivingEntity entity, ContaminationEffect effect) {
        EntityContamination data = EntityContamination.get(entity);
        if (data != null) data.getEffects().add(effect);
    }

    /** {@code HbmLivingProps.getCont(entity).clear()}, used by the decon shower. */
    public static void clearContamination(LivingEntity entity) {
        EntityContamination data = EntityContamination.get(entity);
        if (data != null) data.getEffects().clear();
    }

    private Contamination() { }
}
