package com.hbm.port.client.items1;

import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * The ported Sedna gun render table: every port item whose original
 * {@code GunFactoryClient} registration carries a custom {@code ItemRender*} renderer and
 * whose item exists in the port. Aim endpoints are the original
 * {@code standardAimingTransform} arguments with the {@code 0.8F} offset multiplied in;
 * scoped/attachment branches take the unscoped values because the port has no weapon-mod
 * system (see {@code merge/clientitems1/NOTES.md}).
 */
public final class GunSpecs {
    private static final Map<String, GunSpec> BY_ID = new LinkedHashMap<>();

    private static String w(String name) { return "models/weapons/" + name + ".obj"; }
    private static String t(String name) { return "textures/models/weapons/" + name + ".png"; }

    private static void put(GunSpec spec) { BY_ID.put(spec.id, spec); }

    static {
        put(GunSpec.builder("gun_pepperbox", w("pepperbox"), t("pepperbox"))
                .fpZ(1.5F).aim(-1F, -0.6F, 0.8F, 0F, -0.3125F, 0.5F).fpScale(0.25F)
                .tp(1F, 0F, 1F, 3F).inv(1.5F, 0.5F, 0.5F, 0F)
                .parts("Grip", "Cylinder", "Hammer", "Trigger").build());
        put(GunSpec.builder("gun_light_revolver", w("bio_revolver"), t("bio_revolver"))
                .aim(-0.8F, -0.6F, 0.8F, 0F, -0.390625F, 0.25F).fpScale(0.125F)
                .tp(0.75F, 0F, 1F, 3F).inv(1.125F, -0.5F, 1.5F, 0F).build());
        put(GunSpec.builder("gun_light_revolver_atlas", w("bio_revolver"), t("bio_revolver_atlas"))
                .aim(-0.8F, -0.6F, 0.8F, 0F, -0.390625F, 0.25F).fpScale(0.125F)
                .tp(0.75F, 0F, 1F, 3F).inv(1.125F, -0.5F, 1.5F, 0F).build());
        put(GunSpec.builder("gun_light_revolver_dani", w("bio_revolver"), t("dani_celestial"))
                .texLeft(t("dani_lunar")).fpScale(0.125F).akimbo()
                .tp(1F, 0F, 1F, 3F).invCustom(1.125F, 6F).build());
        put(GunSpec.builder("gun_heavy_revolver", w("lilmac"), t("heavy_revolver"))
                .fpZ(1F).aim(-0.8F, -0.6F, 0.8F, 0F, -0.484375F, 0F).fpScale(0.125F)
                .tp(0.75F, 0F, 1F, 3F).inv(1.25F, 0F, 0F, 0F)
                .parts("Gun", "Cylinder", "Bullets", "Casings", "Pivot", "Hammer").build());
        put(GunSpec.builder("gun_heavy_revolver_lilmac", w("lilmac"), t("lilmac"))
                .fpZ(1F).aim(-0.8F, -0.6F, 0.8F, 0F, -0.484375F, 0F).fpScale(0.125F)
                .tp(0.75F, 0F, 1F, 3F).inv(1.25F, 0F, 0F, 0F)
                .parts("Gun", "Cylinder", "Bullets", "Casings", "Pivot", "Hammer").build());
        put(GunSpec.builder("gun_heavy_revolver_protege", w("lilmac"), t("protege"))
                .fpZ(1F).aim(-0.8F, -0.6F, 0.8F, 0F, -0.484375F, 0F).fpScale(0.125F)
                .tp(0.75F, 0F, 1F, 3F).inv(1.25F, 0F, 0F, 0F)
                .parts("Gun", "Cylinder", "Bullets", "Casings", "Pivot", "Hammer").build());
        put(GunSpec.builder("gun_henry", w("henry"), t("henry"))
                .aim(-1F, -0.8F, 1.4F, 0F, -0.625F, 1F).aimRotX(-2.5F).fpScale(0.375F)
                .tp(1.75F, 0F, 0.25F, 3F).inv(1.5F, -0.5F, 0.5F, 0F).build());
        put(GunSpec.builder("gun_henry_lincoln", w("henry"), t("henry_lincoln"))
                .aim(-1F, -0.8F, 1.4F, 0F, -0.625F, 1F).aimRotX(-2.5F).fpScale(0.375F)
                .tp(1.75F, 0F, 0.25F, 3F).inv(1.5F, -0.5F, 0.5F, 0F).build());
        put(GunSpec.builder("gun_maresleg", w("maresleg"), t("maresleg"))
                .aim(-1F, -0.8F, 1.6F, 0F, -0.484375F, 1F).fpScale(0.375F)
                .tp(1.75F, 0F, 0.25F, 3F).inv(1.4375F, -0.5F, 0.5F, 0F)
                .parts("Gun", "Lever", "Stock", "Barrel").build());
        put(GunSpec.builder("gun_maresleg_akimbo", w("maresleg"), t("maresleg"))
                .fpScale(0.375F).akimbo()
                .tp(1.75F, 0F, 0.25F, 3F).invCustom(2.5F, 8F)
                .parts("Gun", "Lever").build());
        put(GunSpec.builder("gun_maresleg_broken", w("maresleg"), t("maresleg_broken"))
                .aim(-1F, -0.8F, 1.6F, 0F, -0.484375F, 1F).fpScale(0.375F)
                .tp(1.75F, 0F, 0.25F, 3F).inv(1.4375F, -0.5F, 0.5F, 0F)
                .parts("Gun", "Lever", "Stock", "Barrel").build());
        put(GunSpec.builder("gun_greasegun", w("greasegun"), t("greasegun"))
                .aim(-1.2F, -0.8F, 1.4F, 0F, -0.328125F, 1.125F).fpScale(0.375F)
                .tp(1F, 0F, 1F, 3F).inv(1.5F, -0.5F, 2F, 0F).build());
        put(GunSpec.builder("gun_lag", w("mike_hawk"), t("lag"))
                .aim(-1.2F, -0.8F, 1.2F, 0F, -0.421875F, 0.5F).fpScale(0.25F).fpRotY(90F)
                .tp(1F, 0F, 1F, 1F).inv(1.5F, 2.5F, 1F, 0F)
                .parts("Grip", "Slide", "Hammer").build());
        put(GunSpec.builder("gun_uzi", w("uzi"), t("uzi"))
                .aim(-1.4F, -1.2F, 2F, 0F, -0.546875F, 1F).fpScale(0.25F)
                .tp(1F, 0F, 1F, 1F).inv(1.5F, 0F, 1F, 0F)
                .parts("Gun", "StockBack", "StockFront", "Slide", "Magazine").build());
        put(GunSpec.builder("gun_uzi_akimbo", w("uzi"), t("uzi"))
                .fpScale(0.25F).akimbo().mirror("GunMirror", "Gun")
                .tp(1F, 0F, 1F, 1F).invCustom(1.5F, 8F)
                .parts("Gun", "StockBack", "StockFront", "Slide", "Magazine").build());
        put(GunSpec.builder("gun_g3", w("g3"), t("g3"))
                .aim(-1F, -0.8F, 2.2F, 0F, -0.4453125F, 1.75F).fpScale(0.375F)
                .tp(1F, 0F, 2F, 4F).inv(1.125F, 2.5F, 0.5F, 0F)
                .parts("Rifle", "Magazine", "Flash_Hider", "Guide_And_Bolt", "Handle", "Trigger", "Selector").build());
        put(GunSpec.builder("gun_g3_zebra", w("g3"), t("g3_zebra"))
                .aim(-1F, -0.8F, 2.2F, 0F, -0.4453125F, 1.75F).fpScale(0.375F)
                .tp(1F, 0F, 2F, 4F).inv(1.125F, 2.5F, 0.5F, 0F)
                .parts("Rifle", "Magazine", "Flash_Hider", "Guide_And_Bolt", "Handle", "Trigger", "Selector").build());
        put(GunSpec.builder("gun_stg77", w("stg77"), t("stg77"))
                .aim(-1.2F, -0.8F, 2F, 0F, -0.71875F, 2F).fpScale(0.5F)
                .tp(1.5F, 0F, 1F, 2F).inv(1.375F, -0.5F, 0.5F, 0F)
                .parts("Gun", "Barrel", "Lever", "Magazine", "Safety", "Handle", "Breech").build());
        put(GunSpec.builder("gun_carbine", w("carbine"), t("huntsman"))
                .aim(-1.2F, -1.2F, 0.7F, 0F, -0.78125F, 0.25F).fpScale(0.5F)
                .tp(1.375F, 0F, 0F, 2F).inv(1.375F, -0.5F, 0F, 0F)
                .parts("Gun", "Slide", "Magazine", "IronSight").build());
        put(GunSpec.builder("gun_minigun", w("minigun"), t("minigun"))
                .aim(-1.4F, -1.4F, 2.8F, 0F, -0.78125F, 1F).fpScale(0.375F)
                .tp(1.75F, 1F, -3.5F, 8F).inv(0.875F, -0.25F, 0.5F, 0F)
                .parts("Gun", "Grip", "Barrels").build());
        put(GunSpec.builder("gun_minigun_dual", w("minigun"), t("minigun_dual"))
                .fpScale(0.375F).akimbo().tpAkimboNormalBase().tpAkimboTrans(2F, -3.5F, 8F)
                .mirror("GunDual", "Gun")
                .tp(1.75F, -1F, -3.5F, 8F).invCustom(0.875F, 8F)
                .parts("Gun", "Barrels").build());
        put(GunSpec.builder("gun_mas36", w("mas36"), t("mas36"))
                .aim(-1.2F, -1F, 1.4F, 0F, -0.5853125F, 0.75F).fpScale(0.375F)
                .tp(1.5F, 0F, 0.5F, 3F).inv(1.5F, -0.5F, 0.5F, 0F)
                .parts("Gun", "Stock", "Bolt").build());
        put(GunSpec.builder("gun_tesla_cannon", w("tesla_cannon"), t("tesla_cannon"))
                .aim(-1.4F, -0.4F, 1.4F, -1.05F, 0F, -0.4F).fpScale(0.75F)
                .tp(2.75F, 0F, 1.5F, 1F).inv(1.25F, 0F, 0.5F, 0F)
                .parts("Gun", "Extension", "Cog", "Capacitor").build());
        put(GunSpec.builder("gun_laser_pistol", w("laser_pistol"), t("laser_pistol"))
                .aim(-1.4F, -1.6F, 2.2F, 0F, -1.25F, 1.25F).fpScale(0.375F)
                .tp(1.25F, 0F, -0.5F, 1F).inv(1.75F, 0F, -0.5F, 0F)
                .parts("Gun", "Latch", "Capacitors", "Tape").build());
        put(GunSpec.builder("gun_laser_pistol_pew_pew", w("laser_pistol"), t("laser_pistol_pew_pew"))
                .aim(-1.4F, -1.6F, 2.2F, 0F, -1.25F, 1.25F).fpScale(0.375F)
                .tp(1.25F, 0F, -0.5F, 1F).inv(1.75F, 0F, -0.5F, 0F)
                .parts("Gun", "Latch", "Capacitors", "Tape").build());
        put(GunSpec.builder("gun_laser_pistol_morning_glory", w("laser_pistol"), t("laser_pistol_morning_glory"))
                .aim(-1.4F, -1.6F, 2.2F, 0F, -1.25F, 1.25F).fpScale(0.375F)
                .tp(1.25F, 0F, -0.5F, 1F).inv(1.75F, 0F, -0.5F, 0F)
                .parts("Gun", "Latch", "Capacitors", "Tape").build());
        put(GunSpec.builder("gun_lasrifle", w("lasrifle"), t("lasrifle"))
                .aim(-1.2F, -1.2F, 2F, 0F, -0.65625F, 1F).fpScale(0.3125F)
                .tp(1.25F, 0F, 0F, 4F).inv(1.03125F, 0.75F, 0F, 0F)
                .parts("Gun", "Stock", "Lever", "Battery", "Barrel").build());
        put(GunSpec.builder("gun_bolter", w("bolter"), t("bolter"))
                .aim(-1.2F, -1.6F, 2F, 0F, -1.3125F, 1.25F).fpScale(0.5F).fpRotY(180F).otherRotY(180F)
                .tp(2.5F, 0F, -0.75F, 1.25F).inv(2.75F, -0.25F, -0.5F, 0F).build());
        put(GunSpec.builder("gun_tau", w("tau"), t("tau"))
                .aim(-1.4F, -1.4F, 2.8F, -1.4F, -1.4F, 2.8F).fpScale(0.75F)
                .tp(2.5F, 0F, 1F, 2F).inv(2F, -0.25F, 0.5F, 0F).build());
        put(GunSpec.builder("gun_coilgun", w("coilgun"), t("coilgun"))
                .aim(-1F, -1.2F, 2F, 0F, -0.9375F, 1F).fpScale(0.75F).fpRotY(-90F)
                .tp(3F, 0F, 0.25F, 1.25F).inv(4F, -0.25F, -0.25F, 0F).build());
        put(GunSpec.builder("gun_n_i_4_n_i", w("n_i_4_n_i"), t("n_i_4_n_i"))
                .fpZ(1F).aim(-0.8F, -0.8F, 0.8F, 0F, -0.625F, 0.125F).fpScale(0.3125F)
                .tp(1.5F, 0F, 0.25F, 3F).tpTranslateFirst().inv(2.5F, 0F, 0F, 0F)
                .parts("FrameLight", "Cylinder", "Grip", "FrameDark", "CylinderHighlights", "Barrel").build());
        put(GunSpec.builder("gun_flamer", w("flamethrower"), t("flamethrower"))
                .aim(-1.2F, -1.2F, 2.2F, 0F, -0.578125F, 0.25F).fpScale(0.375F)
                .tp(1.75F, 0F, -3F, 4F).inv(1.25F, -1F, 1F, 0F)
                .parts("Gun", "Tank", "Gauge", "HeatShield").build());
        put(GunSpec.builder("gun_flamer_topaz", w("flamethrower"), t("flamethrower_topaz"))
                .aim(-1.2F, -1.2F, 2.2F, 0F, -0.578125F, 0.25F).fpScale(0.375F)
                .tp(1.75F, 0F, -3F, 4F).inv(1.25F, -1F, 1F, 0F)
                .parts("Gun", "Tank", "Gauge", "HeatShield").build());
        put(GunSpec.builder("gun_flamer_daybreaker", w("flamethrower"), t("flamethrower_daybreaker"))
                .aim(-1.2F, -1.2F, 2.2F, 0F, -0.578125F, 0.25F).fpScale(0.375F)
                .tp(1.75F, 0F, -3F, 4F).inv(1.25F, -1F, 1F, 0F)
                .parts("Gun", "Tank", "Gauge", "HeatShield").build());
        put(GunSpec.builder("gun_fatman", w("fatman"), t("fatman"))
                .kind(GunSpec.Kind.FATMAN)
                .aim(-1.2F, -1F, 0.4F, -0.8F, -1F, 0F).fpScale(0.5F)
                .tp(2.5F, -0.5F, 0.5F, -3F).inv(1.375F, 0F, -0.5F, 0F)
                .parts("Launcher", "Handle", "Gauge", "Lid", "Piston").loadedPart("MiniNuke").build());
        put(GunSpec.builder("gun_folly", w("folly"), t("moonlight"))
                .aim(-2F, -1.2F, 2.2F, -1.5F, -0.75F, 1.8F).fpScale(0.75F)
                .tp(3F, -0.25F, 0.5F, 3F).inv(1.25F, 0F, -0.5F, 0F).build());
        put(GunSpec.builder("gun_panzerschreck", w("panzerschreck"), t("panzerschreck"))
                .aim(-2.2F, -1.6F, 2F, -0.9375F, -1.15625F, 0.25F).fpScale(1.25F)
                .tp(3F, 0F, 0.5F, 1F).inv(1.5F, -0.5F, 0.5F, 0F)
                .parts("Tube").build());
        put(GunSpec.builder("gun_stinger", w("stinger"), t("stinger"))
                .aim(-3F, -7.2F, -2.8F, -2.1F, -6.5F, -8.5F).fpScale(1.5F)
                .tp(1.5F, 0F, -2.5F, -3.5F).tpRotY180().inv(1.0625F, 0.25F, -2.5F, 0F).invRotY(225F).build());
        put(GunSpec.builder("gun_quadro", w("quadro"), t("quadro"))
                .aim(-2F, -2.8F, 2F, -1.2F, -2.4F, 2F).fpScale(1.75F)
                .tp(7.5F, 0F, -0.5F, -0.25F).inv(4.75F, 0F, -1F, 0F)
                .parts("Launcher").build());
        put(GunSpec.builder("gun_fliegerfaust", w("fliegerfaust"), t("fliegerfaust"))
                .aim(-2.2F, -1.6F, -1.2F, -0.9375F, -0.96875F, -2.5F).aimRotZ(-45F).fpScale(1.25F)
                .tp(2F, 0F, 1F, -2F).inv(1.375F, 0F, 0.5F, 0F)
                .parts("Launcher", "Drum").build());
        put(GunSpec.builder("gun_missile_launcher", w("missile_launcher"), t("missile_launcher"))
                .aim(-1.2F, -1F, 0.4F, -0.8F, -1F, 0F).fpScale(0.5F)
                .tp(2.5F, 0F, -0.5F, -2F).inv(1.5F, 0F, -0.5F, 0F)
                .parts("Launcher", "Barrel", "Front").loadedPart("Missile").build());
        put(GunSpec.builder("gun_missile_launcher_laser", w("missile_launcher"), t("missile_launcher_laser"))
                .aim(-1.2F, -1F, 0.4F, -0.8F, -1F, 0F).fpScale(0.5F)
                .tp(2.5F, 0F, -0.5F, -2F).inv(1.5F, 0F, -0.5F, 0F)
                .parts("Launcher", "Barrel", "Front").loadedPart("Missile").build());
        put(GunSpec.builder("gun_pa_melee", "models/armor/ncrpa.obj", "textures/armor/ncrpa_arm.png")
                .kind(GunSpec.Kind.PA_MELEE).parts("Leftarm", "RightArm").build());
    }

    private GunSpecs() { }

    @Nullable
    public static GunSpec forId(String id) {
        return BY_ID.get(id);
    }

    @Nullable
    public static GunSpec forItem(Item item) {
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
        return id == null ? null : BY_ID.get(id.getPath());
    }

    public static Map<String, GunSpec> all() {
        return Map.copyOf(BY_ID);
    }

    public static int count() {
        return BY_ID.size();
    }
}
