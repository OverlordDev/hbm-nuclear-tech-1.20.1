package com.hbm.port.machine.rbmk;

/**
 * Marker for the two powered RBMK control blocks, {@code rbmk_control_reasim} and
 * {@code rbmk_control_reasim_auto}. The original {@code TileEntityRBMKControl.isPowered()}
 * compares the block type against exactly these two {@code ModBlocks} entries; the interface
 * keeps that rule without a block-id switch. {@code rbmk_control_auto} shares the block class
 * with the ReaSim automatic control, so the instance decides through {@link #isPoweredColumn()}.
 */
public interface RbmkPoweredBlock {
    boolean isPoweredColumn();
}
