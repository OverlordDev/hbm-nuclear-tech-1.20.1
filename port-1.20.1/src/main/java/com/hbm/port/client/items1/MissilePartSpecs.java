package com.hbm.port.client.items1;

import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * Pure-data transcription of the original {@code MissilePart.registerAllParts} table:
 * part item id (the port's 122-item {@code MissileParts} ids, with the original
 * {@code mp_stability_20_flat} field mapped to the port's {@code mp_s_20}), part type,
 * stack height, GUI height, and the byte-identical original model/texture paths. The five
 * chip items have no rows in the original table and keep their sprites. This class has no
 * client references so the dedicated server can load it for tests.
 */
public final class MissilePartSpecs {
    public record Part(String type, float height, float guiHeight, String model, String texture) { }

    private static final Map<String, Part> BY_ID = new LinkedHashMap<>();

    private static void put(String id, String type, float height, float guiHeight, String model, String texture) {
        BY_ID.put(id, new Part(type, height, guiHeight, model, texture));
    }

    static {
        put("mp_thruster_10_kerosene", "THRUSTER", 1F, 1F, "models/missile_parts/mp_t_10_kerosene.obj", "textures/models/missile_parts/thrusters/mp_t_10_kerosene.png");
        put("mp_thruster_10_solid", "THRUSTER", 0.5F, 1F, "models/missile_parts/mp_t_10_solid.obj", "textures/models/missile_parts/thrusters/mp_t_10_solid.png");
        put("mp_thruster_10_xenon", "THRUSTER", 0.5F, 1F, "models/missile_parts/mp_t_10_xenon.obj", "textures/models/missile_parts/thrusters/mp_t_10_xenon.png");
        put("mp_thruster_15_kerosene", "THRUSTER", 1.5F, 1.5F, "models/missile_parts/mp_t_15_kerosene.obj", "textures/models/missile_parts/thrusters/mp_t_15_kerosene.png");
        put("mp_thruster_15_kerosene_dual", "THRUSTER", 1F, 1.5F, "models/missile_parts/mp_t_15_kerosene_dual.obj", "textures/models/missile_parts/thrusters/mp_t_15_kerosene_dual.png");
        put("mp_thruster_15_kerosene_triple", "THRUSTER", 1F, 1.5F, "models/missile_parts/mp_t_15_kerosene_triple.obj", "textures/models/missile_parts/thrusters/mp_t_15_kerosene_dual.png");
        put("mp_thruster_15_solid", "THRUSTER", 0.5F, 1F, "models/missile_parts/mp_t_15_solid.obj", "textures/models/missile_parts/thrusters/mp_t_15_solid.png");
        put("mp_thruster_15_solid_hexdecuple", "THRUSTER", 0.5F, 1F, "models/missile_parts/mp_t_15_solid_hexdecuple.obj", "textures/models/missile_parts/thrusters/mp_t_15_solid_hexdecuple.png");
        put("mp_thruster_15_hydrogen", "THRUSTER", 1.5F, 1.5F, "models/missile_parts/mp_t_15_kerosene.obj", "textures/models/missile_parts/thrusters/mp_t_15_hydrogen.png");
        put("mp_thruster_15_hydrogen_dual", "THRUSTER", 1F, 1.5F, "models/missile_parts/mp_t_15_kerosene_dual.obj", "textures/models/missile_parts/thrusters/mp_t_15_hydrogen_dual.png");
        put("mp_thruster_15_balefire_short", "THRUSTER", 2F, 2F, "models/missile_parts/mp_t_15_balefire_short.obj", "textures/models/missile_parts/thrusters/mp_t_15_balefire_short.png");
        put("mp_thruster_15_balefire", "THRUSTER", 3F, 2.5F, "models/missile_parts/mp_t_15_balefire.obj", "textures/models/missile_parts/thrusters/mp_t_15_balefire.png");
        put("mp_thruster_15_balefire_large", "THRUSTER", 3F, 2.5F, "models/missile_parts/mp_t_15_balefire_large.obj", "textures/models/missile_parts/thrusters/mp_t_15_balefire_large.png");
        put("mp_thruster_15_balefire_large_rad", "THRUSTER", 3F, 2.5F, "models/missile_parts/mp_t_15_balefire_large.obj", "textures/models/missile_parts/thrusters/mp_t_15_balefire_large_rad.png");
        put("mp_thruster_20_kerosene", "THRUSTER", 3F, 2.5F, "models/missile_parts/mp_t_20_kerosene.obj", "textures/models/missile_parts/thrusters/mp_t_20_kerosene.png");
        put("mp_thruster_20_kerosene_dual", "THRUSTER", 2F, 2F, "models/missile_parts/mp_t_20_kerosene_dual.obj", "textures/models/missile_parts/thrusters/mp_t_20_kerosene_dual.png");
        put("mp_thruster_20_kerosene_triple", "THRUSTER", 2F, 2F, "models/missile_parts/mp_t_20_kerosene_triple.obj", "textures/models/missile_parts/thrusters/mp_t_20_kerosene_dual.png");
        put("mp_thruster_20_solid", "THRUSTER", 1F, 1.75F, "models/missile_parts/mp_t_20_solid.obj", "textures/models/missile_parts/thrusters/mp_t_20_solid.png");
        put("mp_thruster_20_solid_multi", "THRUSTER", 0.5F, 1.5F, "models/missile_parts/mp_t_20_solid_multi.obj", "textures/models/missile_parts/thrusters/mp_t_20_solid_multi.png");
        put("mp_thruster_20_solid_multier", "THRUSTER", 0.5F, 1.5F, "models/missile_parts/mp_t_20_solid_multi.obj", "textures/models/missile_parts/thrusters/mp_t_20_solid_multier.png");
        put("mp_stability_10_flat", "FINS", 0F, 2F, "models/missile_parts/mp_s_10_flat.obj", "textures/models/missile_parts/stability/mp_s_10_flat.png");
        put("mp_stability_10_cruise", "FINS", 0F, 3F, "models/missile_parts/mp_s_10_cruise.obj", "textures/models/missile_parts/stability/mp_s_10_cruise.png");
        put("mp_stability_10_space", "FINS", 0F, 2F, "models/missile_parts/mp_s_10_space.obj", "textures/models/missile_parts/stability/mp_s_10_space.png");
        put("mp_stability_15_flat", "FINS", 0F, 3F, "models/missile_parts/mp_s_15_flat.obj", "textures/models/missile_parts/stability/mp_s_15_flat.png");
        put("mp_stability_15_thin", "FINS", 0F, 3F, "models/missile_parts/mp_s_15_thin.obj", "textures/models/missile_parts/stability/mp_s_15_thin.png");
        put("mp_stability_15_soyuz", "FINS", 0F, 3F, "models/missile_parts/mp_s_15_soyuz.obj", "textures/models/missile_parts/stability/mp_s_15_soyuz.png");
        put("mp_s_20", "FINS", 0F, 3F, "models/missile_parts/mp_s_20.obj", "textures/models/TheGadget3_.png");
        put("mp_fuselage_10_kerosene", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_kerosene.png");
        put("mp_fuselage_10_kerosene_camo", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_kerosene_camo.png");
        put("mp_fuselage_10_kerosene_desert", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_kerosene_desert.png");
        put("mp_fuselage_10_kerosene_sky", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_kerosene_sky.png");
        put("mp_fuselage_10_kerosene_insulation", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_kerosene_insulation.png");
        put("mp_fuselage_10_kerosene_flames", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_kerosene_flames.png");
        put("mp_fuselage_10_kerosene_sleek", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_kerosene_sleek.png");
        put("mp_fuselage_10_kerosene_metal", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_kerosene_metal.png");
        put("mp_fuselage_10_kerosene_taint", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_10_kerosene_taint.png");
        put("mp_fuselage_10_solid", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_solid.png");
        put("mp_fuselage_10_solid_flames", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_solid_flames.png");
        put("mp_fuselage_10_solid_insulation", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_solid_insulation.png");
        put("mp_fuselage_10_solid_sleek", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_solid_sleek.png");
        put("mp_fuselage_10_solid_soviet_glory", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_solid_soviet_glory.png");
        put("mp_fuselage_10_solid_cathedral", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_10_solid_cathedral.png");
        put("mp_fuselage_10_solid_moonlit", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_10_solid_moonlit.png");
        put("mp_fuselage_10_solid_battery", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_10_solid_battery.png");
        put("mp_fuselage_10_solid_duracell", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_solid_duracell.png");
        put("mp_fuselage_10_xenon", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_xenon.png");
        put("mp_fuselage_10_xenon_bhole", "FUSELAGE", 4F, 3F, "models/missile_parts/mp_f_10_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_10_xenon_bhole.png");
        put("mp_fuselage_10_long_kerosene", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_kerosene.png");
        put("mp_fuselage_10_long_kerosene_camo", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_kerosene_camo.png");
        put("mp_fuselage_10_long_kerosene_desert", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_kerosene_desert.png");
        put("mp_fuselage_10_long_kerosene_sky", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_kerosene_sky.png");
        put("mp_fuselage_10_long_kerosene_flames", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_kerosene_flames.png");
        put("mp_fuselage_10_long_kerosene_insulation", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_kerosene_insulation.png");
        put("mp_fuselage_10_long_kerosene_sleek", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_kerosene_sleek.png");
        put("mp_fuselage_10_long_kerosene_metal", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_kerosene_metal.png");
        put("mp_fuselage_10_long_kerosene_dash", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_10_long_kerosene_dash.png");
        put("mp_fuselage_10_long_kerosene_taint", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_10_long_kerosene_taint.png");
        put("mp_fuselage_10_long_kerosene_vap", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_10_long_kerosene_vap.png");
        put("mp_fuselage_10_long_solid", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_solid.png");
        put("mp_fuselage_10_long_solid_flames", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_solid_flames.png");
        put("mp_fuselage_10_long_solid_insulation", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_solid_insulation.png");
        put("mp_fuselage_10_long_solid_sleek", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_solid_sleek.png");
        put("mp_fuselage_10_long_solid_soviet_glory", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_long_solid_soviet_glory.png");
        put("mp_fuselage_10_long_solid_bullet", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_10_long_solid_bullet.png");
        put("mp_fuselage_10_long_solid_silvermoonlight", "FUSELAGE", 7F, 5F, "models/missile_parts/mp_f_10_long_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_10_long_solid_silvermoonlight.png");
        put("mp_fuselage_10_15_kerosene", "FUSELAGE", 9F, 5.5F, "models/missile_parts/mp_f_10_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_15_kerosene.png");
        put("mp_fuselage_10_15_solid", "FUSELAGE", 9F, 5.5F, "models/missile_parts/mp_f_10_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_15_solid.png");
        put("mp_fuselage_10_15_hydrogen", "FUSELAGE", 9F, 5.5F, "models/missile_parts/mp_f_10_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_15_hydrogen.png");
        put("mp_fuselage_10_15_balefire", "FUSELAGE", 9F, 5.5F, "models/missile_parts/mp_f_10_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_10_15_balefire.png");
        put("mp_fuselage_15_kerosene", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_kerosene.png");
        put("mp_fuselage_15_kerosene_camo", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_kerosene_camo.png");
        put("mp_fuselage_15_kerosene_desert", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_kerosene_desert.png");
        put("mp_fuselage_15_kerosene_sky", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_kerosene_sky.png");
        put("mp_fuselage_15_kerosene_insulation", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_kerosene_insulation.png");
        put("mp_fuselage_15_kerosene_metal", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_kerosene_metal.png");
        put("mp_fuselage_15_kerosene_decorated", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_kerosene_decorated.png");
        put("mp_fuselage_15_kerosene_steampunk", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_kerosene_steampunk.png");
        put("mp_fuselage_15_kerosene_polite", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_kerosene_polite.png");
        put("mp_fuselage_15_kerosene_blackjack", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/base/mp_f_15_kerosene_blackjack.png");
        put("mp_fuselage_15_kerosene_lambda", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_15_kerosene_lambda.png");
        put("mp_fuselage_15_kerosene_minuteman", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_15_kerosene_minuteman.png");
        put("mp_fuselage_15_kerosene_pip", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_15_kerosene_pip.png");
        put("mp_fuselage_15_kerosene_taint", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_15_kerosene_taint.png");
        put("mp_fuselage_15_kerosene_yuck", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_kerosene_yuck.png");
        put("mp_fuselage_15_solid", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_solid.png");
        put("mp_fuselage_15_solid_insulation", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_solid_insulation.png");
        put("mp_fuselage_15_solid_desh", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_solid_desh.png");
        put("mp_fuselage_15_solid_soviet_glory", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_solid_soviet_glory.png");
        put("mp_fuselage_15_solid_soviet_stank", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_solid_soviet_stank.png");
        put("mp_fuselage_15_solid_faust", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_15_solid_faust.png");
        put("mp_fuselage_15_solid_silvermoonlight", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_15_solid_silvermoonlight.png");
        put("mp_fuselage_15_solid_snowy", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/contest/mp_f_15_solid_snowy.png");
        put("mp_fuselage_15_solid_panorama", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_solid_panorama.png");
        put("mp_fuselage_15_solid_roses", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_solid_roses.png");
        put("mp_fuselage_15_solid_mimi", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_solid_mimi.png");
        put("mp_fuselage_15_hydrogen", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_hydrogen.obj", "textures/models/missile_parts/fuselages/mp_f_15_hydrogen.png");
        put("mp_fuselage_15_hydrogen_cathedral", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_hydrogen.obj", "textures/models/missile_parts/fuselages/contest/mp_f_15_hydrogen_cathedral.png");
        put("mp_fuselage_15_balefire", "FUSELAGE", 10F, 6F, "models/missile_parts/mp_f_15_hydrogen.obj", "textures/models/missile_parts/fuselages/mp_f_15_balefire.png");
        put("mp_fuselage_15_20_kerosene", "FUSELAGE", 16F, 10F, "models/missile_parts/mp_f_15_20_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_20_kerosene.png");
        put("mp_fuselage_15_20_kerosene_magnusson", "FUSELAGE", 16F, 10F, "models/missile_parts/mp_f_15_20_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_20_kerosene_magnusson.png");
        put("mp_fuselage_15_20_solid", "FUSELAGE", 16F, 10F, "models/missile_parts/mp_f_15_20_kerosene.obj", "textures/models/missile_parts/fuselages/mp_f_15_20_solid.png");
        put("mp_warhead_10_he", "WARHEAD", 2F, 1.5F, "models/missile_parts/mp_w_10_he.obj", "textures/models/missile_parts/warheads/mp_w_10_he.png");
        put("mp_warhead_10_incendiary", "WARHEAD", 2.5F, 2F, "models/missile_parts/mp_w_10_incendiary.obj", "textures/models/missile_parts/warheads/mp_w_10_incendiary.png");
        put("mp_warhead_10_buster", "WARHEAD", 0.5F, 1F, "models/missile_parts/mp_w_10_buster.obj", "textures/models/missile_parts/warheads/mp_w_10_buster.png");
        put("mp_warhead_10_nuclear", "WARHEAD", 2F, 1.5F, "models/missile_parts/mp_w_10_nuclear.obj", "textures/models/missile_parts/warheads/mp_w_10_nuclear.png");
        put("mp_warhead_10_nuclear_large", "WARHEAD", 2.5F, 1.5F, "models/missile_parts/mp_w_10_nuclear_large.obj", "textures/models/missile_parts/warheads/mp_w_10_nuclear_large.png");
        put("mp_warhead_10_taint", "WARHEAD", 2.25F, 1.5F, "models/missile_parts/mp_w_10_taint.obj", "textures/models/missile_parts/warheads/mp_w_10_taint.png");
        put("mp_warhead_10_cloud", "WARHEAD", 2.25F, 1.5F, "models/missile_parts/mp_w_10_taint.obj", "textures/models/missile_parts/warheads/mp_w_10_cloud.png");
        put("mp_warhead_15_he", "WARHEAD", 2F, 1.5F, "models/missile_parts/mp_w_15_he.obj", "textures/models/missile_parts/warheads/mp_w_15_he.png");
        put("mp_warhead_15_incendiary", "WARHEAD", 2F, 1.5F, "models/missile_parts/mp_w_15_incendiary.obj", "textures/models/missile_parts/warheads/mp_w_15_incendiary.png");
        put("mp_warhead_15_nuclear", "WARHEAD", 3.5F, 2F, "models/missile_parts/mp_w_15_nuclear.obj", "textures/models/missile_parts/warheads/mp_w_15_nuclear.png");
        put("mp_warhead_15_nuclear_shark", "WARHEAD", 3.5F, 2F, "models/missile_parts/mp_w_15_nuclear.obj", "textures/models/missile_parts/warheads/mp_w_15_nuclear_shark.png");
        put("mp_warhead_15_nuclear_mimi", "WARHEAD", 3.5F, 2F, "models/missile_parts/mp_w_15_nuclear.obj", "textures/models/missile_parts/warheads/mp_w_15_nuclear_mimi.png");
        put("mp_warhead_15_boxcar", "WARHEAD", 2.25F, 7.5F, "models/missile_parts/mp_w_15_boxcar.obj", "textures/models/boxcar.png");
        put("mp_warhead_15_n2", "WARHEAD", 3F, 2F, "models/missile_parts/mp_w_15_n2.obj", "textures/models/missile_parts/warheads/mp_w_15_n2.png");
        put("mp_warhead_15_balefire", "WARHEAD", 2.75F, 2F, "models/missile_parts/mp_w_15_balefire.obj", "textures/models/missile_parts/warheads/mp_w_15_balefire.png");
        put("mp_warhead_15_turbine", "WARHEAD", 2.25F, 2F, "models/missile_parts/mp_w_15_turbine.obj", "textures/models/missile_parts/warheads/mp_w_15_turbine.png");
    }

    private MissilePartSpecs() { }

    @Nullable
    public static Part forId(String id) {
        return BY_ID.get(id);
    }

    public static Map<String, Part> all() {
        return Map.copyOf(BY_ID);
    }

    public static int count() {
        return BY_ID.size();
    }
}
