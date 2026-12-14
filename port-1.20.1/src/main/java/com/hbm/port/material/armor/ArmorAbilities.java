package com.hbm.port.material.armor;

import com.hbm.port.material.hazmat.HazmatProtection;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;

/**
 * Port of the full-set ability fields of {@code ArmorFSB}: {@code effects}, {@code radResist},
 * {@code noHelmet}, {@code hardLanding}, {@code reinforcedChest}, {@code dashCount},
 * {@code stepSize}, the {@code step}/{@code jump}/{@code fall} sound ids and the hazard classes.
 *
 * <p>1.7.10 stored one copy of those fields on every piece and cloned them with
 * {@code cloneStats}, but once the set was worn only the chestplate's copy was read. The port
 * keeps one shared immutable instance per set and hangs it on every piece of that set, which is
 * the same values read from the same place. The values are the ones configured in
 * {@code ModItemsArmor} and {@code ModItems}; none of them is re-derived here.</p>
 *
 * <p>Presentation-only fields are carried as data but not acted on:
 * {@code dashCount} drove the {@code HbmPlayerProps} stamina and keybind of
 * {@code EntityEffectHandler} (the port has no player props), and the step/jump/fall ids drove
 * the client sound player of {@code ModEventHandlerClient} plus the
 * {@code nextStepDistance} reflection of {@code ArmorFSB.steppy} (the port has neither the
 * {@code hbm:step.*} sound events nor the assets). {@code hazardClasses} fed
 * {@code ArmorRegistry}/{@code ArmorUtil} danger checks, which this port does not have yet.
 * VATS, thermal sight, the geiger sound and HUD, the helmet overlay, the part-hiding set and the
 * tooltip lines of {@code ArmorFSB.addInformation} are not modelled either.</p>
 *
 * <p>Which pieces count is decided by {@link #wornSet(Player)}: the chestplate must belong to a
 * set, the other pieces must be the same material and enabled, and a {@code noHelmet} set
 * (PaA, the only one in this port) ignores the helmet slot exactly like
 * {@code ArmorFSB.hasFSBArmor} did.</p>
 */
public final class ArmorAbilities {
    /** {@code PotionEffect} as configured by {@code ArmorFSB.addEffect}. */
    public record Effect(MobEffect effect, int duration, int amplifier) { }

    /** {@code com.hbm.util.ArmorRegistry.HazardClass}, in the original order. */
    public enum HazardClass {
        GAS_LUNG, GAS_MONOXIDE, GAS_INERT, PARTICLE_COARSE, PARTICLE_FINE, BACTERIA, GAS_BLISTERING, SAND, LIGHT
    }

    /** The defaults of a plain {@code ArmorFSB} piece: no bonus at all. */
    public static final ArmorAbilities NONE = builder().build();

