package com.hbm.port.missile;

/**
 * Marker for the three launch pad cores ({@code launch_pad}, {@code launch_pad_large},
 * {@code launch_pad_rusted}).
 *
 * <p>The original designator refused to set a target when the clicked block was a
 * {@code LaunchPad}, so the click fell through to the pad GUI. The port keeps that rule for every
 * pad type by testing this marker instead of the concrete block class.</p>
 */
public interface MissilePad { }
