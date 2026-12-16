package com.hbm.port.block.jungle;

import java.util.List;
import java.util.Random;

/**
 * The pedestal recipe sets the clay tablet shows, transcribed from
 * {@code PedestalRecipes.registerDefaults} (18 recipes: 11 in set 0, the 7 flagged
 * {@code .set(1)} in set 1). Inputs are port registry ids standing for the original
 * stacks and ore-dictionary frames ({@code plate_lead} for {@code PB.plate()},
 * {@code item_secret_selenium_steel} for the flattened secret subtypes, and so on);
 * ids the port has not registered yet resolve to air in the screen, like the original's
 * empty NEI slot. Counts and the {@code extra} conditions are the original values.
 */
public final class TabletRecipes {
    /** {@code PedestalExtraCondition}, in the original order. */
    public enum Extra { NONE, FULL_MOON, NEW_MOON, SUN, GOOD_KARMA, BAD_KARMA }

    /** One ring slot: a port item id (possibly namespaced) and its stack count. */
    public record Input(String id, int count) { }

    /** One pedestal recipe: output id/count, the nine ring inputs (null = empty slot) and its extra condition. */
    public record Recipe(String outputId, int outputCount, Input[] inputs, Extra extra) { }

    private TabletRecipes() { }

    private static Input in(String id) { return new Input(id, 1); }
    private static Input in(String id, int count) { return new Input(id, count); }
    private static Recipe rec(String output, Input... inputs) { return new Recipe(output, 1, inputs, Extra.NONE); }
    private static Recipe rec(String output, int count, Extra extra, Input... inputs) { return new Recipe(output, count, inputs, extra); }

    private static final String SEL = "item_secret_selenium_steel";
    private static final String ABE = "item_secret_aberrator";
    private static final String FOL = "item_secret_folly";
    private static final String CTL = "item_secret_controller";
    private static final String STAR = "ingot_starmetal";

    /** Set 0, in {@code registerDefaults} order with the set-1 recipes removed. */
    public static final List<Recipe> SET0 = List.of(
            rec("key_red",
                    null, in(SEL), null,
                    in(SEL), in("key_red_cracked"), in(SEL),
                    null, in("gem_alexandrite"), null),
            rec("gun_light_revolver_dani",
                    null, in("plate_lead"), null,
                    in("plate_gold"), in("gun_light_revolver"), in("plate_gold"),
                    null, in("plate_lead"), null),
            rec("gun_maresleg_broken",
                    in("barbed_wire"), in("plate_weaponsteel"), in("barbed_wire"),
                    in("plate_weaponsteel"), in("gun_maresleg"), in("plate_weaponsteel"),
                    in("barbed_wire"), in("plate_weaponsteel"), in("barbed_wire")),
            rec("gun_heavy_revolver_lilmac",
                    null, in("weapon_mod_special_scope"), null,
                    in("powder_magic"), in("gun_heavy_revolver"), in("plate_weaponsteel"),
                    null, in("grip_bone"), in("minecraft:apple", 3)),
            rec("gun_heavy_revolver_protege",
                    in("hbm:chain", 16), in("gem_cinnabar"), in("hbm:chain", 16),
                    in("scrap_nuclear"), in("gun_heavy_revolver"), in("scrap_nuclear"),
                    in("hbm:chain", 16), in("gem_cinnabar"), in("hbm:chain", 16)),
            rec("gun_amat_subtlety",
                    in(STAR), in("plate_cast_aluminium"), in(STAR),
                    in("plate_cast_aluminium"), in("gun_amat"), in("plate_cast_aluminium"),
                    in(STAR), in("plate_cast_aluminium"), in(STAR)),
            rec("gun_amat_penance",
                    in(STAR), in("plate_cast_dura_steel"), in(STAR),
                    in("weapon_mod_special_silencer"), in("gun_amat"), in("weapon_mod_special_furniture_black"),
                    in(STAR), in("plate_cast_dura_steel"), in(STAR)),
            rec("gun_flamer_daybreaker", 1, Extra.SUN,
                    in("plate_cast_gold"), in("canned_slime"), in("plate_cast_gold"),
                    in("ingot_p_white"), in("gun_flamer"), in("ingot_p_white"),
                    in("plate_cast_gold"), in("stick_dynamite"), in("plate_cast_gold")),
            rec("gun_autoshotgun_sexy",
                    in("bolt_spike", 16), in("wild_p"), in("bolt_spike", 16),
                    in("card_qos"), in("gun_autoshotgun"), in("card_aos"),
                    in("bolt_spike", 16), in(STAR, 16), in("bolt_spike", 16)),
            rec("gun_minigun_lacunae", 1, Extra.FULL_MOON,
                    null, in("powder_magic", 4), null,
                    in(SEL, 4), in("gun_minigun"), in(SEL, 4),
                    null, in("powder_magic", 4), null),
            rec("gun_laser_pistol_morning_glory",
                    null, in("morning_glory"), null,
                    in(SEL, 2), in("gun_laser_pistol"), in(SEL, 2),
                    null, in("minecraft:emerald", 16), null));

    /** Set 1: the recipes flagged {@code .set(1)} in {@code registerDefaults}, in order. */
    public static final List<Recipe> SET1 = List.of(
            rec("gun_folly", 1, Extra.FULL_MOON,
                    in(FOL, 4), in(CTL, 2), in(FOL, 4),
                    in("ingot_bscco", 16), in("block_starmetal", 64), in("ingot_bscco", 16),
                    in(FOL, 4), in(CTL, 2), in(FOL, 4)),
            rec("gun_aberrator",
                    null, in(ABE), null,
                    in(ABE), in("bigmt_mechanism", 4), in(ABE),
                    null, in(ABE), null),
            rec("gun_aberrator_eott", 1, Extra.GOOD_KARMA,
                    in(ABE), in(ABE), in(ABE),
                    in(ABE), in("bigmt_mechanism", 16), in(ABE),
                    in(ABE), in(ABE), in(ABE)),
            rec("ammo_folly_sm", 1, Extra.FULL_MOON,
                    in(STAR), in("powder_magic"), in(STAR),
                    in("powder_magic"), in("chunk_ore_moonstone"), in("powder_magic"),
                    in(STAR), in("powder_magic"), in(STAR)),
            rec("ammo_folly_nuke", 1, Extra.FULL_MOON,
                    in(STAR), in("powder_magic"), in(STAR),
                    in("powder_magic"), in("ammo_nuke_high", 4), in("powder_magic"),
                    in(STAR), in("powder_magic"), in(STAR)),
            rec("ammo_p35_800", 5, Extra.FULL_MOON,
                    null, null, null,
                    null, in(ABE), null,
                    null, null, null),
            rec("ammo_p35_800_bl", 10, Extra.FULL_MOON,
                    null, null, null,
                    null, in(ABE, 3), null,
                    null, null, null));

    /** The set a tablet meta reads: {@code recipeSets[abs(meta) % 2]}. */
    public static List<Recipe> setForMeta(int meta) {
        return Math.abs(meta) % 2 == 1 ? SET1 : SET0;
    }

    /** The original reveal chance: 0.25 for meta 1, 0.5 otherwise. */
    public static float revealChance(int meta) {
        return meta == 1 ? 0.25F : 0.5F;
    }

    /**
     * The recipe a seeded tablet shows. The screen consumes the same {@link Random}
     * afterwards for its per-cell reveals, so this pick and the reveal rolls share one
     * stream exactly like the original drawing code did.
     */
    public static Recipe pick(Random rand, int meta) {
        List<Recipe> set = setForMeta(meta);
        return set.get(rand.nextInt(set.size()));
    }
}
