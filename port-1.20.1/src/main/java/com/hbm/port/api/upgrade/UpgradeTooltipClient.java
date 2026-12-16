package com.hbm.port.api.upgrade;

import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.Container;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Client-only half of the original {@code ItemMachineUpgrade.addInformation}: when a
 * container GUI is open and the inventory behind its first slot is an
 * {@link IUpgradeInfoProvider} that can speak for this upgrade type, the provider's
 * lines replace the item's own tooltip. Only ever called after a dist check.
 */
@OnlyIn(Dist.CLIENT)
public final class UpgradeTooltipClient {

    private UpgradeTooltipClient() { }

    public static List<String> providerLines(UpgradeType type, int tier, boolean extendedInfo) {
        if (!(Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen))
            return null;
        if (screen.getMenu().slots.isEmpty())
            return null;
        Container container = screen.getMenu().slots.get(0).container;
        if (container instanceof IUpgradeInfoProvider provider && provider.canProvideInfo(type, tier, extendedInfo)) {
            List<String> lines = new ArrayList<>();
            provider.provideInfo(type, tier, lines, extendedInfo);
            return lines;
        }
        return null;
    }
}
