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
                .parts("Grip", "Cylinder", "Hammer", "Trigger", "Speedloader", "Shot").build());
        put(GunSpec.builder("gun_light_revolver", w("bio_revolver"), t("bio_revolver"))
                .aim(-0.8F, -0.6F, 0.8F, 0F, -0.390625F, 0.25F).fpScale(0.125F)
                .tp(0.75F, 0F, 1F, 3F).inv(1.125F, -0.5F, 1.5F, 0F).build());
        put(GunSpec.builder("gun_light_revolver_atlas", w("bio_revolver"), t("bio_revolver_atlas"))
                .aim(-0.8F, -0.6F, 0.8F, 0F, -0.390625F, 0.25F).fpScale(0.125F)
                .tp(0.75F, 0F, 1F, 3F).inv(1.125F, -0.5F, 1.5F, 0F)
                .parts("Grip", "Barrel", "Latch", "Drum", "Hammer").build());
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
                .tp(1.75F, 0F, 0.25F, 3F).inv(1.5F, -0.5F, 0.5F, 0F)
                .parts("Gun", "Sight", "Hammer", "Lever", "Front", "Bullet").build());
        put(GunSpec.builder("gun_henry_lincoln", w("henry"), t("henry_lincoln"))
                .aim(-1F, -0.8F, 1.4F, 0F, -0.625F, 1F).aimRotX(-2.5F).fpScale(0.375F)
                .tp(1.75F, 0F, 0.25F, 3F).inv(1.5F, -0.5F, 0.5F, 0F).build());
        put(GunSpec.builder("gun_maresleg", w("maresleg"), t("maresleg"))
                .aim(-1F, -0.8F, 1.6F, 0F, -0.484375F, 1F).fpScale(0.375F)
                .tp(1.75F, 0F, 0.25F, 3F).inv(1.4375F, -0.5F, 0.5F, 0F)
                .parts("Gun", "Lever", "Stock", "Barrel", "Shell").build());
        put(GunSpec.builder("gun_maresleg_akimbo", w("maresleg"), t("maresleg"))
                .fpScale(0.375F).akimbo()
                .tp(1.75F, 0F, 0.25F, 3F).invCustom(2.5F, 8F)
                .parts("Gun", "Lever").build());
        put(GunSpec.builder("gun_maresleg_broken", w("maresleg"), t("maresleg_broken"))
                .aim(-1F, -0.8F, 1.6F, 0F, -0.484375F, 1F).fpScale(0.375F)
                .tp(1.75F, 0F, 0.25F, 3F).inv(1.4375F, -0.5F, 0.5F, 0F)
                .parts("Gun", "Lever", "Stock", "Barrel", "Shell").build());
        put(GunSpec.builder("gun_greasegun", w("greasegun"), t("greasegun"))
                .aim(-1.2F, -0.8F, 1.4F, 0F, -0.328125F, 1.125F).fpScale(0.375F)
                .tp(1F, 0F, 1F, 3F).inv(1.5F, -0.5F, 2F, 0F)
                .parts("Gun", "Stock", "Magazine", "Handle", "Flap", "Bullet").build());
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
                .parts("Gun", "Slide", "Magazine", "IronSight", "Bullet").build());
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
                .parts("Gun", "Latch", "Capacitors", "Tape", "Battery").build());
        put(GunSpec.builder("gun_laser_pistol_pew_pew", w("laser_pistol"), t("laser_pistol_pew_pew"))
                .aim(-1.4F, -1.6F, 2.2F, 0F, -1.25F, 1.25F).fpScale(0.375F)
                .tp(1.25F, 0F, -0.5F, 1F).inv(1.75F, 0F, -0.5F, 0F)
                .parts("Gun", "Latch", "Capacitors", "Tape", "Battery").build());
        put(GunSpec.builder("gun_laser_pistol_morning_glory", w("laser_pistol"), t("laser_pistol_morning_glory"))
                .aim(-1.4F, -1.6F, 2.2F, 0F, -1.25F, 1.25F).fpScale(0.375F)
                .tp(1.25F, 0F, -0.5F, 1F).inv(1.75F, 0F, -0.5F, 0F)
                .parts("Gun", "Latch", "Capacitors", "Tape", "Battery").build());
        put(GunSpec.builder("gun_lasrifle", w("lasrifle"), t("lasrifle"))
                .aim(-1.2F, -1.2F, 2F, 0F, -0.65625F, 1F).fpScale(0.3125F)
                .tp(1.25F, 0F, 0F, 4F).inv(1.03125F, 0.75F, 0F, 0F)
                .parts("Gun", "Stock", "Lever", "Battery", "Barrel").build());
        put(GunSpec.builder("gun_bolter", w("bolter"), t("bolter"))
                .aim(-1.2F, -1.6F, 2F, 0F, -1.3125F, 1.25F).fpScale(0.5F).fpRotY(180F).otherRotY(180F)
                .tp(2.5F, 0F, -0.75F, 1.25F).inv(2.75F, -0.25F, -0.5F, 0F)
                .parts("Body", "Mag", "Bullet", "Casing").build());
        put(GunSpec.builder("gun_tau", w("tau"), t("tau"))
                .aim(-1.4F, -1.4F, 2.8F, -1.4F, -1.4F, 2.8F).fpScale(0.75F)
                .tp(2.5F, 0F, 1F, 2F).inv(2F, -0.25F, 0.5F, 0F)
                .parts("Body", "Rotor").build());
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
                .tp(3F, -0.25F, 0.5F, 3F).inv(1.25F, 0F, -0.5F, 0F)
                .parts("Cannon", "Barrel", "Shell", "Breech", "Cog").build());
        put(GunSpec.builder("gun_panzerschreck", w("panzerschreck"), t("panzerschreck"))
                .aim(-2.2F, -1.6F, 2F, -0.9375F, -1.15625F, 0.25F).fpScale(1.25F)
                .tp(3F, 0F, 0.5F, 1F).inv(1.5F, -0.5F, 0.5F, 0F)
                .parts("Tube", "Rocket").build());
        put(GunSpec.builder("gun_stinger", w("stinger"), t("stinger"))
                .aim(-3F, -7.2F, -2.8F, -2.1F, -6.5F, -8.5F).fpScale(1.5F)
                .tp(1.5F, 0F, -2.5F, -3.5F).tpRotY180().inv(1.0625F, 0.25F, -2.5F, 0F).invRotY(225F).build());
        put(GunSpec.builder("gun_quadro", w("quadro"), t("quadro"))
                .aim(-2F, -2.8F, 2F, -1.2F, -2.4F, 2F).fpScale(1.75F)
                .tp(7.5F, 0F, -0.5F, -0.25F).inv(4.75F, 0F, -1F, 0F)
                .parts("Launcher", "Rockets").build());
        put(GunSpec.builder("gun_fliegerfaust", w("fliegerfaust"), t("fliegerfaust"))
                .aim(-2.2F, -1.6F, -1.2F, -0.9375F, -0.96875F, -2.5F).aimRotZ(-45F).fpScale(1.25F)
                .tp(2F, 0F, 1F, -2F).inv(1.375F, 0F, 0.5F, 0F)
                .parts("Launcher", "Drum", "Rocket1", "Rocket2", "Rocket3", "Rocket4", "Rocket5",
                        "Rocket6", "Rocket7", "Rocket8", "Rocket9").build());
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
        /* Tenth weapon slice (sedna2): the remaining twenty-nine original 1.7.10 renderers. */
        put(GunSpec.builder("gun_debug", w("lilmac"), t("debug_gun"))
                .fpZ(1F).aim(-0.8F, -0.6F, 0.8F, 0F, -0.484375F, 0F).fpScale(0.125F)
                .fpRotY(90F).otherRotY(90F)
                .tp(0.75F, 0F, 1F, 3F).inv(1.25F, 0F, 0F, 0F)
                .parts("Gun", "Cylinder", "Bullets", "Casings", "Pivot", "Hammer").build());
        put(GunSpec.builder("gun_henry_counter", w("henry"), t("henry_counter"))
                .aim(-1F, -0.8F, 1.4F, 0F, -0.625F, 1F).aimRotX(-2.5F).fpScale(0.375F)
                .tp(1.75F, 0F, 0.25F, 3F).inv(1.5F, -0.5F, 0.5F, 0F).build());
        put(GunSpec.builder("gun_flaregun", w("flaregun"), t("flaregun"))
                .aim(-1F, -1.2F, 1.6F, 0F, -0.6875F, 0.5F).fpScale(0.125F)
                .tp(0.5F, 0F, 0.25F, 3F).inv(1F, -0.5F, 0F, 0F)
                .parts("Gun", "Hammer", "Barrel", "Flare").build());
        put(GunSpec.builder("gun_am180", w("am180"), t("am180"))
                .aim(-0.8F, -0.8F, 0.8F, 0F, -0.5234375F, 0.25F).fpScale(0.1875F)
                .tp(1F, 0F, -0.5F, 3F).inv(0.75F, 1.5F, 0F, 0F)
                .parts("Gun", "Trigger", "Bolt", "Mag", "MagPlate").build());
        put(GunSpec.builder("gun_liberator", w("liberator"), t("liberator"))
                .aim(-1.2F, -1F, 1F, 0F, -0.578125F, 0.25F).fpScale(0.375F)
                .tp(1F, 0F, 1F, 3F).inv(1.5F, -0.5F, 0.5F, 0F)
                .parts("Gun", "Barrel", "Latch", "Shell1", "Shell2", "Shell3", "Shell4").build());
        put(GunSpec.builder("gun_congolake", w("congolake"), t("congolake"))
                .aim(-1.2F, -1.6F, 1F, 0F, -1.25F, 0.25F).fpScale(0.5F)
                .tp(2.5F, 0F, -2.5F, 4F).tpTranslateFirst().inv(2.5F, 0F, -1.25F, 0F).build());
        put(GunSpec.builder("gun_spas12", w("spas-12"), t("spas-12"))
                .aim(-1F, -1.4F, -0.4F, 0F, 0F, 0F).fpScale(0.5F).fpRotY(180F).otherRotY(180F)
                .tp(1.75F, 0F, -0.75F, 0F).inv(2F, 4.25F, -0.5F, 0F)
                .parts("MainBody", "PumpGrip").build());
        put(GunSpec.builder("gun_star_f", w("star_f"), t("star_f"))
                .aim(-1.4F, -1.4F, 2F, 0F, -0.953125F, 1F).fpScale(0.25F)
                .tp(0.75F, 0F, -0.25F, 1.75F).tpTranslateFirst().inv(1.5F, -1F, -0.5F, 0F)
                .parts("Gun", "Slide", "Mag", "Hammer", "Bullet").build());
        put(GunSpec.builder("gun_star_f_akimbo", w("star_f"), t("star_f_elite"))
                .fpScale(0.25F).akimbo().tp(0.75F, 0F, -0.25F, 1.75F).tpTranslateFirst()
                .tpAkimboTrans(0F, -0.25F, 1.75F).invCustom(1.5F, 8F)
                .parts("Gun", "Slide", "Mag", "Hammer").build());
        put(GunSpec.builder("gun_mk108", w("mk108"), t("mk108"))
                .aim(-0.8F, -1.2F, 2F, -0.6F, -0.6F, 1.2F).fpScale(0.375F)
                .tp(2F, 1F, -2.5F, 4F).inv(1.375F, 0F, 0.5F, 0.25F)
                .parts("Gun", "Barrel", "Lid", "Drum").build());
        put(GunSpec.builder("gun_chemthrower", w("chemthrower"), t("chemthrower"))
                .aim(-2F, -2F, 2F, 0F, -0.546875F, 1F).fpScale(0.75F).fpRotY(90F).otherRotY(90F)
                .tp(2F, 0F, -2.5F, 0.5F).inv(2F, 0.875F, 0F, 0F)
                .parts("Gun", "Hose", "Nozzle", "Gauge").build());
        put(GunSpec.builder("gun_amat", w("amat"), t("amat"))
                .aim(-0.8F, -0.8F, 2.6F, 0F, -0.609375F, 1.875F).fpScale(0.375F)
                .tp(1.25F, 0F, 0.5F, 6.75F).inv(0.9375F, -0.5F, 0.5F, 0F)
                .parts("Gun", "Bolt", "Magazine", "BipodLeft", "BipodHingeLeft", "BipodRight",
                        "BipodHingeRight", "Scope", "MuzzleBrake").build());
        put(GunSpec.builder("gun_amat_subtlety", w("amat"), t("amat_subtlety"))
                .aim(-0.8F, -0.8F, 2.6F, 0F, -0.609375F, 1.875F).fpScale(0.375F)
                .tp(1.25F, 0F, 0.5F, 6.75F).inv(0.9375F, -0.5F, 0.5F, 0F)
                .parts("Gun", "Bolt", "Magazine", "BipodLeft", "BipodHingeLeft", "BipodRight",
                        "BipodHingeRight", "Scope", "MuzzleBrake").build());
        put(GunSpec.builder("gun_amat_penance", w("amat"), t("amat_penance"))
                .aim(-0.8F, -0.8F, 2.6F, 0F, -0.609375F, 1.875F).fpScale(0.375F)
                .tp(1.25F, 0F, 0.5F, 6.75F).inv(0.8175F, -0.5F, 0.5F, -1F)
                .parts("Gun", "Bolt", "Magazine", "BipodLeft", "BipodHingeLeft", "BipodRight",
                        "BipodHingeRight", "Scope").build());
        put(GunSpec.builder("gun_m2", w("m2_browning"), t("m2_browning"))
                .aim(-1.2F, -2F, 1.4F, 0F, -1.5625F, 1.75F).fpScale(0.75F)
                .fpRotY(180F).otherRotY(180F).tp(5F, 0.5F, -2F, 3F).inv(2.625F, 0.5F, -1.25F, 0F).build());
        put(GunSpec.builder("gun_autoshotgun", w("shredder"), t("shredder"))
                .aim(-1.2F, -1F, 1.2F, 0F, -0.78125F, 0.5F).fpScale(0.25F)
                .tp(1.5F, 0F, 0.5F, 4F).inv(1.25F, -1.5F, 0F, 0F)
                .parts("Gun", "Magazine", "Shells").build());
        put(GunSpec.builder("gun_autoshotgun_shredder", w("shredder"), t("shredder_orig"))
                .aim(-1.2F, -1F, 1.2F, 0F, -0.78125F, 0.5F).fpScale(0.25F)
                .tp(1.5F, 0F, 0.5F, 4F).inv(1.25F, -1.5F, 0F, 0F)
                .parts("Gun", "Magazine", "Shells").build());
        put(GunSpec.builder("gun_autoshotgun_sexy", w("sexy"), t("sexy_real_no_fake"))
                .aim(-0.8F, -0.6F, 2.4F, -0.4F, -0.4F, 1.6F).fpScale(0.375F)
                .tp(1.75F, 1F, 1F, 6F).inv(1.375F, 0F, 0.5F, 0.25F)
                .parts("Gun", "Barrel", "RecoilSpring", "Hood", "Lever", "LockSpring", "Magazine", "Belt").build());
        put(GunSpec.builder("gun_autoshotgun_heretic", w("sexy"), t("sexy_heretic"))
                .aim(-0.8F, -0.6F, 2.4F, -0.4F, -0.4F, 1.6F).fpScale(0.375F)
                .tp(1.75F, 1F, 1F, 6F).inv(1.375F, 0F, 0.5F, 0.25F)
                .parts("Gun", "Barrel", "RecoilSpring", "Hood", "Lever", "LockSpring", "Magazine", "Belt").build());
        put(GunSpec.builder("gun_minigun_lacunae", w("minigun"), t("minigun_lacunae"))
                .aim(-1.4F, -1.4F, 2.8F, 0F, -0.78125F, 1F).fpScale(0.375F)
                .tp(1.75F, 1F, -3.5F, 8F).inv(0.875F, -0.25F, 0.5F, 0F)
                .parts("Gun", "Grip", "Barrels").build());
        put(GunSpec.builder("gun_minigun_hell", w("minigun"), t("minigun_hell"))
                .aim(-1.4F, -1.4F, 2.8F, 0F, -0.78125F, 1F).fpScale(0.375F)
                .tp(1.75F, 1F, -3.5F, 8F).inv(1.125F, -3.5F, 0F, 0F)
                .parts("Gun", "Grip", "Barrels").build());
        put(GunSpec.builder("gun_hangman", w("hangman"), t("hangman"))
                .aim(-1.2F, -0.7F, 1.4F, 0F, -0.1875F, 1.25F).fpScale(0.125F)
                .tp(0.5F, 0F, 4.25F, 11F).inv(0.375F, -0.5F, 2.5F, 0F)
                .parts("Rifle", "Internals", "Lid", "Magazine", "Bullets").build());
        put(GunSpec.builder("gun_aberrator", w("aberrator"), t("aberrator"))
                .fpZ(1F).aim(-0.8F, -1F, 1F, 0F, -0.65625F, 0.125F).fpScale(0.25F)
                .tp(1.5F, 0F, -1F, 4F).tpTranslateFirst().inv(2.5F, -0.5F, -1F, 0F)
                .parts("Gun", "Hammer", "Magazine", "Slide", "Sight").build());
        put(GunSpec.builder("gun_aberrator_eott", w("aberrator"), t("eott"))
                .fpZ(1F).aim(-0.8F, -1F, 1F, 0F, -0.65625F, 0.125F).fpScale(0.25F).akimbo()
                .tp(1.5F, 0F, -1F, 4F).tpTranslateFirst().tpAkimboTrans(0F, -1F, 4F)
                .invCustom(2.5F, 8F).parts("Gun", "Hammer", "Magazine", "Slide", "Sight").build());
        put(GunSpec.builder("gun_double_barrel", w("sacred_dragon"), t("double_barrel"))
                .aim(-1F, -0.8F, 1.6F, 0F, -0.25F, 1F).fpScale(0.375F)
                .tp(1.75F, 0F, 1F, 3F).inv(1.375F, 0F, 0.5F, 0F)
                .parts("Stock", "BarrelShort", "Barrel", "Buckle", "Lever", "Shells").build());
        put(GunSpec.builder("gun_double_barrel_sacred_dragon", w("sacred_dragon"), t("double_barrel_sacred_dragon"))
                .aim(-1F, -0.8F, 1.6F, 0F, -0.25F, 1F).fpScale(0.375F)
                .tp(1.75F, 0F, 1F, 3F).inv(2F, -2F, 0.5F, 0F)
                .parts("Stock", "BarrelShort", "Buckle", "Lever", "Shells").build());
        put(GunSpec.builder("gun_fireext", w("fireext"), t("fireext_normal"))
                .kind(GunSpec.Kind.FIREEXT).altTextures(t("fireext_foam"), t("fireext_sand")).build());
        put(GunSpec.builder("gun_charge_thrower", w("charge_thrower"), t("charge_thrower"))
                .aim(-1.2F, -1F, 2.8F, -0.75F, -0.625F, 1.75F).fpScale(0.5F)
                .tp(1.5F, 0.75F, 1F, 4F).inv(1.25F, 0F, 0F, -0.625F)
                .parts("Gun").build());
        put(GunSpec.builder("gun_drill", w("drill"), t("drill"))
                .aim(-1F, -1.4F, 1.4F, -0.8F, -1.4F, 1F).fpScale(0.375F)
                .tp(2.25F, 1F, -2F, 6F).inv(1.25F, -0.5F, 0F, 0F)
                .parts("Base", "Gauge", "Piston1", "Piston2", "Piston3", "DrillBack", "DrillFront").build());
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
