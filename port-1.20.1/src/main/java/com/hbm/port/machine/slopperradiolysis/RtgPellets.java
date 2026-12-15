package com.hbm.port.machine.slopperradiolysis;

import java.util.List;
import com.hbm.port.machine.slopperradiolysis.RtgPelletDepletedItem.DepletedRtgMaterial;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.util.RTGUtil} plus the {@code ModItems} pellet table. Every heat value,
 * half-life and decay product is the original one:
 *
 * <ul>
 *   <li>{@code pellet_rtg_radium} 3 HE/t, Ra-227-like 16.0 long half-life, decays to lead</li>
 *   <li>{@code pellet_rtg_weak} 5 HE/t, 1.0 long, lead</li>
 *   <li>{@code pellet_rtg} 10 HE/t, 87.7 medium, lead</li>
 *   <li>{@code pellet_rtg_strontium} 15 HE/t, 29.0 medium, zirconium</li>
 *   <li>{@code pellet_rtg_cobalt} 15 HE/t, 5.3 medium, nickel</li>
 *   <li>{@code pellet_rtg_actinium} 20 HE/t, 21.8 medium, lead</li>
 *   <li>{@code pellet_rtg_americium} 20 HE/t, 4.7 long, neptunium</li>
 *   <li>{@code pellet_rtg_polonium} 50 HE/t, 138.0 short, lead</li>
 *   <li>{@code pellet_rtg_gold} 200 HE/t (rtgDecay default on), 2.7 short, mercury</li>
 *   <li>{@code pellet_rtg_lead} 600 HE/t (rtgDecay default on), 0.3 short, bismuth</li>
 * </ul>
 *
 * <p>The original lifespan formula is {@code (long)(RTGUtil.getLifespan(halfLife, type, false) * 1.5)}
 * with {@code LONG = 48000*100*100}, {@code MEDIUM = 48000*100} and {@code SHORT = 48000} ticks per
 * half-life; it is reproduced here with the same float arithmetic.</p>
 */
public final class RtgPellets {
    public enum HalfLifeType {
        LONG,
        MEDIUM,
        SHORT
    }

    /** One original {@code ModItems} pellet registration. */
    public enum Pellet {
        RADIUM("pellet_rtg_radium", 3, 16.0F, HalfLifeType.LONG, DepletedRtgMaterial.LEAD),
        WEAK("pellet_rtg_weak", 5, 1.0F, HalfLifeType.LONG, DepletedRtgMaterial.LEAD),
        PLUTONIUM("pellet_rtg", 10, 87.7F, HalfLifeType.MEDIUM, DepletedRtgMaterial.LEAD),
        STRONTIUM("pellet_rtg_strontium", 15, 29.0F, HalfLifeType.MEDIUM, DepletedRtgMaterial.ZIRCONIUM),
        COBALT("pellet_rtg_cobalt", 15, 5.3F, HalfLifeType.MEDIUM, DepletedRtgMaterial.NICKEL),
        ACTINIUM("pellet_rtg_actinium", 20, 21.8F, HalfLifeType.MEDIUM, DepletedRtgMaterial.LEAD),
        AMERICIUM("pellet_rtg_americium", 20, 4.7F, HalfLifeType.LONG, DepletedRtgMaterial.NEPTUNIUM),
        POLONIUM("pellet_rtg_polonium", 50, 138.0F, HalfLifeType.SHORT, DepletedRtgMaterial.LEAD),
        GOLD("pellet_rtg_gold", 200, 100, 2.7F, HalfLifeType.SHORT, DepletedRtgMaterial.MERCURY),
        LEAD("pellet_rtg_lead", 600, 200, 0.3F, HalfLifeType.SHORT, DepletedRtgMaterial.BISMUTH);

        public final String id;
        /** Decay-mode heat ({@code ModItems} with {@code VersatileConfig.rtgDecay()} on). */
        public final int heat;
        /** Heat with decay off; only gold (100) and lead (200) differ, per the original conditional. */
        public final int heatNoDecay;
        public final float halfLife;
        public final HalfLifeType halfLifeType;
        public final DepletedRtgMaterial decay;

        Pellet(String id, int heat, float halfLife, HalfLifeType halfLifeType, DepletedRtgMaterial decay) {
            this(id, heat, heat, halfLife, halfLifeType, decay);
        }

        Pellet(String id, int heat, int heatNoDecay, float halfLife, HalfLifeType halfLifeType, DepletedRtgMaterial decay) {
            this.id = id;
            this.heat = heat;
            this.heatNoDecay = heatNoDecay;
            this.halfLife = halfLife;
            this.halfLifeType = halfLifeType;
            this.decay = decay;
        }

        /** {@code (long)(RTGUtil.getLifespan(halfLife, type, false) * 1.5)}. */
        public long lifespan() {
            float life = switch (this.halfLifeType) {
                case LONG -> (48000 * 100 * 100) * this.halfLife;
                case MEDIUM -> (48000 * 100) * this.halfLife;
                case SHORT -> 48000 * this.halfLife;
            };
            return (long) (life * 1.5D);
        }
    }

    private RtgPellets() { }

    /** {@code RTGUtil.updateRTGs}: sums the heat and replaces depleted pellets in place. */
    public static int updateRtgs(List<ItemStack> items, int[] rtgSlots) {
        int newHeat = 0;
        for (int slot : rtgSlots) {
            ItemStack stack = items.get(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof RtgPelletItem pellet)) continue;
            newHeat += pellet.power(stack);
            items.set(slot, pellet.update(stack));
        }
        return newHeat;
    }
}
