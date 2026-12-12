package com.hbm.port.weapon.grenade;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code ItemGrenadeExtra.EnumGrenadeExtra}: the optional fourth component. All four extras
 * keep their original behaviour.
 */
public enum GrenadeExtra {
    /** Sticky bombs. */
    GLUE("grenade_extra_glue", "glue"),
    /** Additional 10m living-entity triggered fuze. */
    PROXY_FUZE("grenade_extra_proxy_fuze", "proxy_fuze"),
    /** 25 extra frags. */
    FRAG_SLEEVE("grenade_extra_frag_sleeve", "frag_sleeve"),
    /** [THE BIG ONE] three additional grenades. */
    TRIPLEX("grenade_extra_triplex", "triplex");

    private final String id;
    private final String texture;
    public Consumer<EntityGrenadeUniversal> updateTick;
    public BiConsumer<EntityGrenadeUniversal, HitResult> onImpact;
    public Consumer<EntityGrenadeUniversal> onExplode;

    GrenadeExtra(String id, String sprite) {
        this.id = id;
        this.texture = "grenade_extra." + sprite;
    }

    static {
        GLUE.onImpact = (grenade, hit) -> {
            if (hit.getType() != HitResult.Type.BLOCK) return;
            Vec3 location = hit.getLocation();
            grenade.setPos(location.x, location.y, location.z);
            grenade.stickTo(hit);
        };
        PROXY_FUZE.updateTick = grenade -> {
            if (grenade.getTimer() < 10 || grenade.getTimer() % 3 != 0) return;
            List<LivingEntity> living = grenade.level().getEntitiesOfClass(LivingEntity.class,
                    grenade.getBoundingBox().inflate(10D));
            for (LivingEntity entity : living) {
                if (entity == grenade.getThrower()) continue;
                if (entity.distanceTo(grenade) <= 10D) {
                    grenade.explode();
                    return;
                }
            }
        };
        FRAG_SLEEVE.onExplode = grenade -> GrenadeEffects.standardFragmentation(grenade, 25);
        TRIPLEX.onExplode = GrenadeEffects::triplex;
    }

    /** Registry path, e.g. {@code grenade_extra_glue}. */
    public String id() { return id; }

    /** Original sprite suffix below {@code textures/items}, e.g. {@code grenade_extra.glue}. */
    public String texture() { return texture; }

    /** Safe ordinal lookup, the 1.7.10 {@code EnumUtil.grabEnumSafely}. */
    public static GrenadeExtra byOrdinal(int ordinal) {
        GrenadeExtra[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }
}