    private static final EquipmentSlot[] ALL_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final EquipmentSlot[] NO_HELMET_SLOTS = {
            EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final List<Effect> effects;
    private final Set<HazardClass> hazardClasses;
    private final double radiationResistance;
    private final boolean noHelmet;
    private final boolean hardLanding;
    private final boolean reinforcedChest;
    private final int dashCount;
    private final int stepSize;
    private final String stepSound;
    private final String jumpSound;
    private final String fallSound;

    private ArmorAbilities(Builder builder) {
        this.effects = List.copyOf(builder.effects);
        this.hazardClasses = Collections.unmodifiableSet(EnumSet.copyOf(builder.hazardClasses));
        this.radiationResistance = builder.radiationResistance;
        this.noHelmet = builder.noHelmet;
        this.hardLanding = builder.hardLanding;
        this.reinforcedChest = builder.reinforcedChest;
        this.dashCount = builder.dashCount;
        this.stepSize = builder.stepSize;
        this.stepSound = builder.stepSound;
        this.jumpSound = builder.jumpSound;
        this.fallSound = builder.fallSound;
    }

    public static Builder builder() {
        return new Builder();
    }

    public List<Effect> effects() {
        return effects;
    }

    public Set<HazardClass> hazardClasses() {
        return hazardClasses;
    }

    /** {@code ArmorFSB.radResist}, the full-set {@code HazmatRegistry} coefficient. */
    public double radiationResistance() {
        return radiationResistance;
    }

    public boolean noHelmet() {
        return noHelmet;
    }

    public boolean hardLanding() {
        return hardLanding;
    }

    public boolean reinforcedChest() {
        return reinforcedChest;
    }

    public int dashCount() {
        return dashCount;
    }

    public int stepSize() {
        return stepSize;
    }

    public String stepSound() {
        return stepSound;
    }

    public String jumpSound() {
        return jumpSound;
    }

    public String fallSound() {
        return fallSound;
    }

    /** True when the original left every ability field at its default. */
    public boolean isEmpty() {
        return effects.isEmpty() && hazardClasses.isEmpty() && radiationResistance == 0D && !noHelmet
                && !hardLanding && !reinforcedChest && dashCount == 0 && stepSize == 0
                && stepSound == null && jumpSound == null && fallSound == null;
    }

    /** {@code setRadResist}'s per-slot {@code HazmatRegistry} entry. */
    public double resistanceFor(ArmorItem.Type type) {
        return radiationResistance * HazmatProtection.share(type);
    }

    /**
     * {@code ArmorFSB.hasFSBArmor}: the chestplate supplies the set, every other required piece
     * is the same material and still enabled. Returns {@code null} when the set is not complete.
     */
    public static ArmorAbilities wornSet(Player player) {
        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chestStack.getItem() instanceof HbmArmorItem chest)) return null;
        ArmorAbilities abilities = chest.getAbilities();
        for (EquipmentSlot slot : abilities.noHelmet ? NO_HELMET_SLOTS : ALL_SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof HbmArmorItem piece)) return null;
            if (piece.getMaterial() != chest.getMaterial()) return null;
            if (!piece.isArmorEnabled(stack)) return null;
        }
        return abilities;
    }

    /** {@code ArmorFSB.hasFSBArmor}, as a boolean. */
    public static boolean hasFullSet(Player player) {
        return wornSet(player) != null;
    }

    /** Mirrors the fluent setters of {@code ArmorFSB} so a set reads the same as its original. */
    public static final class Builder {
        private final List<Effect> effects = new ArrayList<>();
        private final Set<HazardClass> hazardClasses = EnumSet.noneOf(HazardClass.class);
        private double radiationResistance;
        private boolean noHelmet;
        private boolean hardLanding;
        private boolean reinforcedChest;
        private int dashCount;
        private int stepSize;
        private String stepSound;
        private String jumpSound;
        private String fallSound;

        public Builder addEffect(MobEffect effect, int duration, int amplifier) {
            effects.add(new Effect(effect, duration, amplifier));
            return this;
        }

        public Builder setRadResist(double radiationResistance) {
            this.radiationResistance = radiationResistance;
            return this;
        }

        public Builder setNoHelmet(boolean noHelmet) {
            this.noHelmet = noHelmet;
            return this;
        }

        public Builder setHasHardLanding(boolean hardLanding) {
            this.hardLanding = hardLanding;
            return this;
        }

        public Builder setReinforcedChest() {
            this.reinforcedChest = true;
            return this;
        }

        public Builder setDashCount(int dashCount) {
            this.dashCount = dashCount;
            return this;
        }

        public Builder setStepSize(int stepSize) {
            this.stepSize = stepSize;
            return this;
        }

        public Builder setStep(String sound) {
            this.stepSound = sound;
            return this;
        }

        public Builder setJump(String sound) {
            this.jumpSound = sound;
            return this;
        }

        public Builder setFall(String sound) {
            this.fallSound = sound;
            return this;
        }

        public Builder setHazardClass(HazardClass... classes) {
            Collections.addAll(hazardClasses, classes);
            return this;
        }

        public ArmorAbilities build() {
            return new ArmorAbilities(this);
        }
    }
}
