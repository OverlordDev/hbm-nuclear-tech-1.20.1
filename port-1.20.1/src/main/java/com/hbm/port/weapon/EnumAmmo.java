package com.hbm.port.weapon;

import net.minecraft.world.item.Item;

/**
 * Port of the {@code GunFactory.EnumAmmo} constants used by the black-powder family, the 9mm family,
 * the 5.56mm family, the 7.62mm family, the energy weapons, the rocket launchers, the .75 bolt
 * rifles, the accelerator rounds and the flamethrower fuels. The original packed every calibre into
 * the metadata of the single {@code ammo_standard} item; 1.20.1 has no metadata, so each constant
 * owns one item id ({@code ammo_<id>}) with the original 64 stack size. The declaration order
 * follows the original enum for the ranges used here, except that the 9mm, 5.56mm, 7.62mm,
 * capacitor, rocket, .75 bolt, accelerator and flamer entries are appended so earlier ordinals
 * never move; the creative tab order is driven by the registration lists, not by this enum.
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
    COIL_FERROURANIUM("coil_ferrouranium");

    public final String id;
    private ItemAmmo item;

    EnumAmmo(String id) {
        this.id = id;
    }

    /** Lazily built inside the item registry event; the same instance is reused everywhere after. */
    public ItemAmmo item() {
        if (this.item == null) this.item = new ItemAmmo(this);
        return this.item;
    }

    public String itemId() { return "ammo_" + id; }

    /** Original lang key of the metadata entry, e.g. {@code item.ammo_standard.m357_bp.name}. */
    public String langKey() { return "item.ammo_standard." + id + ".name"; }

    public static EnumAmmo byId(String id) {
        for (EnumAmmo ammo : values()) if (ammo.id.equals(id)) return ammo;
        return null;
    }

    /** Convenience for the registration helper; the item is created on first use. */
    public Item asItem() { return item(); }
}
