package com.hbm.port.weapon;

import net.minecraft.world.item.Item;

/**
 * Port of the {@code GunFactory.EnumAmmo}/{@code GunFactory.EnumAmmoSecret} constants used by the
 * black-powder family, the 9mm family, the 5.56mm family, the 7.62mm family, the energy weapons, the
 * rocket launchers, the .75 bolt rifles, the accelerator rounds, the flamethrower fuels, the 240mm
 * turret shells, the mini-nukes and the Folly rounds. The original packed most calibres into the
 * metadata of the single {@code ammo_standard} item; 1.20.1 has no metadata, so each constant owns
 * one item id ({@code ammo_<id>}) with the original stack size. The 240mm shells and the secret
 * Folly rounds keep the original {@code ammo_shell}/{@code ammo_secret} names and textures. The
 * declaration order follows the original enum for the ranges used here, except that later families
 * are appended so earlier ordinals never move; the creative tab order is driven by the registration
 * lists, not by this enum.
 */
public enum EnumAmmo {
    STONE("stone"),
    STONE_AP("stone_ap"),
    STONE_IRON("stone_iron"),
    STONE_SHOT("stone_shot"),
    M357_BP("m357_bp"),
    M357_SP("m357_sp"),
    M357_FMJ("m357_fmj"),
    M357_JHP("m357_jhp"),
    M357_AP("m357_ap"),
    M357_EXPRESS("m357_express"),
    M44_BP("m44_bp"),
    M44_SP("m44_sp"),
    M44_FMJ("m44_fmj"),
    M44_JHP("m44_jhp"),
    M44_AP("m44_ap"),
    M44_EXPRESS("m44_express"),
    G12_BP("g12_bp"),
    G12_BP_MAGNUM("g12_bp_magnum"),
    G12_BP_SLUG("g12_bp_slug"),
    G12("g12"),
    G12_SLUG("g12_slug"),
    G12_FLECHETTE("g12_flechette"),
    G12_MAGNUM("g12_magnum"),
    G12_EXPLOSIVE("g12_explosive"),
    G12_PHOSPHORUS("g12_phosphorus"),
    G12_ANTHRAX("g12_anthrax"),
    /* 9mm family (XFactory9mm); appended so the ordinals of the earlier slices stay stable. */
    P9_SP("p9_sp"),
    P9_FMJ("p9_fmj"),
    P9_JHP("p9_jhp"),
    P9_AP("p9_ap"),
    /* 5.56mm family (XFactory556mm); appended for the same reason. */
    R556_SP("r556_sp"),
    R556_FMJ("r556_fmj"),
    R556_JHP("r556_jhp"),
    R556_AP("r556_ap"),
    /* 7.62mm family (XFactory762mm); appended for the same reason. */
    R762_SP("r762_sp"),
    R762_FMJ("r762_fmj"),
    R762_JHP("r762_jhp"),
    R762_AP("r762_ap"),
    R762_DU("r762_du"),
    R762_HE("r762_he"),
    /* Energy weapon capacitors (XFactoryEnergy); appended for the same reason. */
    CAPACITOR("capacitor"),
    CAPACITOR_OVERCHARGE("capacitor_overcharge"),
    CAPACITOR_IR("capacitor_ir"),
    /* Rocket rounds (XFactoryRocket); appended for the same reason. */
    ROCKET_HE("rocket_he"),
    ROCKET_HEAT("rocket_heat"),
    ROCKET_DEMO("rocket_demo"),
    ROCKET_INC("rocket_inc"),
    ROCKET_PHOSPHORUS("rocket_phosphorus"),
    ROCKET_MICRO("rocket_micro"),
    /* .75 bolt rifle rounds (XFactory75Bolt); appended for the same reason. */
    B75("b75"),
    B75_INC("b75_inc"),
    B75_EXP("b75_exp"),
    /* Flamethrower fuels (XFactoryFlamer); appended for the same reason. */
    FLAME_DIESEL("flame_diesel"),
    FLAME_GAS("flame_gas"),
    FLAME_NAPALM("flame_napalm"),
    FLAME_BALEFIRE("flame_balefire"),
    /* Accelerator rounds (XFactoryAccelerator); appended for the same reason. */
    TAU_URANIUM("tau_uranium"),
    COIL_TUNGSTEN("coil_tungsten"),
    COIL_FERROURANIUM("coil_ferrouranium"),
    /*
     * 240mm shells (XFactoryTurret's Ammo240Shell enum); appended for the same reason. The
     * original was a metadata item, so the names and textures keep its per-entry ids instead of
     * the ammo_standard.<id> scheme.
     */
    SHELL_STOCK("shell", "item.ammo_shell.name", "ammo_shell", 64),
    SHELL_EXPLOSIVE("shell_explosive", "item.ammo_shell_explosive.name", "ammo_shell_explosive", 64),
    SHELL_APFSDS_T("shell_apfsds_t", "item.ammo_shell_apfsds_t.name", "ammo_shell_apfsds_t", 64),
    SHELL_APFSDS_DU("shell_apfsds_du", "item.ammo_shell_apfsds_du.name", "ammo_shell_apfsds_du", 64),
    SHELL_W9("shell_w9", "item.ammo_shell_w9.name", "ammo_shell_w9", 64),
    /* Secret rounds (XFactoryFolly's EnumAmmoSecret); the original ammo_secret metadata item. */
    FOLLY_SM("folly_sm", "item.ammo_secret.folly_sm.name", "ammo_secret.folly_sm", 64),
    FOLLY_NUKE("folly_nuke", "item.ammo_secret.folly_nuke.name", "ammo_secret.folly_nuke", 64),
    /* Catapult mini nukes (XFactoryCatapult); ordinary ammo_standard metadata entries. */
    NUKE_STANDARD("nuke_standard"),
    NUKE_DEMO("nuke_demo"),
    NUKE_HIGH("nuke_high"),
    NUKE_TOTS("nuke_tots"),
    NUKE_HIVE("nuke_hive"),
    NUKE_BALEFIRE("nuke_balefire"),
    /*
     * 40mm grenades (XFactory40mm); appended for the same ordinal-stability reason. Only the
     * high-explosive round was used by the earlier slices; the rest of the family and the flare
     * rounds now back gun_congolake, gun_mk108 and gun_flaregun.
     */
    G40_HE("g40_he"),
    /* Tenth weapon slice (sedna2): the remaining original XFactory22lr, XFactory50, XFactory40mm,
     * XFactory10ga, XFactory45 and XFactoryTool entries; appended so earlier ordinals stay stable. */
    P22_SP("p22_sp"),
    P22_FMJ("p22_fmj"),
    P22_JHP("p22_jhp"),
    P22_AP("p22_ap"),
    BMG50_SP("bmg50_sp"),
    BMG50_FMJ("bmg50_fmj"),
    BMG50_JHP("bmg50_jhp"),
    BMG50_AP("bmg50_ap"),
    BMG50_DU("bmg50_du"),
    BMG50_HE("bmg50_he"),
    BMG50_SM("bmg50_sm"),
    G26_FLARE("g26_flare"),
    G26_FLARE_SUPPLY("g26_flare_supply"),
    G26_FLARE_WEAPON("g26_flare_weapon"),
    G40_HEAT("g40_heat"),
    G40_DEMO("g40_demo"),
    G40_INC("g40_inc"),
    G40_PHOSPHORUS("g40_phosphorus"),
    G10("g10"),
    G10_SHRAPNEL("g10_shrapnel"),
    G10_DU("g10_du"),
    G10_SLUG("g10_slug"),
    G10_EXPLOSIVE("g10_explosive"),
    P45_SP("p45_sp"),
    P45_FMJ("p45_fmj"),
    P45_JHP("p45_jhp"),
    P45_AP("p45_ap"),
    P45_DU("p45_du"),
    CT_HOOK("ct_hook"),
    CT_MORTAR("ct_mortar"),
    CT_MORTAR_CHARGE("ct_mortar_charge"),
    /* Original EnumAmmoSecret entries appended after the standard family (same ammo_secret lang
     * keys and textures as FOLLY_SM/FOLLY_NUKE above). */
    M44_EQUESTRIAN("m44_equestrian", "item.ammo_secret.m44_equestrian.name", "ammo_secret.m44_equestrian", 64),
    G12_EQUESTRIAN("g12_equestrian", "item.ammo_secret.g12_equestrian.name", "ammo_secret.g12_equestrian", 64),
    BMG50_EQUESTRIAN("bmg50_equestrian", "item.ammo_secret.bmg50_equestrian.name", "ammo_secret.bmg50_equestrian", 64),
    P35_800("p35_800", "item.ammo_secret.p35_800.name", "ammo_secret.p35_800", 64),
    BMG50_BLACK("bmg50_black", "item.ammo_secret.bmg50_black.name", "ammo_secret.bmg50_black", 64),
    P35_800_BL("p35_800_bl", "item.ammo_secret.p35_800_bl.name", "ammo_secret.p35_800_bl", 64);

