package com.hbm.port.weapon.grenade;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code ItemGrenadeFuze.EnumGrenadeFuze}. Fuzes are data plus the exact original tick and
 * impact lambdas; the timer is {@code ticksInAir + ticksInGround} like the original
 * {@code EntityGrenadeUniversal.getTimer()}.
 */
public enum GrenadeFuze {
    /** 3s timed. */
    S3("grenade_fuze_s3", 0x000000, 60, "s3"),
    /** 7s timed. */
    S7("grenade_fuze_s7", 0x404040, 140, "s7"),
    /** 15s timed. */
    S15("grenade_fuze_s15", 0x808080, 300, "s15"),
    /** On block/entity impact, 0.5s safety. */
    IMPACT("grenade_fuze_impact", 0xE36C17, 10, "impact"),
    /** 2s safety, explodes 10 blocks above ground. */
    AIRBURST("grenade_fuze_airburst", 0x56A137, 30, "airburst");

    private final String id;
    /** Original band colour of the fuze indicator ring. */
    private final int bandColor;
    /** Timer in ticks before the fuze may trigger: 60/140/300 or the 10/30 tick safety. */
    private final int triggerTicks;
    private final String texture;
    public Consumer<EntityGrenadeUniversal> updateTick;
    public BiConsumer<EntityGrenadeUniversal, HitResult> onImpact;

    GrenadeFuze(String id, int bandColor, int triggerTicks, String texture) {
        this.id = id;
        this.bandColor = bandColor;
        this.triggerTicks = triggerTicks;
        this.texture = texture;
    }

    static {
        S3.updateTick = grenade -> { if (grenade.getTimer() >= S3.triggerTicks) grenade.explode(); };
        S7.updateTick = grenade -> { if (grenade.getTimer() >= S7.triggerTicks) grenade.explode(); };
        S15.updateTick = grenade -> { if (grenade.getTimer() >= S15.triggerTicks) grenade.explode(); };
        IMPACT.onImpact = (grenade, hit) -> {
            if (grenade.getTimer() >= IMPACT.triggerTicks) {
                Vec3 location = hit.getLocation();
                grenade.setPos(location.x, location.y, location.z);
                grenade.explode();
            }
        };
        AIRBURST.updateTick = grenade -> {
            if (grenade.getTimer() < AIRBURST.triggerTicks) return;
            Level level = grenade.level();
            Vec3 start = grenade.position();
            Vec3 end = start.add(0D, -10D, 0D);
            BlockHitResult hit = level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, grenade));
            if (hit.getType() != HitResult.Type.MISS) grenade.explode();
        };
    }

    /** Registry path, e.g. {@code grenade_fuze_s3}. */
    public String id() { return id; }

    public int bandColor() { return bandColor; }

    /** Timer threshold of the original lambda, exposed for the exact-value tests. */
    public int triggerTicks() { return triggerTicks; }

    /** Original sprite suffix below {@code textures/items}, e.g. {@code grenade_fuze.s3}. */
    public String texture() { return "grenade_fuze." + texture; }

    /** Safe ordinal lookup, the 1.7.10 {@code EnumUtil.grabEnumSafely}. */
    public static GrenadeFuze byOrdinal(int ordinal) {
        GrenadeFuze[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }
}
