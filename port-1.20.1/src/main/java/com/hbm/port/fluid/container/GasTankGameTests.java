package com.hbm.port.fluid.container;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class GasTankGameTests {
    @GameTest(template = "empty")
    public static void flueGasTankFillsAndDrains(GameTestHelper helper) {
        if (ContainerRegistration.GAS_EMPTY_ITEM == null || ContainerRegistration.GAS_FULL_ITEM == null) {
            helper.fail("Gas tank items are not registered");
            return;
        }
        HbmFluid flue = HbmFluids.FLUE;
        ItemStack empty = new ItemStack(ContainerRegistration.GAS_EMPTY_ITEM);
        ItemStack full = FluidContainerRegistry.fillContainer(empty, flue, 1_000);
        if (full.isEmpty() || !(full.getItem() instanceof FluidContainerItem)) {
            helper.fail("Gas tank did not fill with FLUE");
            return;
        }
        if (FluidContainerItem.getFluid(full) != flue || FluidContainerRegistry.getAmount(full) != 1_000) {
            helper.fail("Gas tank did not store 1000 mB of FLUE");
            return;
        }
        ItemStack drained = FluidContainerRegistry.drainContainer(full);
        if (drained.isEmpty() || drained.getItem() != ContainerRegistration.GAS_EMPTY_ITEM) {
            helper.fail("Gas tank did not drain back to the empty tank");
            return;
        }
        if (!FluidContainerRegistry.fillContainer(empty, HbmFluids.AIRBLAST, 1_000).isEmpty()) {
            helper.fail("Gas tank must not accept AIRBLAST: the original has no gas tank for it");
            return;
        }
        helper.succeed();
    }
}
