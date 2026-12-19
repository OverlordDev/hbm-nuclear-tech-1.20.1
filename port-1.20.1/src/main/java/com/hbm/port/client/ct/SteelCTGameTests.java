package com.hbm.port.client.ct;

import com.hbm.port.HbmPort;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Pins the connected-texture fragment selection ported from {@code CTContext}. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SteelCTGameTests {
    @GameTest(template = "empty")
    public static void cornerFamiliesMatchTheOriginalMask(GameTestHelper helper) {
        if (SteelCT.cornerType(false, false, false) != SteelCT.F
                || SteelCT.cornerType(true, false, false) != SteelCT.H
                || SteelCT.cornerType(false, false, true) != SteelCT.V
                || SteelCT.cornerType(true, false, true) != SteelCT.J
                || SteelCT.cornerType(true, true, true) != SteelCT.C) {
            helper.fail("cornerType no longer matches CTContext");
            return;
        }

        boolean[] none = new boolean[8];
        boolean[] all = new boolean[8];
        java.util.Arrays.fill(all, true);

        int[] isolated = SteelCT.faceFragments(none);
        if (isolated[0] != SteelCT.F || isolated[1] != (SteelCT.F | 1)
                || isolated[2] != (SteelCT.F | 2) || isolated[3] != (SteelCT.F | 3)) {
            helper.fail("isolated face fragments changed: " + java.util.Arrays.toString(isolated));
            return;
        }

        int[] connected = SteelCT.faceFragments(all);
        if (SteelCT.family(connected[0]) != 1 || SteelCT.right(connected[0]) || SteelCT.bottom(connected[0])
                || !SteelCT.right(connected[1]) || SteelCT.bottom(connected[1])
                || !SteelCT.bottom(connected[2])) {
            helper.fail("fully connected face fragments changed: " + java.util.Arrays.toString(connected));
            return;
        }

        boolean[] upOnly = new boolean[8];
        upOnly[1] = true;
        int[] up = SteelCT.faceFragments(upOnly);
        if (SteelCT.family(up[0]) != 4 || SteelCT.family(up[1]) != 4
                || SteelCT.family(up[2]) != 0) {
            helper.fail("a single vertical connection must use the V family: " + java.util.Arrays.toString(up));
            return;
        }
        helper.succeed();
    }

    private SteelCTGameTests() { }
}