    public final String id;
    private final String langKey;
    private final String texture;
    private final int maxStack;
    private ItemAmmo item;

    EnumAmmo(String id) {
        this(id, "item.ammo_standard." + id + ".name", "ammo_" + id, 64);
    }

    EnumAmmo(String id, String langKey, String texture, int maxStack) {
        this.id = id;
        this.langKey = langKey;
        this.texture = texture;
        this.maxStack = maxStack;
    }

    /** Lazily built inside the item registry event; the same instance is reused everywhere after. */
    public ItemAmmo item() {
        if (this.item == null) this.item = new ItemAmmo(this);
        return this.item;
    }

    public String itemId() { return "ammo_" + id; }

    /** Original lang key of the metadata entry, e.g. {@code item.ammo_standard.m357_bp.name}. */
    public String langKey() { return langKey; }

    /** Original icon name, e.g. {@code ammo_m357_bp} or {@code ammo_secret.folly_sm}. */
    public String texture() { return texture; }

    /** Original stack size: 64 for every ammo_standard/ammo_shell/ammo_secret entry. */
    public int maxStack() { return maxStack; }

    public static EnumAmmo byId(String id) {
        for (EnumAmmo ammo : values()) if (ammo.id.equals(id)) return ammo;
        return null;
    }

    /** Convenience for the registration helper; the item is created on first use. */
    public Item asItem() { return item(); }
}
