package com.hbm.port.machine.fusion;

/**
 * Container-data tables of the two fusion stage 2 menus. The bit packing is {@link FusionData}'s,
 * the stage 1 scheme: the vanilla container-data packet writes every value as a {@code short}, so
 * 64-bit values are split into five 15-bit words and tank fills into two.
 */
final class Fusion2Data {
    static final int BR_NEUTRON = 0;
    static final int BR_PROGRESS = 5;
    static final int BR_TANK0_FILL = 10;
    static final int BR_TANK0_TYPE = 12;
    static final int BR_TANK1_FILL = 13;
    static final int BR_TANK1_TYPE = 15;
    static final int BREEDER_COUNT = 16;

    static final int PF_POWER = 0;
    static final int PF_MAX_POWER = 5;
    static final int PF_PLASMA = 10;
    static final int PF_PROGRESS = 15;
    static final int PF_RECIPE = 20;
    static final int PF_DID_PROCESS = 21;
    static final int PF_BOOSTER = 22;
    static final int PF_MAX_BOOSTER = 24;
    static final int PF_TANK_FILL = 26;
    static final int PF_TANK_TYPE = 28;
    static final int PF_CONNECTED = 29;
    static final int PF_POS = 30;
    static final int FORGE_COUNT = 35;

    private Fusion2Data() { }
}
