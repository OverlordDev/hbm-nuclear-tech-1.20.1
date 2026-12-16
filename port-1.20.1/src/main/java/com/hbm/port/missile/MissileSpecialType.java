package com.hbm.port.missile;

import com.hbm.port.HbmPort;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.missile.MissileItem.MissileFormFactor;
import com.hbm.port.missile.MissileItem.MissileFuel;
import com.hbm.port.missile.MissileItem.MissileTier;
import com.hbm.port.nuke.NukeConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The special missile profiles of {@code EntityMissileTier0/1/2}, {@code EntityMissileStealth},
 * {@code EntityMissileShuttle} and {@code EntityMissileDoomsdayRusted}, plus the ABM item row.
 * Appended after {@link Missile4Type} in {@link MissileProfiles} so every earlier index is
 * untouched. Values (tier, form factor, fuel, explosions, debris) are the original literals.
 */
public enum MissileSpecialType implements MissileProfile {
    /** {@code ModItems.missile_anti_ballistic}: ABM form factor, tier 1, solid; launches {@code entity_missile_anti}. */
    ANTI_BALLISTIC("missile_anti_ballistic", MissileTier.TIER1, MissileFormFactor.ABM, MissileFuel.SOLID,
            MissileType.Effect.ABM, 0F, 0, false, 0, true),
    /** {@code EntityMissileEMP}: 50 block EMP + EMP blast wave. */
    EMP("missile_emp", MissileTier.TIER0, MissileFormFactor.MICRO, MissileFuel.SOLID,
            MissileType.Effect.EMP_WAVE, 50F, 0, false, 0, true),
    /** {@code EntityMissileEMPStrong}: tier 2, spawns the 10 minute {@code EntityEMP} machine killer. */
    EMP_STRONG("missile_emp_strong", MissileTier.TIER2, MissileFormFactor.STRONG, MissileFuel.KEROSENE_PEROXIDE,
            MissileType.Effect.EMP_LOGIC, 0F, 0, false, 0, true),
    /** {@code EntityMissileTaint}: 5F explosion + 100 taint blocks in an 11^3 cube. */
    TAINT("missile_taint", MissileTier.TIER0, MissileFormFactor.MICRO, MissileFuel.SOLID,
            MissileType.Effect.TAINT, 5F, 0, true, 100, true),
    /** {@code EntityMissileMicro}: {@code ExplosionNukeSmall.PARAMS_HIGH} (MK5 at fatman radius 35). */
    MICRONUCLEAR("missile_micro", MissileTier.TIER0, MissileFormFactor.MICRO, MissileFuel.SOLID,
            MissileType.Effect.MICRO_NUKE, 35F, 0, false, 0, true),
    /** {@code EntityMissileBHole}: 1.5F explosion + {@code EntityBlackHole(1.5F)}. */
    BLACKHOLE("missile_bhole", MissileTier.TIER0, MissileFormFactor.MICRO, MissileFuel.SOLID,
            MissileType.Effect.BLACKHOLE, 1.5F, 0, true, 0, true),
    /** {@code EntityMissileSchrabidium}: MK3 Fleija at {@code BombConfig.aSchrabRadius} + cloud. */
    SCHRABIDIUM("missile_schrabidium", MissileTier.TIER0, MissileFormFactor.MICRO, MissileFuel.SOLID,
            MissileType.Effect.SCHRABIDIUM, 20F, 0, false, 0, true),
    /** {@code EntityMissileStealth}: standard 20F/24 explosion, invisible to radar. */
    STEALTH("missile_stealth", MissileTier.TIER1, MissileFormFactor.STRONG, MissileFuel.KEROSENE_PEROXIDE,
            MissileType.Effect.STANDARD, 20F, 24, false, 0, true),
    /** {@code EntityMissileShuttle}: OTHER form factor, KEROSENE_PEROXIDE, 20F resolution 64 explosion. */
    SHUTTLE("missile_shuttle", MissileTier.TIER3, MissileFormFactor.OTHER, MissileFuel.KEROSENE_PEROXIDE,
            MissileType.Effect.SHUTTLE, 20F, 64, false, 0, true),
    /** {@code EntityMissileDoomsdayRusted}: tier 4, not launchable from pads, fired by the rusted pad. */
    DOOMSDAY_RUSTED("missile_doomsday_rusted", MissileTier.TIER4, MissileFormFactor.ATLAS, MissileFuel.JETFUEL_LOXY,
            MissileType.Effect.NUKE, 100F, 0, false, 0, false);

