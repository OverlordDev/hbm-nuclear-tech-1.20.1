package com.hbm.port.machine.rbmk;

/**
 * Port of {@code com.hbm.tileentity.machine.rbmk.IRBMKFluxReceiver}. Neutron types keep the
 * original meanings: {@code ANY} is only a fuel designation, never used for reactor flux.
 */
public interface IRbmkFluxReceiver {
    enum NType {
        FAST("trait.rbmk.neutron.fast"),
        SLOW("trait.rbmk.neutron.slow"),
        ANY("trait.rbmk.neutron.any");

        public final String unlocalized;

        NType(String loc) {
            this.unlocalized = loc;
        }
    }

    void receiveFlux(RbmkNeutronStream stream);
}
