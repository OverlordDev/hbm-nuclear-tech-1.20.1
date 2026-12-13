package com.hbm.port.missile;

import net.minecraft.core.BlockPos;

/**
 * The target pair a pad GUI edits and a designator can override.
 *
 * <p>The original pads had no editable target of their own: the coordinate always came from the
 * designator item in the pad's designator slot. The port stores a fallback pair on the pad
 * (edited by {@link PadTargetMessage}) and prefers a designator when one is installed; both pad
 * entities implement this so the message handler and the menus do not care which pad it is.</p>
 */
public interface PadTargetHolder {
    BlockPos padPos();

    int targetX();

    int targetZ();

    void setTarget(int x, int z);
}