    private final String id;
    private final MissileTier tier;
    private final MissileFormFactor formFactor;
    private final MissileFuel fuel;
    private final MissileType.Effect effect;
    private final float radius;
    private final int resolution;
    private final boolean fire;
    private final int count;
    private final boolean launchable;

    MissileSpecialType(String id, MissileTier tier, MissileFormFactor formFactor, MissileFuel fuel,
            MissileType.Effect effect, float radius, int resolution, boolean fire, int count, boolean launchable) {
        this.id = id;
        this.tier = tier;
        this.formFactor = formFactor;
        this.fuel = fuel;
        this.effect = effect;
        this.radius = radius;
        this.resolution = resolution;
        this.fire = fire;
        this.count = count;
        this.launchable = launchable;
    }

    @Override public String id() { return this.id; }
    @Override public MissileTier tier() { return this.tier; }
    @Override public MissileFormFactor formFactor() { return this.formFactor; }
    @Override public MissileFuel fuel() { return this.fuel; }
    @Override public int fuelCap() { return this.fuel.defaultCap; }
    @Override public boolean launchable() { return this.launchable; }
    @Override public MissileType.Effect effect() { return this.effect; }
    @Override public boolean stealth() { return this == STEALTH; }

    @Override
    public float radius() {
        return switch (this) {
            case MICRONUCLEAR -> HbmConfig.fatmanRadius();
            case SCHRABIDIUM -> HbmConfig.aSchrabRadius();
            case DOOMSDAY_RUSTED -> HbmConfig.missileRadius();
            default -> this.radius;
        };
    }

    @Override public int resolution() { return this.resolution; }
    @Override public boolean fire() { return this.fire; }
    @Override public int count() { return this.count; }
    @Override public int falloutAdd() { return this == DOOMSDAY_RUSTED ? NukeConfig.DOOMSDAY_FALLOUT_ADD : 0; }

    @Override
    public List<ItemStack> debris() {
        if (this == DOOMSDAY_RUSTED) return List.of();
        List<ItemStack> list = new ArrayList<>();
        if (this == EMP_STRONG) {
            list.add(stack("plate_steel", 10));
            list.add(stack("plate_titanium", 6));
            list.add(stack("thruster_medium", 1));
        } else if (this == STEALTH) {
            list.add(stack("bolt_steel", 4));
        } else if (this == SHUTTLE) {
            list.add(stack("plate_steel", 8));
            list.add(stack("thruster_medium", 2));
            list.add(stack("canister_empty", 1));
            list.add(new ItemStack(Items.GLASS_PANE, 2));
        } else {
            /* EntityMissileTier0.getDebris: wire_fine + shell are the aluminium variants in the port. */
            list.add(stack("wire_fine_aluminium", 4));
            list.add(stack("plate_titanium", 4));
            list.add(stack("shell_aluminium", 2));
            list.add(stack("ducttape", 1));
        }
        list.removeIf(ItemStack::isEmpty);
        return list;
    }

    @Override
    public ItemStack rareDrop() {
        return switch (this) {
            case ANTI_BALLISTIC, SCHRABIDIUM, DOOMSDAY_RUSTED -> ItemStack.EMPTY;
            case EMP -> stack("emp_bomb", 1);
            case EMP_STRONG -> stack("warhead_generic_medium", 1);
            case TAINT -> stack("powder_spark_mix", 1);
            case MICRONUCLEAR -> stack("ammo_nuke_high", 1);
            case BLACKHOLE -> stack("singularity_bhole", 1);
            /* EntityMissileStealth: powder_ash MISC -> flattened ash_misc in the port. */
            case STEALTH -> stack("ash_misc", 1);
            case SHUTTLE -> stack("missile_generic", 1);
        };
    }

    static ItemStack stack(String id, int count) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, count);
    }
}
