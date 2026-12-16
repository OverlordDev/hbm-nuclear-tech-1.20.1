package com.hbm.port.item.miscitems;

import java.util.Locale;

/**
 * The 24 values of 1.7.10 {@code ItemPlasticScrap.ScrapType}. Both {@code ModItems.scrap_plastic}
 * (meta i, single sprite {@code scrap_plastic.png}) and {@code ModItems.circuit_star_piece}
 * (meta i, per-variant sprite {@code circuit_star_piece.<name>.png}) used this enum, so the port
 * flattens both families to {@code scrap_plastic_<name>} / {@code circuit_star_piece_<name>}.
 */
public enum PlasticScrapType {
    BOARD_BLANK,
    BOARD_TRANSISTOR,
    BOARD_CONVERTER,
    BRIDGE_NORTH,
    BRIDGE_SOUTH,
    BRIDGE_IO,
    BRIDGE_BUS,
    BRIDGE_CHIPSET,
    BRIDGE_CMOS,
    BRIDGE_BIOS,
    CPU_REGISTER,
    CPU_CLOCK,
    CPU_LOGIC,
    CPU_CACHE,
    CPU_EXT,
    CPU_SOCKET,
    MEM_SOCKET,
    MEM_16K_A,
    MEM_16K_B,
    MEM_16K_C,
    MEM_16K_D,
    CARD_BOARD,
    CARD_PROCESSOR,
    GRAPHICAL_CARD;

    /** Lowercase enum suffix used in ids, textures and original lang keys. */
    public String suffix() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Original 1.7.10 metadata / ordinal. */
    public int meta() {
        return ordinal();
    }

    public String scrapId() {
        return "scrap_plastic_" + suffix();
    }

    public String pieceId() {
        return "circuit_star_piece_" + suffix();
    }
}
