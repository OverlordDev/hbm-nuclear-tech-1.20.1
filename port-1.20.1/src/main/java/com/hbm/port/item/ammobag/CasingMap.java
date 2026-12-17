package com.hbm.port.item.ammobag;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * The {@code setCasing(EnumCasingType, amount)} calls of the original sedna bullet configs, keyed by the ammo item
 * of the config: which casing item a round leaves behind and how many rounds make up one casing. Generated from the
 * original {@code XFactory*} sources, one row per config that declared a casing.
 */
public final class CasingMap {
    public record Casing(String itemId, int amount) { }

    private static final Map<String, Casing> BY_AMMO = new HashMap<>();

    static {
        entry("ammo_bmg50_ap", "casing_large_steel", 12);
        entry("ammo_bmg50_du", "casing_large_steel", 12);
        entry("ammo_bmg50_fmj", "casing_large", 12);
        entry("ammo_bmg50_he", "casing_large_steel", 12);
        entry("ammo_bmg50_jhp", "casing_large", 12);
        entry("ammo_bmg50_sm", "casing_large_steel", 6);
        entry("ammo_bmg50_sp", "casing_large", 12);
        entry("ammo_g10", "casing_buckshot_advanced", 4);
        entry("ammo_g10_du", "casing_buckshot_advanced", 4);
        entry("ammo_g10_explosive", "casing_buckshot_advanced", 4);
        entry("ammo_g10_shrapnel", "casing_buckshot_advanced", 4);
        entry("ammo_g10_slug", "casing_buckshot_advanced", 4);
        entry("ammo_g12", "casing_buckshot", 6);
        entry("ammo_g12_anthrax", "casing_buckshot_advanced", 6);
        entry("ammo_g12_bp", "casing_shotshell", 12);
        entry("ammo_g12_bp_magnum", "casing_shotshell", 12);
        entry("ammo_g12_bp_slug", "casing_shotshell", 12);
        entry("ammo_g12_explosive", "casing_buckshot_advanced", 6);
        entry("ammo_g12_flechette", "casing_buckshot", 6);
        entry("ammo_g12_magnum", "casing_buckshot_advanced", 6);
        entry("ammo_g12_phosphorus", "casing_buckshot_advanced", 6);
        entry("ammo_g12_slug", "casing_buckshot", 6);
        entry("ammo_g26_flare", "casing_large", 4);
        entry("ammo_g26_flare_supply", "casing_large", 4);
        entry("ammo_g26_flare_weapon", "casing_large", 4);
        entry("ammo_g40_demo", "casing_large", 4);
        entry("ammo_g40_he", "casing_large", 4);
        entry("ammo_g40_heat", "casing_large", 4);
        entry("ammo_g40_inc", "casing_large", 4);
        entry("ammo_g40_phosphorus", "casing_large", 4);
        entry("ammo_m357_ap", "casing_small_steel", 8);
        entry("ammo_m357_bp", "casing_small", 16);
        entry("ammo_m357_express", "casing_small", 8);
        entry("ammo_m357_fmj", "casing_small", 8);
        entry("ammo_m357_jhp", "casing_small", 8);
        entry("ammo_m357_sp", "casing_small", 8);
        entry("ammo_m44_ap", "casing_small_steel", 6);
        entry("ammo_m44_bp", "casing_small", 12);
        entry("ammo_m44_express", "casing_small", 6);
        entry("ammo_m44_fmj", "casing_small", 6);
        entry("ammo_m44_jhp", "casing_small", 6);
        entry("ammo_m44_sp", "casing_small", 6);
        entry("ammo_p22_ap", "casing_small_steel", 24);
        entry("ammo_p22_fmj", "casing_small", 24);
        entry("ammo_p22_jhp", "casing_small", 24);
        entry("ammo_p22_sp", "casing_small", 24);
        entry("ammo_p45_ap", "casing_small_steel", 8);
        entry("ammo_p45_du", "casing_small_steel", 8);
        entry("ammo_p45_fmj", "casing_small", 8);
        entry("ammo_p45_jhp", "casing_small", 8);
        entry("ammo_p45_sp", "casing_small", 8);
        entry("ammo_p9_ap", "casing_small_steel", 12);
        entry("ammo_p9_fmj", "casing_small", 12);
        entry("ammo_p9_jhp", "casing_small", 12);
        entry("ammo_p9_sp", "casing_small", 12);
        entry("ammo_r556_ap", "casing_small_steel", 8);
        entry("ammo_r556_fmj", "casing_small", 8);
        entry("ammo_r556_jhp", "casing_small", 8);
        entry("ammo_r556_sp", "casing_small", 8);
        entry("ammo_r762_ap", "casing_small_steel", 6);
        entry("ammo_r762_du", "casing_small_steel", 6);
        entry("ammo_r762_fmj", "casing_small", 6);
        entry("ammo_r762_he", "casing_small_steel", 6);
        entry("ammo_r762_jhp", "casing_small", 6);
        entry("ammo_r762_sp", "casing_small", 6);
    }

    private CasingMap() { }

    private static void entry(String ammoId, String casingId, int amount) {
        BY_AMMO.put(ammoId, new Casing(casingId, amount));
    }

    /** The casing declared for the ammo item {@code ammoId} (path under {@code hbm:}), or null. */
    @Nullable
    public static Casing of(String ammoId) {
        return BY_AMMO.get(ammoId);
    }

    public static Map<String, Casing> all() {
        return Map.copyOf(BY_AMMO);
    }
}
