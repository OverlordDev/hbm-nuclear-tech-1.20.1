package com.hbm.port.machine.fusion;

/**
 * Port of {@code com.hbm.tileentity.machine.fusion.IFusionPowerReceiver}.
 *
 * <p>{@link #receivesFusionPower()} returns true if the device shares the combined plasma output
 * with every other connected device, or false if it only uses the neutron flux (which is not
 * shared). {@code fusionPower} is the per-port output already divided by the number of receivers,
 * {@code neutronPower} is the fixed recipe flux.</p>
 */
public interface IFusionPowerReceiver {
    boolean receivesFusionPower();

    void receiveFusionPower(long fusionPower, double neutronPower, float r, float g, float b);
}
