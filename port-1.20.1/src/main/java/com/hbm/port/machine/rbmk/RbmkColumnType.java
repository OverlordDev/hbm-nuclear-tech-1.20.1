package com.hbm.port.machine.rbmk;

/**
 * Port of {@code TileEntityRBMKConsole.ColumnType}, ordinal order and GUI offsets unchanged.
 * Only the types that exist in stage 1 are ever produced by a column, but the full original
 * table is kept so console screens and NBT keep the original ids.
 */
public enum RbmkColumnType {
    BLANK(0),
    FUEL(10),
    FUEL_SIM(90),
    CONTROL(20),
    CONTROL_AUTO(30),
    BOILER(40),
    MODERATOR(50),
    ABSORBER(60),
    REFLECTOR(70),
    OUTGASSER(80),
    BREEDER(100),
    STORAGE(110),
    COOLER(120),
    HEATEX(130);

    public final int offset;

    RbmkColumnType(int offset) {
        this.offset = offset;
    }
}
