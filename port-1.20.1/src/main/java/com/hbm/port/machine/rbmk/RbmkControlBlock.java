package com.hbm.port.machine.rbmk;

/**
 * Port of {@code RBMKControl} and its moderated variant. The column itself has no use action;
 * the original opens the manual control GUI, which is deferred with the GUI batch. Control
 * values are set through {@link RbmkControlManualEntity#setTarget(double)} and persisted.
 */
public class RbmkControlBlock extends RbmkColumnBlock {
    public final boolean moderated;

    public RbmkControlBlock(Properties properties, boolean moderated) {
        super(properties, RbmkControlManualEntity::new);
        this.moderated = moderated;
    }
}
